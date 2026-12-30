"""실제 네트워크 없이 HTTP 계약·보안 거부·거래 종료를 검증한다."""

import io
import json
import re
from email.message import Message
import unittest
from unittest.mock import patch
import urllib.error

import typedb_http as http
import validate


class Response:
    def __init__(self, value, *, status=200, plain=False):
        self.status = status
        self.headers = Message()
        self.headers["Content-Type"] = "text/plain; charset=utf-8" if plain else "application/json"
        self.raw = value if type(value) is bytes else json.dumps(value).encode()

    def read(self, size):
        return self.raw[:size]

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False


class Opener:
    def __init__(self, responses):
        self.responses = list(responses)
        self.calls = []

    def open(self, request, timeout):
        self.calls.append((request, timeout))
        value = self.responses.pop(0)
        if isinstance(value, Exception):
            raise value
        return value


def answer(count=0, **overrides):
    value = {"queryType": "read", "answerType": "conceptDocuments",
             "answers": [{"count": count}], "query": None, "warning": None}
    value.update(overrides)
    return Response(value)


def session(*tail, approved_write=False):
    opener = Opener([
        Response({"distribution": "TypeDB CE", "version": "3.15.0"}),
        Response({"token": "opaque-test-token"}), *tail])
    client = http.TypeDbClient(opener=opener, approved_write=approved_write)
    client.connect("test-identity", "test-password")
    return client, opener


def baseline(schema=b"define", counts=(0, 0, 0), close=b""):
    query_responses = []
    for count in counts:
        query_responses.append(answer(count))
        if type(count) is not int or count != 0:
            break
    return session(
        Response({"databases": [{"name": "test_db"}, {"name": "default"}]}),
        Response(schema, plain=True), Response({"transactionId": "tx-1"}),
        *query_responses, Response(close))


