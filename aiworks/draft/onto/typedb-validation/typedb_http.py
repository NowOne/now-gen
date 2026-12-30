"""#117 전용 표준 라이브러리 HTTP 경계. 비밀·서버 오류 원문을 보존하지 않는다."""

import contextlib
import datetime
import getpass
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request

BASE_URL = "http://localhost:8000"
BASE_DB = "test_db"
VARIANTS = {f"V{n}": f"kf_117_v{n}_r01" for n in range(17, 21)}
DATABASES = {BASE_DB, *VARIANTS.values()}


class ValidationError(Exception):
    """사용자에게 노출해도 되는 고정 오류 코드만 전달한다."""


# 서버가 제공하는 문자열이나 단순 대문자 정규식은 허용 근거가 아니다.
# 실행기·HTTP 경계가 직접 사용하는 고정 코드만 보고서 진단으로 노출한다.
SAFE_ERROR_CODES = frozenset("""
HTTP_SCOPE_BLOCKED AUTH_REQUIRED HTTP_STATUS_FAILURE RESPONSE_TOO_LARGE
EMPTY_RESPONSE_REQUIRED SCHEMA_TYPE SCHEMA_CHARSET SCHEMA_FORMAT
OBJECT_RESPONSE_REQUIRED HTTP_TRANSPORT_OR_FORMAT_FAILURE REDIRECT_BLOCKED
CREDENTIAL_REQUIRED VERSION_MISMATCH DISTRIBUTION_MISMATCH AUTH_FORMAT
DATABASE_FORMAT DUPLICATE_DATABASE TRANSACTION_FORMAT DUPLICATE_TRANSACTION
UNOWNED_TRANSACTION READ_QUERY_REQUIRED READ_ONLY QUERY_TYPE QUERY_ENVELOPE
QUERY_WARNING ANSWER_TYPE ANSWERS_ARRAY SECRET_REFLECTION CREDENTIAL_ENV_INCOMPLETE
SECURE_INPUT_UNAVAILABLE INPUT_JSON_INVALID TIME_FORMAT TIME_VALUE FIXED_TIME_REQUIRED
SNAPSHOT POLICY_VERSIONS CASE_COUNT CASE_FORMAT CASE_ID CASE_IDS ACCOUNT_INPUT
DOCUMENT_INPUT ACTION_INPUT EXPECTED_FORMAT REQUIRED_EVIDENCE EVIDENCE_ID
VARIANT_INPUT INJECTION_INPUT MANAGEMENT_ACTION MISSING_PARAMETER UNRENDERED_PARAMETER
DOCUMENTS_REQUIRED DOCUMENT_FIELDS BOOLEAN_REQUIRED PATH_FORMAT MEMBERSHIP_KIND
FACT_ID_FORMAT USER_STATE_UNRESOLVED IDENTITY_HANDOFF_MISMATCH VARIANT_NOT_ALLOWED
VARIANT_TARGET_COUNT VARIANT_TARGET_TYPE VARIANT_END_ALREADY_PRESENT VARIANT_START_COUNT
BASELINE_NOT_PASSED BASELINE_SOURCE_HASH PERSISTED_FUNCTIONS BASELINE_ACTUAL_MISMATCH
VARIANT_BOUNDARY VARIANT_DATABASE_EXISTS SCHEMA_COMPILE PREPARATION_NOT_PASSED
PREPARATION_SOURCE_HASH PREPARATION_ENVIRONMENT PREPARATION_VARIANTS
PREPARATION_VARIANT_IDS PREPARATION_BASELINE PREPARATION_LOADS PREPARATION_LOAD_ORDER
PREPARATION_CLOSE CASE_ACTUAL_EXPECTED_MISMATCH RESULT_COUNT PREPARATION_REQUIRED
QUERY_STRUCTURE_UNEXPECTED WRITE_ROWS_FORMAT OK_ANSWERS_FORMAT RECOVERY_REQUIRED
RECOVERY_FAILURE_PATH RECOVERY_FAILURE_HASH RECOVERY_FAILURE_STATE
RECOVERY_SOURCE_HASH RECOVERY_LOAD_STATE RECOVERY_TRANSACTION_STATE
RECOVERY_HTTP_STATE RECOVERY_DATABASE_STATE RECOVERY_SCHEMA_MISMATCH
RECOVERY_DATA_NOT_EMPTY RECOVERY_COUNT_FORMAT RECOVERY_PROVENANCE
""".split())


def safe_error_code(error):
    """예외 원문 변환 없이 정확한 단일 허용 코드만 반환한다."""
    if type(error) is ValidationError and len(error.args) == 1:
        code = error.args[0]
        if type(code) is str and code in SAFE_ERROR_CODES:
            return code
    return "VALIDATION_FAILED"


def utc_now():
    return datetime.datetime.now(datetime.timezone.utc).isoformat()


def require(condition, code):
    if not condition:
        raise ValidationError(code)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise ValidationError("REDIRECT_BLOCKED")


