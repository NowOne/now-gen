"""Person/Affiliation 검증의 제한된 HTTP 경계. 서버 원문은 진단에 쓰지 않는다."""

import contextlib
import getpass
import json
import os
import re
import sys
import urllib.error
import urllib.request
import warnings

BASE_URL = "http://localhost:8000"
DATABASE = "test_db"
VERSION = "3.15.0"
MAX_RESPONSE = 8_000_000
QUERY_TYPES = frozenset({"read", "write", "schema"})
SAFE_CODES = frozenset("""
HTTP_SCOPE_BLOCKED AUTH_REQUIRED HTTP_STATUS_FAILURE RESPONSE_TOO_LARGE
HTTP_TRANSPORT_OR_FORMAT_FAILURE REDIRECT_BLOCKED RESPONSE_FORMAT QUERY_WARNING
VERSION_MISMATCH CREDENTIAL_REQUIRED CREDENTIAL_ENV_INCOMPLETE
SECURE_INPUT_UNAVAILABLE AUTH_FORMAT DATABASE_FORMAT DATABASE_MISSING
SCHEMA_FORMAT SCHEMA_NOT_EMPTY TRANSACTION_FORMAT UNOWNED_TRANSACTION
READ_ONLY EMPTY_RESPONSE_REQUIRED QUERY_FORMAT TYPE_COUNT_FORMAT TYPES_EXIST
SECRET_REFLECTION WRITE_APPROVAL_REQUIRED REPORT_FAILURE
SOURCE_APPROVAL_MISMATCH SOURCE_CHANGED PREPARATION_GATE_FAILED PERSISTED_OIDS
""".split())


class ValidationError(Exception):
    """고정 코드만 외부에 전달하는 예외."""


def require(condition, code):
    if not condition:
        raise ValidationError(code)


def safe_error_code(error):
    """외부 예외 문자열은 절대로 보고서에 반사하지 않는다."""
    if type(error) is ValidationError and len(error.args) == 1:
        if type(error.args[0]) is str and error.args[0] in SAFE_CODES:
            return error.args[0]
    return "VALIDATION_FAILED"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise ValidationError("REDIRECT_BLOCKED")


def credentials():
    """환경 또는 경고를 오류로 처리하는 터미널 비표시 입력만 허용한다."""
    username = os.environ.get("TYPEDB_USERNAME")
    password = os.environ.get("TYPEDB_PASSWORD")
    if username is not None or password is not None:
        require(bool(username) and bool(password), "CREDENTIAL_ENV_INCOMPLETE")
        return username, password
    require(sys.stdin.isatty(), "SECURE_INPUT_UNAVAILABLE")
    try:
        with warnings.catch_warnings():
            warnings.simplefilter("error", getpass.GetPassWarning)
            return getpass.getpass("TypeDB 사용자: "), getpass.getpass("TypeDB 비밀: ")
    except Exception:
        raise ValidationError("SECURE_INPUT_UNAVAILABLE") from None