class ValidationTests(unittest.TestCase):
    def test_inspect_success_and_close(self):
        """개수의 의미와 비밀 없는 보고서·미커밋 종료를 검증한다."""
        client, opener = baseline()
        report = validate.inspect(client)
        self.assertEqual(report["status"], "passed")
        self.assertEqual(report["typeCounts"], dict.fromkeys(validate.TYPE_QUERIES, 0))
        self.assertIsNone(report["instanceCounts"])
        self.assertTrue(report["transactions"][0]["closed"])
        self.assertFalse(report["transactions"][0]["committed"])
        self.assertFalse(client.transactions)
        for request, timeout in opener.calls:
            self.assertEqual(timeout, 30)
            self.assertNotIn("/commit", request.full_url)
        self.assertNotIn("opaque-test-token", json.dumps(report))

    def test_allowlist(self):
        for url in ("http://127.0.0.1:8000", "http://localhost:8000/",
                    "https://localhost:8000", "http://localhost:8001"):
            with self.subTest(url=url), self.assertRaises(http.ValidationError):
                http.TypeDbClient(base_url=url)
        with self.assertRaises(http.ValidationError):
            http.TypeDbClient(database="default")
        client = http.TypeDbClient(opener=Opener([]))
        for method, path in (("DELETE", "/v1/databases/test_db"),
                             ("GET", "/v1/databases/default/schema"),
                             ("POST", "/v1/databases/test_db")):
            with self.assertRaises(http.ValidationError):
                client._request(method, path)

    def test_proxy_and_redirect(self):
        with patch.object(http.urllib.request, "build_opener") as build:
            http.TypeDbClient()
            self.assertEqual(build.call_args.args[0].proxies, {})
            self.assertIsInstance(build.call_args.args[1], http.NoRedirect)
        with self.assertRaises(http.ValidationError):
            http.NoRedirect().redirect_request(None, None, 302, "", {}, "http://evil")

    def test_wrong_version_no_signin(self):
        for version in ("3.14.2", "3.15", "3.15.1", None):
            opener = Opener([Response({"distribution": "TypeDB CE", "version": version})])
            with self.subTest(version=version), self.assertRaises(http.ValidationError):
                http.TypeDbClient(opener=opener).connect("identity", "password")
            self.assertEqual(len(opener.calls), 1)

    def test_missing_database(self):
        client, _ = session(Response({"databases": []}))
        self.assertEqual(validate.inspect(client)["error"], "DATABASE_MISSING")

    def test_nonempty_schema_no_transaction(self):
        client, opener = session(Response({"databases": [{"name": "test_db"}]}),
                                 Response(b"define entity person;", plain=True))
        self.assertEqual(validate.inspect(client)["error"], "SCHEMA_NOT_EMPTY")
        self.assertEqual(len(opener.calls), 4)

    def test_empty_schema_variants(self):
        for schema in (b"", b"# comment\n", b" # comment\n define \n"):
            client, _ = baseline(schema=schema)
            self.assertEqual(validate.inspect(client)["status"], "passed")

    def test_type_count_range_and_shape(self):
        for count in (True, -1, 2**63, "0", None):
            client, _ = baseline(counts=(count, 0, 0))
            report = validate.inspect(client)
            self.assertEqual(report["error"], "TYPE_COUNT_FORMAT")
            self.assertTrue(report["transactions"][0]["closed"])

    def test_types_exist(self):
        client, _ = baseline(counts=(1, 0, 0))
        self.assertEqual(validate.inspect(client)["error"], "TYPES_EXIST")

    def test_warning_and_unknown_envelope_close(self):
        for value in (answer(warning="external secret"), answer(extra="external secret"),
                      answer(query="external secret"), answer(answers={})):
            client, _ = session(Response({"databases": [{"name": "test_db"}]}),
                                Response(b"define", plain=True),
                                Response({"transactionId": "owned"}), value, Response(b""))
            report = validate.inspect(client)
            self.assertEqual(report["status"], "failed")
            self.assertTrue(report["transactions"][0]["closed"])
            self.assertNotIn("external secret", json.dumps(report))

    def test_error_no_reflection_and_no_retry(self):
        for error in (RuntimeError("external secret"),
                      urllib.error.HTTPError(http.BASE_URL, 400, "external secret",
                                             {}, io.BytesIO(b"external secret"))):
            client, opener = session(error)
            report = validate.inspect(client)
            self.assertEqual(report["status"], "failed")
            self.assertNotIn("external secret", json.dumps(report))
            self.assertEqual(len(opener.calls), 3)

    def test_http_redirect_status(self):
        opener = Opener([Response({}, status=302)])
        with self.assertRaises(http.ValidationError):
            http.TypeDbClient(opener=opener).connect("identity", "password")
        self.assertEqual(len(opener.calls), 1)

    def test_auth_format_and_raw_error(self):
        for response in (Response({"token": ""}), Response({"token": "x\r\ninjected"}),
                         Response({"error": "external secret"}), Response(b"not-json-secret")):
            opener = Opener([Response({"distribution": "TypeDB CE", "version": "3.15.0"}),
                             response])
            with self.assertRaises(http.ValidationError) as caught:
                http.TypeDbClient(opener=opener).connect("identity", "password")
            self.assertNotIn("secret", http.safe_error_code(caught.exception))

    def test_json_bounds(self):
        for raw in (b"[]", b'{"x":0,"x":1}', b'{"x":NaN}', b"x" * (http.MAX_RESPONSE + 1)):
            opener = Opener([Response(raw)])
            with self.assertRaises(http.ValidationError):
                http.TypeDbClient(opener=opener).connect("identity", "password")

    def test_unowned_read_write_and_commit(self):
        client, opener = session(Response({"transactionId": "owned"}), Response(b""))
        with self.assertRaises(http.ValidationError):
            client.query("unowned", "match entity $x;")
        with self.assertRaises(http.ValidationError):
            with client.transaction() as tx:
                client.query(tx, "match $x isa person; delete $x;")
        self.assertTrue(client.lifecycle[0]["closed"])
        with self.assertRaises(http.ValidationError):
            client.commit("owned")
        with self.assertRaises(http.ValidationError):
            with client.transaction("write"):
                pass
        self.assertEqual(len(opener.calls), 4)

    def test_close_failure_is_failure(self):
        client, _ = baseline(close=b"unexpected")
        report = validate.inspect(client)
        self.assertEqual(report["status"], "failed")
        self.assertEqual(report["error"], "EMPTY_RESPONSE_REQUIRED")
        self.assertFalse(report["transactions"][0]["closed"])
        self.assertFalse(client.transactions)

    def test_secret_guard_and_forget(self):
        client, _ = session()
        with self.assertRaises(http.ValidationError):
            client.assert_no_secrets({"bad": "opaque-test-token"})
        self.assertNotIn("opaque-test-token", repr(client))
        client.forget()
        self.assertIsNone(client._token)
        self.assertEqual(client._secrets, [])

    def test_secure_input_required(self):
        with patch.dict(http.os.environ, {}, clear=True), patch.object(
                http.sys.stdin, "isatty", return_value=False):
            with self.assertRaises(http.ValidationError) as caught:
                http.credentials()
        self.assertEqual(http.safe_error_code(caught.exception), "SECURE_INPUT_UNAVAILABLE")
        with patch.dict(http.os.environ, {"TYPEDB_USERNAME": "identity"}, clear=True):
            with self.assertRaises(http.ValidationError):
                http.credentials()

    def test_stage2_fixture_inventory_and_provenance(self):
        """정적 oid·기간과 출처 미기재 기본값 검사이며 실제 컴파일 증거가 아니다."""
        fixture = (validate.ROOT / "fixture.tql").read_text(encoding="utf-8")
        contract = json.loads((validate.ROOT / "queries.json").read_text(encoding="utf-8"))
        rows = [line for line in fixture.splitlines() if line.startswith("$")]
        self.assertEqual(len(rows), 49)
        oids = []
        by_type = {}
        for row in rows:
            type_name = re.search(r" isa ([a-z-]+)", row)[1]
            oid = re.search(r'has oid "([^"]+)"', row)[1]
            oids.append(oid)
            by_type.setdefault(type_name, []).append(oid)
            for field in ("active", "start-time"):
                self.assertIn("has " + field + " ", row)
            for field in ("source-system", "source-oid", "source-version", "sync-time",
                          "source-id", "observed-time", "snapshot",
                          "hierarchy-scope", "hierarchy-order"):
                self.assertNotIn("has " + field + " ", row)
        self.assertEqual(len(set(oids)), 49)
        expected = contract["baselineExpected"]["oidsByType"]
        self.assertEqual(by_type, {name: ids for name, ids in expected.items() if ids})
        self.assertEqual(expected["policy-assignment"], [])
        entity_types = {"person", "company", "group", "document", "folder",
                        "application-resource", "access-policy"}
        self.assertEqual(sum(len(ids) for name, ids in by_type.items()
                             if name in entity_types), 22)
        self.assertEqual(sum(len(ids) for name, ids in by_type.items()
                             if name not in entity_types), 27)
        self.assertEqual(sum("has end-time " in row for row in rows), 1)
        self.assertEqual(sum("has active false" in row for row in rows), 1)
        self.assertIn("has end-time 2026-09-30T15:00:00", fixture)
        self.assertIn("has start-time 2026-10-31T15:00:00", fixture)
        self.assertNotIn("has oid \"DN1\"", fixture)
        self.assertNotIn("has oid \"MG1\"", fixture)

    def test_stage2_schema_and_queries_boundaries(self):
        schema = (validate.ROOT / "schema.tql").read_text(encoding="utf-8")
        functions = (validate.ROOT / "functions.tql").read_text(encoding="utf-8")
        contract = json.loads((validate.ROOT / "queries.json").read_text(encoding="utf-8"))
        self.assertNotRegex(schema, r"entity (workforce-user|account)\b")
        self.assertNotIn("organization-assignment", schema)
        self.assertNotRegex(schema, r"owns oid @key\s+@card")
        self.assertIn('attribute group-kind, value string @values("DEPT", "VR")', schema)
        self.assertIn("relates employer as organization", schema)
        self.assertNotIn("fun candidate-evidence", functions)
        self.assertNotIn("fun management", functions)
        self.assertNotIn('let $path =', functions)
        for name in ("workforce-users", "active-affiliations", "active-memberships",
                      "active-descendants", "read-policies", "read-candidates",
                      "deny-candidates", "resource-responsibilities",
                      "live-principals", "live-resources", "organization-edges", "resource-edges"):
            self.assertIn("fun " + name + "(", functions)
            self.assertIn(name, contract["queries"])
        for name in ("organization-integrity-self", "organization-integrity-cycle",
                     "organization-integrity-multiple-parents", "organization-integrity-duplicate",
                     "organization-integrity-mixed-kind", "membership-integrity",
                     "resource-integrity-self", "resource-integrity-cycle",
                     "resource-integrity-multiple-parents", "resource-integrity-duplicate",
                     "resource-integrity-test-type-combination",
                     "resource-integrity-inactive-parent", "resource-integrity-inactive-child"):
            self.assertIn(name, contract["queries"])
        self.assertNotIn("organization-integrity(", functions)
        self.assertNotIn("resource-integrity(", functions)
        self.assertEqual(len(contract["baselineExpected"]["read-candidates"]), 6)
        self.assertEqual(contract["baselineExpected"]["deny-candidates"], [])
        self.assertEqual(contract["baselineExpected"]["logical-abstraction"],
                         dict.fromkeys(("principal", "organization", "resource", "affiliation"), 0))
        self.assertIn("isa! {{type}}", contract["queries"]["inventory"])
        for name in ("provenance-missing", "ends", "oid-count"):
            self.assertIn("isa!", contract["queries"][name])
        self.assertIn("isa! {{logicalType}}", contract["queries"]["logical-abstraction"])
        for field in ("source-system", "source-oid", "source-version", "sync-time"):
            self.assertIn(field, contract["templateContract"]["provenance"])
        for obsolete in ("$s:", "$scope:", "has snapshot", "has hierarchy-scope",
                         "source-version", "document-responsibility", "policy-version"):
            self.assertNotIn(obsolete, functions)

    def test_query_type_depends_on_query_not_transaction(self):
        client, _ = session(Response({"transactionId": "write-tx"}),
                            answer(), Response(b""), approved_write=True)
        with client.transaction("write") as tx:
            self.assertEqual(client.query(tx, 'match $x isa person; fetch {"oid": $x.oid};')
                             ["queryType"], "read")
        client, _ = session(Response({"transactionId": "schema-tx"}),
                            Response({"queryType": "schema", "answerType": "ok",
                                      "answers": None, "query": None, "warning": None}),
                            Response(b""), Response(b""), approved_write=True)
        with client.transaction("schema") as tx:
            client.query(tx, "# define schema\n define attribute test, value string;")
            client.commit(tx)
        self.assertTrue(client.lifecycle[0]["committed"])
        self.assertTrue(client.lifecycle[0]["closed"])

    def test_schema_query_cannot_hide_in_read_transaction(self):
        client, _ = session(Response({"transactionId": "read-tx"}), Response(b""))
        with self.assertRaises(http.ValidationError):
            with client.transaction() as tx:
                client.query(tx, "# read?\ndefine attribute test, value string;")

    def test_query_type_must_match_statement_class(self):
        """거래가 write인 읽기는 read를 기대하며 다른 분류·미지 분류는 거부한다."""
        cases = (
            ("read", 'match $x isa person; fetch {"oid": $x.oid};', "write"),
            ("write", 'match $x isa person; fetch {"oid": $x.oid};', "write"),
            ("write", 'insert $x isa person;', "read"),
            ("schema", 'define attribute test, value string;', "write"),
            ("read", 'match $x isa person;', "unknown"),
        )
        for kind, query, query_type in cases:
            with self.subTest(kind=kind, query=query, response=query_type):
                client, _ = session(Response({"transactionId": "owned"}),
                                    answer(queryType=query_type), Response(b""),
                                    approved_write=True)
                with self.assertRaises(http.ValidationError) as caught:
                    with client.transaction(kind) as tx:
                        client.query(tx, query)
                self.assertEqual(http.safe_error_code(caught.exception), "QUERY_FORMAT")
                self.assertTrue(client.lifecycle[0]["closed"])
                self.assertFalse(client.lifecycle[0]["committed"])

    def test_transaction_statement_permissions_before_http(self):
        """read의 변경 문장 및 schema의 비정의 문장은 query HTTP 요청 전에 차단한다."""
        cases = (
            ("read", "insert $x isa person;"),
            ("read", "match $x isa person; delete $x;"),
            ("read", "match $x isa person; update $x has active false;"),
            ("read", "define attribute test, value string;"),
            ("read", "undefine attribute test;"),
            ("write", "define attribute test, value string;"),
            ("schema", "match $x isa person;"),
            ("schema", "insert $x isa person;"),
            ("schema", "undefine attribute test;"),
            ("schema", "redefine attribute test, value string;"),
        )
        for kind, query in cases:
            with self.subTest(kind=kind, query=query):
                client, opener = session(Response({"transactionId": "owned"}), Response(b""),
                                         approved_write=True)
                with self.assertRaises(http.ValidationError) as caught:
                    with client.transaction(kind) as tx:
                        client.query(tx, query)
                self.assertEqual(http.safe_error_code(caught.exception), "READ_ONLY")
                self.assertEqual(len(opener.calls), 4)
                self.assertFalse(any(request.full_url.endswith("/query")
                                     for request, _ in opener.calls))

    def test_read_commit_forbidden_even_with_write_approval(self):
        """승인 쓰기 모드라도 read 거래 자체에는 commit 권한이 생기지 않는다."""
        client, opener = session(Response({"transactionId": "owned"}), Response(b""),
                                 approved_write=True)
        with self.assertRaises(http.ValidationError) as caught:
            with client.transaction() as tx:
                client.commit(tx)
        self.assertEqual(http.safe_error_code(caught.exception), "WRITE_APPROVAL_REQUIRED")
        self.assertFalse(any(request.full_url.endswith("/commit")
                             for request, _ in opener.calls))

    def test_prepare_requires_hash_before_any_database_call(self):
        client, opener = session(approved_write=True)
        report = validate.prepare(client, "unapproved")
        self.assertEqual(report["error"], "SOURCE_APPROVAL_MISMATCH")
        self.assertFalse(report["writesPerformed"])
        self.assertEqual(len(opener.calls), 2)

    def test_prepare_read_only_instance_blocked(self):
        client, opener = session()
        report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
        self.assertEqual(report["error"], "WRITE_APPROVAL_REQUIRED")
        self.assertEqual(len(opener.calls), 2)

    def test_prepare_empty_gate_failure_no_write(self):
        client, opener = session(Response({"databases": []}), approved_write=True)
        report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
        self.assertEqual(report["error"], "PREPARATION_GATE_FAILED")
        self.assertFalse(report["writesPerformed"])
        self.assertEqual(len(opener.calls), 3)

    def test_prepare_nonempty_schema_and_types_block_all_loads(self):
        """스키마 본문 또는 정의 타입 1개라도 있으면 schema/write 거래를 열지 않는다."""
        for schema, count in ((b"define entity person;", 0), (b"define", 1)):
            with self.subTest(schema=schema, count=count):
                responses = [Response({"databases": [{"name": "test_db"}]}),
                             Response(schema, plain=True)]
                if count:
                    responses.extend([Response({"transactionId": "baseline"}),
                                      answer(count), Response(b"")])
                client, opener = session(*responses, approved_write=True)
                report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
                self.assertEqual(report["error"], "PREPARATION_GATE_FAILED")
                self.assertFalse(report["writesPerformed"])
                self.assertEqual(report["loads"], [])
                self.assertFalse(any(request.full_url.endswith("/commit")
                                     for request, _ in opener.calls))
                self.assertTrue(all(record["type"] == "read" for record in client.lifecycle))

    def prepare_session(self, *, failed_load=None, bad_inventory=False):
        responses = [
            Response({"databases": [{"name": "test_db"}]}), Response(b"define", plain=True),
            Response({"transactionId": "baseline"}),
            answer(), answer(), answer(), Response(b"")]
        for index, (_, kind) in enumerate(validate.LOADS):
            responses.append(Response({"transactionId": f"load-{index}"}))
            if failed_load == index:
                responses.extend([RuntimeError("external secret"), Response(b"")])
                return session(*responses, approved_write=True)
            responses.extend([
                Response({"queryType": kind, "answerType": "ok",
                          "answers": None, "query": None, "warning": None}),
                Response(b""), Response(b"")])
        responses.append(Response({"transactionId": "verify"}))
        contract = json.loads((validate.ROOT / "queries.json").read_text(encoding="utf-8"))
        for index, ids in enumerate(contract["baselineExpected"]["oidsByType"].values()):
            if bad_inventory and index == 0:
                responses.extend([answer(answers=[{"oid": "external secret"}]), Response(b"")])
                return session(*responses, approved_write=True)
            responses.append(answer(answers=[{"oid": oid} for oid in ids]))
        responses.append(Response(b""))
        return session(*responses, approved_write=True)

    def test_prepare_full_flow_separate_commits_and_persisted_read(self):
        """완전 모의 적재 흐름. 실제 DB 컴파일·commit 증거로 사용하지 않는다."""
        client, opener = self.prepare_session()
        report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
        self.assertEqual(report["status"], "passed")
        self.assertTrue(report["persistedVerification"])
        self.assertEqual(len(report["loads"]), 3)
        self.assertTrue(all(load["committed"] and load["closed"] for load in report["loads"]))
        paths = [request.full_url for request, _ in opener.calls]
        self.assertEqual(sum(path.endswith("/commit") for path in paths), 3)
        self.assertEqual(sum(path.endswith("/close") for path in paths), 5)
        self.assertEqual(sum(map(len, report["persistedOids"].values())), 49)
        self.assertEqual(report["sourceOrder"], ["schema.tql", "functions.tql", "fixture.tql"])
        for index, load in enumerate(report["loads"]):
            name, kind = validate.LOADS[index]
            self.assertEqual(load["sequence"], index + 1)
            self.assertEqual(load["transactionId"], f"load-{index}")
            self.assertEqual(load["sourceSha256"], report["sourceSha256"][name])
            self.assertEqual(load["queryResponse"],
                             {"queryType": kind, "answerType": "ok", "answerCount": None,
                              "query": None, "warning": None})
            self.assertEqual(load["commitResponse"], {"status": 200, "emptyBody": True})
        load_requests = [json.loads(request.data)["query"] for request, _ in opener.calls
                         if "/load-" in request.full_url and request.full_url.endswith("/query")]
        self.assertEqual(load_requests, [(validate.ROOT / name).read_bytes().decode("utf-8")
                                        for name, _ in validate.LOADS])

    def test_prepare_partial_load_no_retry_or_followup(self):
        """각 적재 단계 실패 시 이전 commit만 보존하며 다음 단계·재시도가 없다."""
        for failed_index in range(3):
            with self.subTest(failed_index=failed_index):
                client, opener = self.prepare_session(failed_load=failed_index)
                report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
                self.assertEqual(report["status"], "failed")
                self.assertEqual(len(report["loads"]), failed_index + 1)
                self.assertTrue(all(load["committed"] for load in report["loads"][:-1]))
                self.assertFalse(report["loads"][-1]["committed"])
                self.assertTrue(report["loads"][-1]["closed"])
                self.assertIsNone(report["loads"][-1]["queryResponse"])
                self.assertEqual(len(opener.responses), 0)
                self.assertEqual(sum(request.full_url.endswith("/commit")
                                     for request, _ in opener.calls), failed_index)
                self.assertNotIn("external secret", json.dumps(report))

    def test_prepare_persisted_mismatch_no_reflection(self):
        client, _ = self.prepare_session(bad_inventory=True)
        report = validate.prepare(client, validate.source_digest(validate.source_hashes()))
        self.assertEqual(report["error"], "PERSISTED_OIDS")
        self.assertFalse(report["persistedVerification"])
        self.assertNotIn("external secret", json.dumps(report))


if __name__ == "__main__":
    unittest.main()