class TypeDbClient:
    """소유 거래와 승인된 DB만 다룬다. 기본 인스턴스는 모든 쓰기를 금지한다."""

    def __init__(self, *, prepare=False, recover=False, opener=None):
        self.prepare = prepare
        self.recover = recover
        self._opener = opener or urllib.request.build_opener(
            urllib.request.ProxyHandler({}), NoRedirect()
        )
        self._token = None
        self._secrets = []
        self.transactions = {}
        self.audit = []
        self.lifecycle = []

    def __repr__(self):
        return "<TypeDbClient 비밀 비공개>"

    def _allowed(self, method, path, body):
        if method == "GET":
            return path in {"/v1/version", "/v1/databases"} or path in {
                f"/v1/databases/{db}/schema" for db in DATABASES
            }
        if method != "POST":
            return False
        if path == "/v1/signin":
            return True
        if path in {f"/v1/databases/{db}" for db in VARIANTS.values()}:
            return (self.prepare and body is None
                    and not (self.recover and path.endswith("/" + VARIANTS["V17"])))
        if path == "/v1/transactions/open":
            return (
                isinstance(body, dict)
                and set(body) == {"databaseName", "transactionType"}
                and body["databaseName"] in DATABASES
                and body["transactionType"] in {"read", "write", "schema"}
                and (
                    body["transactionType"] == "read"
                    or (self.prepare and body["databaseName"] in VARIANTS.values())
                )
                and not (self.recover and body["databaseName"] == VARIANTS["V17"]
                         and body["transactionType"] == "schema")
            )
        match = re.fullmatch(r"/v1/transactions/([A-Za-z0-9-]+)/(query|commit|close)", path)
        if not match or match[1] not in self.transactions:
            return False
        if match[2] == "commit":
            return self.transactions[match[1]]["type"] != "read"
        return True

    def _request(self, method, path, body=None, *, plain=False, empty=False):
        require(self._allowed(method, path, body), "HTTP_SCOPE_BLOCKED")
        require(path in {"/v1/version", "/v1/signin"} or self._token, "AUTH_REQUIRED")
        headers = {"Content-Type": "application/json"}
        if self._token and path != "/v1/signin":
            headers["Authorization"] = "Bearer " + self._token
        request = urllib.request.Request(
            BASE_URL + path, method=method, headers=headers,
            data=None if body is None else json.dumps(body).encode("utf-8"),
        )
        entry = {"method": method, "path": path, "startedUtc": utc_now(), "status": None}
        start = time.monotonic()
        self.audit.append(entry)
        try:
            # 프록시·redirect를 사용하지 않고 같은 요청을 재송신하지 않는다.
            with self._opener.open(request, timeout=30) as response:
                entry["status"] = response.status
                require(response.status == 200, "HTTP_STATUS_FAILURE")
                raw = response.read()
                require(len(raw) <= 8_000_000, "RESPONSE_TOO_LARGE")
                text = raw.decode("utf-8")
                if empty:
                    require(text == "", "EMPTY_RESPONSE_REQUIRED")
                    return None
                if plain:
                    require(response.headers.get_content_type() == "text/plain", "SCHEMA_TYPE")
                    require(response.headers.get_content_charset() == "utf-8", "SCHEMA_CHARSET")
                    require(re.match(r"\s*define\b", text) is not None, "SCHEMA_FORMAT")
                    return text
                result = json.loads(text)
                require(isinstance(result, dict), "OBJECT_RESPONSE_REQUIRED")
                return result
        except urllib.error.HTTPError as error:
            entry["status"] = error.code
            error.close()
            raise ValidationError("HTTP_STATUS_FAILURE") from None
        except ValidationError:
            raise
        except Exception:
            raise ValidationError("HTTP_TRANSPORT_OR_FORMAT_FAILURE") from None
        finally:
            entry["elapsedMilliseconds"] = round((time.monotonic() - start) * 1000)

    def connect(self, username, password):
        """명시적으로 주입된 비밀만 메모리 인증 본문에 사용한다."""
        require(isinstance(username, str) and bool(username), "CREDENTIAL_REQUIRED")
        require(isinstance(password, str) and bool(password), "CREDENTIAL_REQUIRED")
        self._secrets = [username, password]
        version = self._request("GET", "/v1/version")
        require(version.get("version") == "3.14.2", "VERSION_MISMATCH")
        require(version.get("distribution") == "TypeDB CE", "DISTRIBUTION_MISMATCH")
        result = self._request("POST", "/v1/signin", {"username": username, "password": password})
        require(isinstance(result.get("token"), str) and bool(result["token"]), "AUTH_FORMAT")
        self._token = result["token"]
        self._secrets.append(self._token)
        return {"version": version["version"], "distribution": version["distribution"]}

    def database_names(self):
        result = self._request("GET", "/v1/databases")
        require(isinstance(result.get("databases"), list), "DATABASE_FORMAT")
        names = []
        for row in result["databases"]:
            require(isinstance(row, dict) and isinstance(row.get("name"), str), "DATABASE_FORMAT")
            names.append(row["name"])
        require(len(names) == len(set(names)), "DUPLICATE_DATABASE")
        return set(names)

    def schema(self, db):
        return self._request("GET", f"/v1/databases/{db}/schema", plain=True)

    def create(self, db):
        self._request("POST", f"/v1/databases/{db}", empty=True)

    @contextlib.contextmanager
    def transaction(self, db, kind="read"):
        result = self._request("POST", "/v1/transactions/open",
                               {"databaseName": db, "transactionType": kind})
        tx = result.get("transactionId")
        require(isinstance(tx, str) and re.fullmatch(r"[A-Za-z0-9-]+", tx), "TRANSACTION_FORMAT")
        require(tx not in self.transactions, "DUPLICATE_TRANSACTION")
        record = {"id": tx, "database": db, "type": kind, "openedUtc": utc_now(),
                  "committed": False, "closed": False}
        self.transactions[tx] = record
        self.lifecycle.append(record)
        try:
            yield tx
        finally:
            # commit 이후에도 close를 한 번 실행한다. 실패를 숨기거나 성공으로 바꾸지 않는다.
            try:
                self._request("POST", f"/v1/transactions/{tx}/close", empty=True)
                record["closed"] = True
            finally:
                self.transactions.pop(tx, None)

    def query(self, tx, query):
        require(tx in self.transactions, "UNOWNED_TRANSACTION")
        kind = self.transactions[tx]["type"]
        # run의 read 거래로 변경 TypeQL이 제출되지 않도록 추가 방어한다.
        if kind == "read":
            require(query.lstrip().startswith("match "), "READ_QUERY_REQUIRED")
            require(not re.search(r"\b(insert|delete|update|define|undefine)\b", query), "READ_ONLY")
        # 공식3.14.2 TransactionQueryPayload.query_options(camelCase).
        # 사용하지 않는 구조 메타데이터를 요청에서 끄며 응답 원문을 보고서로 반사하지 않는다.
        result = self._request("POST", f"/v1/transactions/{tx}/query",
                               {"query": query, "queryOptions": {"includeQueryStructure": False}})
        require(result.get("queryType") == kind, "QUERY_TYPE")
        # 실제 CE 3.14.2는 query:null을 반환한다. 본문 반사 문자열 등 비null은 불필요하므로 거부한다.
        require(set(result) <= {"queryType", "answerType", "answers", "query", "warning"},
                "QUERY_ENVELOPE")
        require(result.get("query") is None, "QUERY_STRUCTURE_UNEXPECTED")
        require(result.get("warning") in (None, "") and not isinstance(result.get("warning"), (bool, list, dict)),
                "QUERY_WARNING")
        require(result.get("answerType") in {"ok", "conceptRows", "conceptDocuments"}, "ANSWER_TYPE")
        if result["answerType"] == "ok":
            require(result.get("answers") is None, "OK_ANSWERS_FORMAT")
        else:
            require(isinstance(result.get("answers"), list), "ANSWERS_ARRAY")
        if result["answerType"] == "conceptRows":
            # write의 concept literal은 평가에 쓰지 않는다. shape만 확인한 뒤 수량으로 투영한다.
            for row in result["answers"]:
                require(isinstance(row, dict) and set(row) == {"data", "involvedBlocks"},
                        "WRITE_ROWS_FORMAT")
                require(isinstance(row["data"], dict), "WRITE_ROWS_FORMAT")
                require(all(isinstance(key, str) and isinstance(value, (dict, list, type(None)))
                            for key, value in row["data"].items()), "WRITE_ROWS_FORMAT")
                blocks = row["involvedBlocks"]
                require(blocks is None or (isinstance(blocks, list) and
                        all(type(block) is int and 0 <= block <= 65535 for block in blocks)),
                        "WRITE_ROWS_FORMAT")
            return {"queryType": kind, "answerType": "conceptRows",
                    "summary": {"rowCount": len(result["answers"])}, "warning": None}
        return result

    def commit(self, tx):
        self._request("POST", f"/v1/transactions/{tx}/commit", empty=True)
        self.transactions[tx]["committed"] = True

    def assert_no_secrets(self, value):
        """응답을 보고하기 직전에도 메모리 비밀과의 일치를 차단한다."""
        text = json.dumps(value, ensure_ascii=False)
        require(not any(secret and secret in text for secret in self._secrets), "SECRET_REFLECTION")

    def forget(self):
        self._token = None
        self._secrets.clear()


def credentials():
    """사용자 환경 주입 또는 실제 터미널의 getpass 외에는 읽지 않는다."""
    username, password = os.environ.get("TYPEDB_USERNAME"), os.environ.get("TYPEDB_PASSWORD")
    if username is not None or password is not None:
        require(bool(username) and bool(password), "CREDENTIAL_ENV_INCOMPLETE")
        return username, password
    require(sys.stdin.isatty(), "SECURE_INPUT_UNAVAILABLE")
    return input("TypeDB 사용자: "), getpass.getpass("TypeDB 비밀 입력: ")