class TypeDbClient:
    """기본 읽기 전용. 쓰기는 별도 승인 모드를 명시한 인스턴스만 허용한다."""

    def __init__(self, *, base_url=BASE_URL, database=DATABASE,
                 approved_write=False, approved_schema_rewrite=False, opener=None):
        require(base_url == BASE_URL and database == DATABASE, "HTTP_SCOPE_BLOCKED")
        self._opener = opener or urllib.request.build_opener(
            urllib.request.ProxyHandler({}), NoRedirect())
        self._approved_write = approved_write
        self._approved_schema_rewrite = approved_schema_rewrite
        self._token = None
        self._secrets = []
        self.transactions = {}
        self.lifecycle = []
        self.audit = []
        self.version = None

    def __repr__(self):
        return "<TypeDbClient 비밀 비공개>"

    def _allowed(self, method, path, body):
        if method == "GET":
            return path in {"/v1/version", "/v1/databases",
                            "/v1/databases/test_db/schema"} and body is None
        if method != "POST":
            return False
        if path == "/v1/signin":
            return type(body) is dict and set(body) == {"username", "password"}
        if path == "/v1/transactions/open":
            return (type(body) is dict
                    and set(body) == {"databaseName", "transactionType"}
                    and body["databaseName"] == DATABASE
                    and body["transactionType"] in
                    ({"read", "write", "schema"} if self._approved_write else {"read"}))
        match = re.fullmatch(r"/v1/transactions/([A-Za-z0-9-]+)/(query|close|commit)", path)
        if not match or match[1] not in self.transactions:
            return False
        if match[2] == "commit":
            return self._approved_write and self.transactions[match[1]]["type"] != "read"
        return True

    def _request(self, method, path, body=None, *, plain=False, empty=False):
        require(self._allowed(method, path, body), "HTTP_SCOPE_BLOCKED")
        require(path in {"/v1/version", "/v1/signin"} or self._token, "AUTH_REQUIRED")
        headers = {"Content-Type": "application/json"}
        if self._token and path != "/v1/signin":
            headers["Authorization"] = "Bearer " + self._token
        request = urllib.request.Request(
            BASE_URL + path, method=method, headers=headers,
            data=None if body is None else json.dumps(body).encode("utf-8"))
        # 인증 본문·거래 ID·쿼리·토큰을 기록하지 않는다.
        entry = {"method": method, "status": None}
        self.audit.append(entry)
        try:
            with self._opener.open(request, timeout=30) as response:
                entry["status"] = response.status
                require(response.status == 200, "HTTP_STATUS_FAILURE")
                raw = response.read(MAX_RESPONSE + 1)
                require(len(raw) <= MAX_RESPONSE, "RESPONSE_TOO_LARGE")
                if empty:
                    require(raw == b"", "EMPTY_RESPONSE_REQUIRED")
                    return None
                text = raw.decode("utf-8")
                if plain:
                    require(response.headers.get_content_type() == "text/plain", "SCHEMA_FORMAT")
                    return text
                def unique_object(pairs):
                    result = {}
                    for key, value in pairs:
                        require(key not in result, "RESPONSE_FORMAT")
                        result[key] = value
                    return result
                result = json.loads(
                    text, object_pairs_hook=unique_object,
                    parse_constant=lambda value: require(False, "RESPONSE_FORMAT"))
                require(type(result) is dict, "RESPONSE_FORMAT")
                return result
        except urllib.error.HTTPError as error:
            entry["status"] = error.code
            error.close()
            raise ValidationError(
                "REDIRECT_BLOCKED" if 300 <= error.code < 400 else "HTTP_STATUS_FAILURE") from None
        except ValidationError:
            raise
        except Exception:
            raise ValidationError("HTTP_TRANSPORT_OR_FORMAT_FAILURE") from None

    def connect(self, username, password):
        """메모리 자격으로만 인증하며 정확한 제품·버전을 먼저 확인한다."""
        require(type(username) is str and bool(username)
                and type(password) is str and bool(password), "CREDENTIAL_REQUIRED")
        self._secrets = [username, password]
        version = self._request("GET", "/v1/version")
        require(version == {"distribution": "TypeDB CE", "version": VERSION}, "VERSION_MISMATCH")
        self.version = {"distribution": "TypeDB CE", "version": VERSION}
        result = self._request("POST", "/v1/signin",
                               {"username": username, "password": password})
        require(set(result) == {"token"} and type(result["token"]) is str
                and bool(result["token"])
                and not re.search(r"[\r\n]", result["token"]), "AUTH_FORMAT")
        self._token = result["token"]
        self._secrets.append(self._token)
        return dict(self.version)

    def database_exists(self):
        result = self._request("GET", "/v1/databases")
        require(set(result) == {"databases"} and type(result["databases"]) is list,
                "DATABASE_FORMAT")
        names = []
        for row in result["databases"]:
            require(type(row) is dict and type(row.get("name")) is str, "DATABASE_FORMAT")
            names.append(row["name"])
        require(len(names) == len(set(names)), "DATABASE_FORMAT")
        return DATABASE in names

    def schema(self):
        return self._request("GET", "/v1/databases/test_db/schema", plain=True)

    @contextlib.contextmanager
    def transaction(self, kind="read"):
        result = self._request("POST", "/v1/transactions/open",
                               {"databaseName": DATABASE, "transactionType": kind})
        tx = result.get("transactionId")
        require(set(result) == {"transactionId"} and type(tx) is str
                and re.fullmatch(r"[A-Za-z0-9-]{1,128}", tx)
                and tx not in self.transactions, "TRANSACTION_FORMAT")
        record = {"transactionId": tx, "type": kind, "closed": False, "committed": False}
        self.transactions[tx] = record
        self.lifecycle.append(record)
        try:
            yield tx
        finally:
            try:
                self._request("POST", f"/v1/transactions/{tx}/close", empty=True)
                record["closed"] = True
            finally:
                self.transactions.pop(tx, None)

    def query(self, tx, query):
        require(tx in self.transactions, "UNOWNED_TRANSACTION")
        require(type(query) is str, "QUERY_FORMAT")
        kind = self.transactions[tx]["type"]
        # queryType은 거래 종류가 아니라 문장 종류다. write 거래 안 match는 read다.
        # 부모의 3.15.0 실측은 read/match -> read만 확인했다. schema/define 및
        # write/insert 응답은 실측 전이며 차이가 나면 실패시킨다(허용값 확대 금지).
        # 문자열/주석 속 키워드는 분류 근거에서 제외한다.
        clean = re.sub(r'"(?:[^"\\]|\\.)*"', '""', query)
        clean = re.sub(r"#[^\n]*", "", clean).strip()
        first = re.match(r"[a-z]+", clean)
        require(first is not None, "QUERY_FORMAT")
        if first[0] in {"define", "undefine", "redefine"}:
            expected = "schema"
        elif first[0] in {"insert", "delete", "update", "put"}:
            expected = "write"
        else:
            require(first[0] == "match", "QUERY_FORMAT")
            expected = ("write" if re.search(r"\b(insert|delete|update|put)\b", clean)
                        else "read")
        if kind == "read":
            require(expected == "read", "READ_ONLY")
        elif kind == "write":
            require(expected in {"read", "write"}, "READ_ONLY")
        else:
            # 이 경계의 schema 권한은 새 정의 적재와 승인된 함수 교체다.
            # undefine/redefine는 승인된 교체 절차에서만 허용하고 타입 삭제는 막는다.
            require(kind == "schema" and expected == "schema"
                    and (first[0] == "define"
                         or (self._approved_schema_rewrite
                             and first[0] in {"undefine", "redefine"})), "READ_ONLY")
            if first[0] == "undefine":
                # 승인된 교체 절차는 저장 함수 하나만 지운다. 뒤에 다른 문장이 붙거나
                # 타입·속성 삭제가 섞이면 통과시키지 않는다.
                require(re.fullmatch(r"undefine fun [a-z0-9-]+\s*;", clean) is not None,
                        "READ_ONLY")
            elif first[0] == "redefine":
                # 재정의는 함수 정의만 허용한다. 타입·속성 선언이 어디에 있든 막는다.
                require(re.search(r"\b(entity|relation|attribute)\b\s+[a-z]", clean) is None,
                        "READ_ONLY")
        result = self._request("POST", f"/v1/transactions/{tx}/query",
                               {"query": query, "queryOptions": {"includeQueryStructure": False}})
        require(set(result) == {"queryType", "answerType", "answers", "query", "warning"},
                "QUERY_FORMAT")
        require(result["queryType"] in QUERY_TYPES
                and result["queryType"] == expected and result["query"] is None, "QUERY_FORMAT")
        require(result["warning"] is None, "QUERY_WARNING")
        require(result["answerType"] in {"conceptDocuments", "conceptRows", "ok"}, "QUERY_FORMAT")
        require((result["answerType"] == "ok" and result["answers"] is None)
                or (result["answerType"] != "ok" and type(result["answers"]) is list),
                "QUERY_FORMAT")
        return result

    def commit(self, tx):
        require(tx in self.transactions, "UNOWNED_TRANSACTION")
        require(self._approved_write and self.transactions[tx]["type"] != "read",
                "WRITE_APPROVAL_REQUIRED")
        self._request("POST", f"/v1/transactions/{tx}/commit", empty=True)
        self.transactions[tx]["committed"] = True

    def assert_no_secrets(self, report):
        """보고서를 직렬화하지 않고 원문 문자열을 재귀 검사한다."""
        secrets = [secret for secret in self._secrets if secret]

        def walk(node):
            if type(node) is str:
                for secret in secrets:
                    require(secret not in node, "SECRET_REFLECTION")
            elif type(node) is dict:
                for key, value in node.items():
                    walk(key)
                    walk(value)
            elif type(node) is list:
                for value in node:
                    walk(value)

        walk(report)

    def forget(self):
        self._token = None
        self._secrets.clear()
