"""네트워크 없는 focused 검증. 모의 응답은 실제 TypeDB 실행 증거가 아니다."""

import ast
import copy
import io
import json
from pathlib import Path
import re
import unittest
from unittest.mock import patch
import urllib.error
from email.message import Message

import typedb_http
from typedb_http import BASE_DB, VARIANTS, TypeDbClient, ValidationError
import validate


class Response:
    """urllib 응답의 최소 계약만 제공한다."""

    def __init__(self, value, status=200, raw=None, content_type="application/json"):
        self.status = status
        self.raw = raw if raw is not None else json.dumps(value).encode()
        self.headers = Message()
        self.headers["Content-Type"] = content_type

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False

    def read(self):
        return self.raw


class QueueOpener:
    """예약 응답만 소비한다. 재시도 여부·정확한 URL·유한 timeout도 검산한다."""

    def __init__(self, *responses):
        self.responses = list(responses)
        self.requests = []
        self.payloads = []

    def open(self, request, timeout):
        self.requests.append((request.full_url, request.method, timeout))
        self.payloads.append(json.loads(request.data) if request.data else None)
        item = self.responses.pop(0)
        if isinstance(item, Exception):
            raise item
        return item


def client_with(opener, prepare=False):
    client = TypeDbClient(opener=opener, prepare=prepare)
    client._token = "MOCK_SESSION_ONLY"
    return client


def answer(rows, kind="read", answer_type="conceptDocuments", **extra):
    # 부모가 3.14.2에서 독립 조회한 실제 envelope의 nullable 필드를 기본 모의 계약에도 반영한다.
    return Response({"queryType": kind, "answerType": answer_type, "answers": rows,
                     "query": None, "warning": None, **extra})


class CaseAndTimeTests(unittest.TestCase):
    """사례 목록 자체의 누락·중복과 입력 리터럴 결함을 네트워크 전에 차단한다."""

    def setUp(self):
        self.document = validate.load_json(validate.ROOT / "cases.json")
        self.templates = validate.load_json(validate.ROOT / "queries.json")["templates"]

    def test_exact_24_ids(self):
        cases = validate.validate_cases(self.document)
        self.assertEqual({c["id"] for c in cases}, validate.EXPECTED_IDS)
        self.assertEqual(len(cases), 24)

    def test_missing_duplicate_or_unknown_case_rejected(self):
        for mode in ("missing", "duplicate", "unknown"):
            with self.subTest(mode=mode):
                doc = copy.deepcopy(self.document)
                if mode == "missing":
                    doc["cases"].pop()
                elif mode == "duplicate":
                    doc["cases"][-1] = copy.deepcopy(doc["cases"][0])
                else:
                    doc["cases"][-1]["id"] = "V99"
                with self.assertRaises(ValidationError):
                    validate.validate_cases(doc)

    def test_invalid_times_and_injection_text_rejected(self):
        for time in (None, "", "2026-11-16", "2026-11-16T00:00:00Z",
                     "2026-11-16T09:00:00+09:00", "2026-02-30T00:00:00",
                     "2026-11-16T00:00:00; insert $x isa account;",
                     "2026-11-17T00:00:00"):
            with self.subTest(time=time), self.assertRaises(ValidationError):
                validate.validate_time(time)
        self.assertEqual(validate.validate_time(validate.TIME), validate.TIME)

    def test_render_encodes_string_and_preserves_time(self):
        value = 'A1"; bad\\value'
        query = validate.render(self.templates, "resolve-account", {"accountId": value})
        self.assertIn(json.dumps(value), query)
        self.assertIn(validate.TIME, query)
        self.assertNotIn("{{", query)

    def test_unapproved_injection_variant_and_action_rejected(self):
        for key, value in (("injection", "identity-ambiguous"), ("variant", "V17"),
                           ("action", "DELETE")):
            doc = copy.deepcopy(self.document)
            doc["cases"][0][key] = value
            with self.subTest(key=key), self.assertRaises(ValidationError):
                validate.validate_cases(doc)


class HttpBoundaryTests(unittest.TestCase):
    """허용 범위·거래 소유·HTTP/응답/종료 실패 및 비밀 반사를 검사한다."""

    def test_actual_3142_null_query_envelope(self):
        """실패 보고서 이후 부모가 재현한 실제 JSON 그대로이며 새 live 요청은 아니다."""
        actual_response = {
            "queryType": "read", "answerType": "conceptDocuments",
            "answers": [{"id": "A1"}, {"id": "A2"}, {"id": "A3"},
                        {"id": "A4"}, {"id": "A5"}, {"id": "A6"}],
            "query": None, "warning": None,
        }
        opener = QueueOpener(Response({"transactionId": "actual-shape-1"}),
                             Response(actual_response), Response(None, raw=b""))
        client = client_with(opener)
        with client.transaction(BASE_DB) as tx:
            result = client.query(tx, 'match $x isa account, has object-id $id; fetch { "id": $id };')
        self.assertEqual(result, actual_response)
        self.assertTrue(client.lifecycle[0]["closed"])
        self.assertEqual(len(opener.requests), 3)

    def test_write_requests_disable_unused_structure_and_project_rows(self):
        """공식3.14.2 request/row 형태 재생이다. live write 성공 증거가 아니다."""
        write_response = {
            "queryType": "write", "answerType": "conceptRows", "query": None, "warning": None,
            "answers": [{"data": {"a1": {"kind": "entity", "iid": "MOCK_RAW_CONCEPT"}},
                         "involvedBlocks": None}],
        }
        opener = QueueOpener(Response({"transactionId": "write-1"}),
                             Response(write_response), Response(None, raw=b""))
        client = client_with(opener, prepare=True)
        with client.transaction(VARIANTS["V17"], "write") as tx:
            result = client.query(tx, "insert $a1 isa account;")
        self.assertEqual(opener.payloads[1],
                         {"query": "insert $a1 isa account;",
                          "queryOptions": {"includeQueryStructure": False}})
        self.assertEqual(result["summary"]["rowCount"], 1)
        self.assertNotIn("MOCK_RAW_CONCEPT", json.dumps(result))

    def test_write_rows_nullable_array_blocks_and_malformed_shapes(self):
        valid = {"data": {"x": None, "y": [{"kind": "entity"}, None]},
                 "involvedBlocks": [0, 65535]}
        invalid = [
            {"data": [], "involvedBlocks": None},
            {"data": {"x": "MOCK_LITERAL"}, "involvedBlocks": None},
            {"data": {}, "involvedBlocks": [True]},
            {"data": {}, "involvedBlocks": [65536]},
            {"data": {}, "involvedBlocks": [-1]},
            {"data": {}, "involvedBlocks": None, "unknown": None},
        ]
        for row in [valid, *invalid]:
            opener = QueueOpener(Response({"transactionId": "write-1"}),
                                 answer([row], kind="write", answer_type="conceptRows"),
                                 Response(None, raw=b""))
            client = client_with(opener, prepare=True)
            if row is valid:
                with client.transaction(VARIANTS["V17"], "write") as tx:
                    self.assertEqual(client.query(tx, "insert $x isa account;")["summary"],
                                     {"rowCount": 1})
            else:
                with self.subTest(row=row), self.assertRaisesRegex(ValidationError, "WRITE_ROWS_FORMAT"):
                    with client.transaction(VARIANTS["V17"], "write") as tx:
                        client.query(tx, "insert $x isa account;")
            self.assertTrue(client.lifecycle[0]["closed"])

    def test_nonnull_query_unknown_truncation_and_warning_still_rejected(self):
        for extra, code in (
            ({"query": "MOCK_PRIVATE_QUERY"}, "QUERY_STRUCTURE_UNEXPECTED"),
            ({"query": {}}, "QUERY_STRUCTURE_UNEXPECTED"),
            ({"unknown": None}, "QUERY_ENVELOPE"),
            ({"truncated": True}, "QUERY_ENVELOPE"),
            ({"warning": "MOCK_PRIVATE_WARNING"}, "QUERY_WARNING"),
        ):
            opener = QueueOpener(Response({"transactionId": "tx-1"}),
                                 answer([], **extra), Response(None, raw=b""))
            client = client_with(opener)
            with self.subTest(extra=extra), self.assertRaisesRegex(ValidationError, code):
                with client.transaction(BASE_DB) as tx:
                    client.query(tx, "match $x isa account;")
            self.assertTrue(client.lifecycle[0]["closed"])
            self.assertNotIn("MOCK_PRIVATE", json.dumps(client.audit))

    def test_proxy_and_redirect_handlers(self):
        with patch("typedb_http.urllib.request.build_opener") as build:
            TypeDbClient()
            handlers = build.call_args.args
            self.assertEqual(handlers[0].proxies, {})
            self.assertIsInstance(handlers[1], typedb_http.NoRedirect)
        with self.assertRaises(ValidationError):
            typedb_http.NoRedirect().redirect_request(None, None, 302, "", {}, "http://other/")

    def test_scope_and_base_database_write_are_blocked(self):
        opener = QueueOpener()
        client = client_with(opener, prepare=True)
        for method, path, body in (
            ("DELETE", "/v1/databases/test_db", None),
            ("POST", "/v1/databases/test_db", None),
            ("GET", "http://other/v1/version", None),
            ("POST", "/v1/transactions/not-owned/query", {"query": "match $x isa account;"}),
            ("POST", "/v1/transactions/open",
             {"databaseName": BASE_DB, "transactionType": "write"}),
            ("POST", "/v1/transactions/open",
             {"databaseName": "unapproved", "transactionType": "read"}),
        ):
            with self.subTest(path=path), self.assertRaises(ValidationError):
                client._request(method, path, body)
        self.assertFalse(opener.requests)

    def test_run_cannot_create_variant(self):
        client = client_with(QueueOpener())
        with self.assertRaises(ValidationError):
            client.create(VARIANTS["V17"])

    def test_real_url_and_finite_timeout(self):
        opener = QueueOpener(Response({"version": "3.14.2"}))
        client_with(opener)._request("GET", "/v1/version")
        self.assertEqual(opener.requests, [("http://localhost:8000/v1/version", "GET", 30)])

    def test_error_reflection_not_logged_or_retried(self):
        marker = "MOCK_PRIVATE_REFLECTION"
        error = urllib.error.HTTPError("http://localhost:8000", 400, marker, {}, io.BytesIO(marker.encode()))
        opener = QueueOpener(error)
        client = client_with(opener)
        with self.assertRaises(ValidationError) as raised:
            client._request("GET", "/v1/databases")
        self.assertNotIn(marker, str(raised.exception))
        self.assertNotIn(marker, json.dumps(client.audit))
        self.assertEqual(client.audit[0]["status"], 400)
        self.assertEqual(len(opener.requests), 1)

    def test_timeout_and_bad_json_do_not_become_empty_rows(self):
        for response in (TimeoutError("MOCK_PRIVATE"), Response(None, raw=b"not JSON"),
                         Response([], raw=b"[]")):
            client = client_with(QueueOpener(response))
            with self.subTest(response=type(response).__name__), self.assertRaises(ValidationError):
                client._request("GET", "/v1/databases")
            self.assertNotIn("MOCK_PRIVATE", json.dumps(client.audit))

    def test_warning_truncation_and_bad_response_fail_and_close(self):
        responses = [
            answer([], warning="MOCK_PRIVATE"),
            answer([], warning=False),
            answer([], warning=[]),
            answer([], truncated=True),
            answer([], answer_type="unknown"),
            Response({"queryType": "read", "answerType": "conceptDocuments", "answers": None}),
            answer([], kind="write"),
        ]
        for response in responses:
            opener = QueueOpener(Response({"transactionId": "tx-1"}), response,
                                 Response(None, raw=b""))
            client = client_with(opener)
            with self.subTest(response=response.raw), self.assertRaises(ValidationError):
                with client.transaction(BASE_DB) as tx:
                    client.query(tx, "match $x isa account;")
            self.assertTrue(client.lifecycle[0]["closed"])
            self.assertEqual(len(opener.requests), 3)
            self.assertNotIn("MOCK_PRIVATE", json.dumps(client.audit))

    def test_close_failure_is_failure_not_success(self):
        opener = QueueOpener(Response({"transactionId": "tx-1"}), answer([]),
                             Response(None, status=500, raw=b"MOCK_PRIVATE"))
        client = client_with(opener)
        with self.assertRaises(ValidationError):
            with client.transaction(BASE_DB) as tx:
                client.query(tx, "match $x isa account;")
        self.assertFalse(client.lifecycle[0]["closed"])
        self.assertFalse(client.transactions)

    def test_commit_and_close_schema_lifecycle(self):
        opener = QueueOpener(Response({"transactionId": "schema-1"}),
                             Response({"queryType": "schema", "answerType": "ok"}),
                             Response(None, raw=b""), Response(None, raw=b""))
        client = client_with(opener, prepare=True)
        with client.transaction(VARIANTS["V17"], "schema") as tx:
            client.query(tx, "define attribute example, value string;")
            client.commit(tx)
        self.assertTrue(client.lifecycle[0]["committed"])
        self.assertTrue(client.lifecycle[0]["closed"])

    def test_commit_failure_still_closes(self):
        opener = QueueOpener(Response({"transactionId": "schema-1"}),
                             Response(None, status=400, raw=b"MOCK_PRIVATE"), Response(None, raw=b""))
        client = client_with(opener, prepare=True)
        with self.assertRaises(ValidationError):
            with client.transaction(VARIANTS["V17"], "schema") as tx:
                client.commit(tx)
        self.assertFalse(client.lifecycle[0]["committed"])
        self.assertTrue(client.lifecycle[0]["closed"])

    def test_read_mutation_and_unowned_transactions_fail(self):
        client = client_with(QueueOpener())
        with self.assertRaises(ValidationError):
            client.query("foreign", "match $x isa account;")
        client.transactions["read-1"] = {"type": "read"}
        for query in ("insert $x isa account;", "match $x isa account; delete $x;"):
            with self.subTest(query=query), self.assertRaises(ValidationError):
                client.query("read-1", query)

    def test_credentials_require_user_env_or_terminal(self):
        with patch.dict("os.environ", {}, clear=True), patch("sys.stdin.isatty", return_value=False):
            with self.assertRaisesRegex(ValidationError, "SECURE_INPUT_UNAVAILABLE"):
                typedb_http.credentials()
        with patch.dict("os.environ", {"TYPEDB_USERNAME": "MOCK_USER"}, clear=True):
            with self.assertRaises(ValidationError):
                typedb_http.credentials()

    def test_authentication_does_not_audit_secret_body(self):
        opener = QueueOpener(Response({"version": "3.14.2", "distribution": "TypeDB CE"}),
                             Response({"token": "MOCK_PRIVATE_TOKEN"}))
        client = TypeDbClient(opener=opener)
        client.connect("MOCK_PRIVATE_USER", "MOCK_PRIVATE_INPUT")
        text = json.dumps(client.audit) + repr(client)
        for secret in ("MOCK_PRIVATE_TOKEN", "MOCK_PRIVATE_USER", "MOCK_PRIVATE_INPUT"):
            self.assertNotIn(secret, text)
        with self.assertRaises(ValidationError):
            client.assert_no_secrets({"reflected": "MOCK_PRIVATE_TOKEN"})


class EvaluationTests(unittest.TestCase):
    """DB 후보는 예약한 모의 응답이다. 기대값으로 실제 데이터를 만들지 않는지 검사한다."""

    def setUp(self):
        self.templates = validate.load_json(validate.ROOT / "queries.json")["templates"]
        self.cases = validate.load_json(validate.ROOT / "cases.json")["cases"]
        self.witness = {"user": "U1", "policy": "P-DIRECT-v1", "application": "AP1",
                        "responsibility": "R1", "membership": "M1",
                        "responsibleOrganization": "O2", "memberOrganization": "O2", "path": ""}

    def evaluate(self, *, identity=None, active=True, candidates=None, denials=None,
                 management=None, policies=None, memberships=None, responsibilities=None,
                 injection=None, action="READ", close_status=200):
        identity = [{"user": "U1", "link": "L1"}] if identity is None else identity
        rows = [identity]
        if len(identity) == 1:
            rows.extend([
                [{"active": active}],
                [self.witness] if candidates is None else candidates,
                [] if denials is None else denials,
                [] if management is None else management,
                [{"policy": "P-DIRECT-v1", "application": "AP1", "includeDescendants": False}]
                if policies is None else policies,
                [{"organization": "O2", "membership": "M1", "kind": "representative"}]
                if memberships is None else memberships,
                [{"responsibility": "R1", "organization": "O2"}]
                if responsibilities is None else responsibilities,
            ])
        opener = QueueOpener(Response({"transactionId": "snapshot-1"}),
                             *(answer(row) for row in rows),
                             Response(None, status=close_status, raw=b""))
        client = client_with(opener)
        result = validate.evaluate(client, BASE_DB,
                                   {"accountId": "A1", "documentId": "D1", "action": action,
                                    "time": validate.TIME, "injection": injection}, self.templates)
        self.assertTrue(client.lifecycle[0]["closed"])
        self.assertEqual({t["transactionId"] for t in result["trace"]}, {"snapshot-1"})
        return result, opener

    def test_allow_actual_witness_and_account_handoff(self):
        result, _ = self.evaluate()
        self.assertEqual(result["actual"], "ALLOW")
        self.assertEqual(result["identityEvidence"]["link"], "L1")
        self.assertEqual(result["identityEvidence"]["transactionId"], "snapshot-1")
        self.assertIn('has object-id "U1"', result["trace"][2]["query"])
        self.assertTrue(validate.compare(self.cases[0], result)["passed"])

    def test_deny_precedes_candidate_and_incomplete_declaration(self):
        result, _ = self.evaluate(denials=[{"denial": "B1"}], injection="membership-unverified")
        self.assertEqual((result["actual"], result["reason"]), ("DENY", "EXPLICIT_READ_DENIAL"))
        self.assertTrue(result["raw"]["candidates"])

    def test_inactive_user_is_deny_not_identity_missing(self):
        identity = [{"user": "U4", "link": "L4"}]
        result, _ = self.evaluate(identity=identity, active=False, candidates=[], memberships=[])
        self.assertEqual((result["actual"], result["reason"]), ("DENY", "USER_INACTIVE"))
        self.assertEqual(result["raw"]["identity"], identity)
        self.assertTrue(validate.compare(self.cases[7], result)["passed"])

    def test_zero_multiple_and_duplicate_identity_do_not_select_user(self):
        for identity in ([], [{"user": "U1", "link": "L1"}, {"user": "U2", "link": "L2"}],
                         [{"user": "U1", "link": "L1"}] * 2):
            with self.subTest(identity=identity):
                result, opener = self.evaluate(identity=identity)
                self.assertEqual(result["actual"], "INDETERMINATE")
                self.assertEqual(result["reason"], "IDENTITY_UNRESOLVED")
                self.assertEqual(len(opener.requests), 3)

    def test_external_injections_preserve_real_rows(self):
        for injection in ("identity-ambiguous", "membership-unverified", "path-unverified"):
            with self.subTest(injection=injection):
                result, _ = self.evaluate(injection=injection)
                self.assertEqual(result["actual"], "INDETERMINATE")
                self.assertEqual(result["raw"]["identity"], [{"user": "U1", "link": "L1"}])
                self.assertEqual(result["raw"]["candidates"], [self.witness])
                self.assertFalse(result["complete"])

    def test_v11_no_evidence_is_not_explicit_denial(self):
        result, _ = self.evaluate(candidates=[], responsibilities=[])
        self.assertEqual(result["reason"], "NO_RESPONSIBLE_ORGANIZATION")
        self.assertEqual(result["raw"]["denials"], [])
        self.assertNotIn("B1", validate.references(result["raw"]["denials"]))

    def test_no_policy_no_membership_and_write_are_distinct(self):
        for kwargs, reason in (({"candidates": [], "policies": []}, "NO_APPLICABLE_POLICY"),
                               ({"candidates": [], "memberships": []}, "NO_ELIGIBLE_MEMBERSHIP"),
                               ({"candidates": [], "action": "WRITE"}, "ACTION_NOT_COVERED")):
            with self.subTest(reason=reason):
                result, _ = self.evaluate(**kwargs)
                self.assertEqual((result["actual"], result["reason"]), ("DENY", reason))

    def test_management_not_read_grant(self):
        result, _ = self.evaluate(candidates=[], management=[{"management": "G1"}])
        self.assertEqual(result["actual"], "DENY")
        result, _ = self.evaluate(candidates=[], management=[{"management": "G1"}],
                                  action="MANAGE_READ_DENIAL")
        self.assertEqual(result["actual"], "ALLOW")

    def test_expected_changes_only_comparison_not_actual(self):
        result, _ = self.evaluate()
        changed = copy.deepcopy(self.cases[0])
        changed["expected"] = "DENY"
        self.assertFalse(validate.compare(changed, result)["passed"])
        self.assertEqual(result["actual"], "ALLOW")

    def test_missing_and_mixed_witness_references_fail(self):
        result, _ = self.evaluate()
        case = copy.deepcopy(self.cases[0])
        case["required"].append("H1")
        self.assertFalse(validate.compare(case, result)["passed"])
        result["raw"]["candidates"] = [
            {**self.witness, "membership": "M2"},
            {**self.witness, "responsibility": "R2"},
        ]
        self.assertFalse(validate.compare(self.cases[0], result)["passed"])

    def test_query_failure_and_close_failure_are_errors(self):
        with self.assertRaises(ValidationError):
            self.evaluate(close_status=500)
        opener = QueueOpener(Response({"transactionId": "snapshot-1"}),
                             answer([], warning="bad"), Response(None, raw=b""))
        client = client_with(opener)
        with self.assertRaises(ValidationError):
            validate.evaluate(client, BASE_DB,
                              {"accountId": "A1", "documentId": "D1", "action": "READ",
                               "time": validate.TIME}, self.templates)
        self.assertTrue(client.lifecycle[0]["closed"])

    def test_malformed_or_reflected_document_not_captured(self):
        for row in ({"user": "MOCK_PRIVATE_REFLECTION", "link": "L1"},
                    {"user": "U1"}, {"user": "U1", "link": "L1", "extra": "MOCK_PRIVATE"}):
            with self.subTest(row=row), self.assertRaises(ValidationError):
                self.evaluate(identity=[row])


class VariantAndEvidenceTests(unittest.TestCase):
    """변형 치환 단위·준비 증거 게이트를 검증하며 실제 DB는 만들지 않는다."""

    def setUp(self):
        self.source = (validate.ROOT / "fixture-s1.tql").read_text(encoding="utf-8")

    def test_exact_variant_changes(self):
        for variant in VARIANTS:
            with self.subTest(variant=variant):
                text, change = validate.variant_fixture(self.source, variant)
                self.assertEqual(change["sourceSha256"], validate.digest(self.source))
                self.assertEqual(change["variantSha256"], validate.digest(text))
                if variant == "V18":
                    self.assertEqual(text, self.source)
                    self.assertEqual(change["diff"], "")
                else:
                    self.assertNotEqual(text, self.source)
                    self.assertEqual(self.source.replace(change["before"], change["after"], 1), text)
                if variant == "V17":
                    self.assertNotIn('has fact-id "B1"', text)
                    self.assertIn('has fact-id "G1"', text)
                if variant == "V19":
                    self.assertIn("has valid-until " + validate.TIME, change["after"])
                if variant == "V20":
                    self.assertIn("has valid-from " + validate.TIME, change["after"])

    def test_missing_or_duplicate_variant_target_stops(self):
        for text in (self.source.replace('has fact-id "M1"', 'has fact-id "M99"'),
                     self.source + '\n$x isa organization-membership, has fact-id "M1";'):
            with self.assertRaises(ValidationError):
                validate.variant_fixture(text, "V19")

    def test_collision_stops_before_create(self):
        client = unittest.mock.Mock()
        client.database_names.return_value = {VARIANTS["V20"]}
        with patch("validate.verify_baseline", return_value={"passed": True}):
            with self.assertRaisesRegex(ValidationError, "VARIANT_DATABASE_EXISTS"):
                validate.prepare_variants(client, {}, {})
        client.create.assert_not_called()

    def test_bad_variant_source_stops_before_any_create(self):
        client = unittest.mock.Mock()
        client.database_names.return_value = set()
        with patch("validate.verify_baseline", return_value={"passed": True}), \
                patch("validate.variant_fixture", side_effect=ValidationError("VARIANT_TARGET_COUNT")):
            with self.assertRaises(ValidationError):
                validate.prepare_variants(client, {}, {})
        client.create.assert_not_called()

    def test_baseline_reusable_evidence_source_hash(self):
        evidence = validate.baseline_evidence()
        self.assertTrue(evidence["executionPassed"])
        self.assertEqual(len(evidence["readValidation"]["checks"][:18]), 18)

    def test_unprepared_and_stale_source_evidence_rejected(self):
        for evidence in ({}, {"command": "prepare-variants", "passed": False},
                         {"command": "prepare-variants", "passed": True, "sourceHashes": {"old": "hash"}}):
            with self.subTest(evidence=evidence), self.assertRaises(ValidationError):
                validate.verify_preparation(evidence, {"current": "hash"})

    def test_secret_reflection_drops_entire_report(self):
        client = TypeDbClient(opener=QueueOpener())
        client._secrets = ["MOCK_PRIVATE_REFLECTION"]
        report = {"command": "run", "passed": True, "actual": "MOCK_PRIVATE_REFLECTION"}
        captured = []

        class Capture(io.StringIO):
            def close(self):
                captured.append(self.getvalue())
                super().close()

        with patch.object(Path, "open", return_value=Capture()):
            _, passed = validate.save_report(report, client)
        self.assertFalse(passed)
        self.assertNotIn("MOCK_PRIVATE_REFLECTION", captured[0])
        self.assertEqual(json.loads(captured[0])["error"], "SECRET_REFLECTION")

    def main_failure(self, error):
        """main의 오류 보고만 검사한다. 인증·네트워크·실제 보고서 파일 쓰기는 모의로 차단한다."""
        captured = []

        def capture(report, client):
            captured.append(copy.deepcopy(report))
            return Path("offline-mocked-report.json"), report["passed"]

        with patch("validate.credentials", side_effect=error), \
                patch("validate.save_report", side_effect=capture), \
                patch("sys.stdout", new_callable=io.StringIO):
            code = validate.main(["prepare-variants"])
        self.assertEqual(code, 1)
        return captured[0]

    def test_main_preserves_safe_validation_code(self):
        report = self.main_failure(ValidationError("QUERY_ENVELOPE"))
        self.assertEqual(report["error"], "QUERY_ENVELOPE")

    def test_main_never_preserves_arbitrary_exception_text(self):
        for error in (RuntimeError("MOCK_PRIVATE_REFLECTION"),
                      ValidationError("MOCK_PRIVATE_REFLECTION"),
                      ValidationError("QUERY_ENVELOPE MOCK_PRIVATE_REFLECTION"),
                      ValidationError("QUERY_ENVELOPE", "MOCK_PRIVATE_REFLECTION")):
            with self.subTest(error_type=type(error).__name__):
                report = self.main_failure(error)
                self.assertEqual(report["error"], "VALIDATION_FAILED")
                self.assertNotIn("MOCK_PRIVATE_REFLECTION", json.dumps(report))

    def test_safe_allowlist_covers_static_failure_sites(self):
        """코드 추가 시 진단 코드만 조용히 사라지지 않도록 정적 실패 지점을 검사한다."""
        for filename in ("typedb_http.py", "validate.py"):
            tree = ast.parse((validate.ROOT / filename).read_text(encoding="utf-8"))
            for node in ast.walk(tree):
                if not isinstance(node, ast.Call) or not isinstance(node.func, ast.Name):
                    continue
                index = {"require": 1, "ValidationError": 0}.get(node.func.id)
                if index is not None and len(node.args) > index:
                    argument = node.args[index]
                    if isinstance(argument, ast.Constant) and isinstance(argument.value, str):
                        with self.subTest(file=filename, code=argument.value):
                            self.assertIn(argument.value, typedb_http.SAFE_ERROR_CODES)

    def test_explicit_recovery_entry_point_exists(self):
        self.assertTrue(callable(getattr(validate, "recover_variants", None)),
                        "복구는 명시적 전용 진입점이어야 한다.")


class ReplayOpener:
    """공식 HTTP shape의 전체 오프라인 상태 재생. 실제 DB·정책 엔진의 대체물이 아니다.

    baseline 행은 과거 실제 증거의 actual에서, 사례별 행은 별도 고정 재생표에서 읽는다.
    cases.json의 expected는 응답 생성에 접근하지 않는다. 조직/기간 계산도 하지 않는다.
    """

    def __init__(self, *, partial=False, bad_schema=False, nonempty=False, extra_db=False,
                 fail_write=False):
        self.databases = {BASE_DB: {"loaded": True, "schemas": 2}}
        if partial:
            self.databases[VARIANTS["V17"]] = {"loaded": nonempty, "schemas": 2}
        if extra_db:
            self.databases[VARIANTS["V18"]] = {"loaded": False, "schemas": 0}
        self.bad_schema = bad_schema
        self.fail_write = fail_write
        self.transactions = {}
        self.events = []
        self.requests = []
        self.payloads = []
        self.counter = 0
        # 서버 schema export처럼 define으로 시작하는 재생 텍스트다.
        # 실제 canonical 원문을 보존한 것으로 주장하지 않는다.
        combined = ((validate.ROOT / "schema.tql").read_text()
                    + (validate.ROOT / "functions.tql").read_text())
        self.canonical = "define\n" + "\n".join(
            line for line in combined.splitlines()
            if not line.startswith("#") and line.strip() != "define"
        )
        baseline = validate.baseline_evidence()
        self.baseline_rows = {}
        for check in baseline["readValidation"]["checks"][:18]:
            query = check.get("query")
            if query is None:
                query = baseline["readValidation"]["baselineQueryPattern"].replace(
                    "{type}", check["type"]).replace("{attribute}", check["attribute"])
            self.baseline_rows[query] = check["actual"]

    def open(self, request, timeout):
        self.requests.append((request.full_url, request.method, timeout))
        body = json.loads(request.data) if request.data else None
        self.payloads.append(body)
        path = request.full_url.removeprefix(typedb_http.BASE_URL)
        method = request.method
        self.events.append((method, path, body))
        if path == "/v1/version":
            return Response({"version": "3.14.2", "distribution": "TypeDB CE"})
        if path == "/v1/signin":
            return Response({"token": "MOCK_REPLAY_TOKEN"})
        if path == "/v1/databases":
            return Response({"databases": [{"name": db} for db in self.databases]})
        if method == "GET" and path.endswith("/schema"):
            db = path.split("/")[3]
            schema = self.canonical + ("\n# MOCK_CHANGED_SCHEMA" if
                                       self.bad_schema and db == VARIANTS["V17"] else "")
            return Response(None, raw=schema.encode(), content_type="text/plain; charset=utf-8")
        if method == "POST" and re.fullmatch(r"/v1/databases/[^/]+", path):
            db = path.rsplit("/", 1)[-1]
            if db in self.databases:
                return Response(None, status=400, raw=b"")
            self.databases[db] = {"loaded": False, "schemas": 0}
            return Response(None, raw=b"")
        if path == "/v1/transactions/open":
            self.counter += 1
            tx = "replay-" + str(self.counter)
            self.transactions[tx] = {**body, "staged": False}
            return Response({"transactionId": tx})
        tx, operation = path.split("/")[-2:]
        state = self.transactions[tx]
        db, kind = state["databaseName"], state["transactionType"]
        if operation == "commit":
            if kind == "schema":
                self.databases[db]["schemas"] += 1
            if kind == "write" and state["staged"]:
                self.databases[db]["loaded"] = True
            return Response(None, raw=b"")
        if operation == "close":
            del self.transactions[tx]
            return Response(None, raw=b"")
        if operation != "query":
            raise AssertionError("재생에 정의되지 않은 operation")
        if body.get("queryOptions") != {"includeQueryStructure": False}:
            raise AssertionError("모든 query 요청의 정확한 queryOptions 필수")
        query = body["query"]
        if kind == "schema":
            return Response({"queryType": "schema", "answerType": "ok", "answers": None,
                             "query": None, "warning": None})
        if kind == "write":
            state["staged"] = True
            return Response({
                "queryType": "write", "answerType": "conceptRows",
                "answers": [{"data": {"a1": {"kind": "entity", "iid": "MOCK_REPLAY_CONCEPT"}},
                             "involvedBlocks": None}],
                "query": {"MOCK_UNEXPECTED_STRUCTURE": True} if self.fail_write else None,
                "warning": None,
            })
        rows = self.read_rows(db, query)
        return Response({"queryType": "read", "answerType": "conceptDocuments",
                         "answers": rows, "query": None, "warning": None})

    @staticmethod
    def candidate(user, policy, application, responsibility, membership, responsible, member, path):
        return {"user": user, "policy": policy, "application": application,
                "responsibility": responsibility, "membership": membership,
                "responsibleOrganization": responsible, "memberOrganization": member, "path": path}

    def read_rows(self, db, query):
        if "reduce $count = count" in query:
            return [{"count": 1 if self.databases[db]["loaded"] else 0}]
        if not self.databases[db]["loaded"]:
            return []
        if query in self.baseline_rows:
            if db == VARIANTS["V17"] and "isa read-denial," in query:
                return []
            return self.baseline_rows[query]
        if re.search(r'has fact-id "M1", has valid-(from|until) ', query):
            return [{"id": "M1"}]
        if "in resolve-account(" in query:
            account = re.search(r'let \$id = "(A[1-6])"', query)[1]
            return [{"user": "U" + account[1:], "link": "L" + account[1:]}]
        user_match = re.search(r'isa workforce-user, has object-id "(U[1-6])"', query)
        doc_match = re.search(r'isa document, has object-id "(D[1-6])"', query)
        user = user_match[1] if user_match else None
        doc = doc_match[1] if doc_match else None
        if "has active $a" in query:
            return [{"active": user != "U4"}]
        if "in read-candidates(" in query:
            table = {
                ("U1", "D1"): self.candidate("U1", "P-DIRECT-v1", "AP1", "R1", "M1", "O2", "O2", ""),
                ("U1", "D2"): self.candidate("U1", "P-DESC-v1", "AP2", "R2", "M1", "O1", "O2", "H1"),
                ("U2", "D6"): self.candidate("U2", "P-DIRECT-v1", "AP6", "R6", "M3", "O1", "O1", ""),
                ("U2", "D3"): self.candidate("U2", "P-DIRECT-v1", "AP3", "R4", "M2", "O3", "O3", ""),
                ("U2", "D2"): self.candidate("U2", "P-DESC-v1", "AP2", "R2", "M3", "O1", "O1", ""),
            }
            if 'let $action = "READ"' not in query or (db == VARIANTS["V19"] and user == "U1"):
                return []
            return [table[(user, doc)]] if (user, doc) in table else []
        if "in active-read-denials(" in query:
            return [{"denial": "B1"}] if (user, doc) == ("U2", "D2") and db != VARIANTS["V17"] else []
        if "in management-candidates(" in query:
            return [{"management": "G1"}] if (user, doc) == ("U3", "D2") else []
        if "in read-policies(" in query:
            table = {"D1": ("P-DIRECT-v1", "AP1", False), "D2": ("P-DESC-v1", "AP2", True),
                     "D3": ("P-DIRECT-v1", "AP3", False), "D4": ("P-DIRECT-v1", "AP4", False),
                     "D6": ("P-DIRECT-v1", "AP6", False)}
            if doc not in table:
                return []
            policy, application, flag = table[doc]
            return [{"policy": policy, "application": application, "includeDescendants": flag}]
        if "in active-memberships(" in query:
            table = {"U1": [("O2", "M1", "representative")],
                     "U2": [("O3", "M2", "representative"), ("O1", "M3", "general")],
                     "U3": [("O4", "M4", "representative")], "U4": [],
                     "U5": [("O4", "M8", "representative")], "U6": [("O6", "M7", "representative")]}
            values = [] if db == VARIANTS["V19"] and user == "U1" else table[user]
            return [{"organization": org, "membership": member, "kind": kind}
                    for org, member, kind in values]
        if "$r isa document-responsibility" in query:
            table = {"D1": [("R1", "O2")], "D2": [("R2", "O1")],
                     "D3": [("R3", "O2"), ("R4", "O3")], "D4": [],
                     "D5": [("R5", "O2")], "D6": [("R6", "O1")]}
            return [{"responsibility": rid, "organization": org} for rid, org in table[doc]]
        raise AssertionError("재생표에 없는 read 쿼리")


class CompleteFlowReplayTests(unittest.TestCase):
    """prepare/recover부터 run24까지 실제 HTTP shape로 끝까지 재생하며 네트워크는 쓰지 않는다."""

    def setUp(self):
        self.baseline = validate.baseline_evidence()
        self.cases = validate.validate_cases(validate.load_json(validate.ROOT / "cases.json"))
        self.templates = validate.load_json(validate.ROOT / "queries.json")["templates"]

    def report(self, command):
        return {"command": command, "passed": False, "sourceHashes": validate.hashes(),
                "baseUrl": typedb_http.BASE_URL, "version": "3.14.2"}

    def finish_and_run(self, opener, client, report):
        report["transactions"] = client.lifecycle
        report["passed"] = True
        validate.verify_preparation(report, validate.hashes())
        reader = TypeDbClient(opener=opener)
        reader.connect("MOCK_REPLAY_USER", "MOCK_REPLAY_INPUT")
        result = {}
        validate.run_cases(reader, result, self.cases, self.templates, self.baseline)
        self.assertEqual(len(result["results"]), 24)
        self.assertEqual({row["caseId"] for row in result["results"]}, validate.EXPECTED_IDS)
        self.assertTrue(all(row["passed"] for row in result["results"]))
        self.assertTrue(all(tx["closed"] for tx in reader.lifecycle))
        self.assertTrue(all(tx["type"] == "read" for tx in reader.lifecycle))
        self.assertFalse(opener.transactions)
        for row in result["results"]:
            self.assertEqual({trace["transactionId"] for trace in row["trace"]},
                             {row["transactionId"]})
        for _, path, body in opener.events:
            if path == "/v1/transactions/open" and body["databaseName"] == BASE_DB:
                self.assertEqual(body["transactionType"], "read")

    def test_complete_prepare_then_run24_actual_shape_replay(self):
        opener = ReplayOpener()
        client = TypeDbClient(opener=opener, prepare=True)
        client.connect("MOCK_REPLAY_USER", "MOCK_REPLAY_INPUT")
        report = self.report("prepare-variants")
        validate.prepare_variants(client, report, self.baseline)
        self.assertEqual(len([tx for tx in client.lifecycle if tx["type"] == "schema"]), 8)
        self.assertEqual(len([tx for tx in client.lifecycle if tx["type"] == "write"]), 4)
        self.assertTrue(all(tx["committed"] for tx in client.lifecycle if tx["type"] != "read"))
        self.assertTrue(all(opener.databases[db]["loaded"] for db in VARIANTS.values()))
        self.finish_and_run(opener, client, report)

    def test_complete_partial_recovery_then_run24_actual_shape_replay(self):
        opener = ReplayOpener(partial=True)
        client = TypeDbClient(opener=opener, prepare=True, recover=True)
        client.connect("MOCK_REPLAY_USER", "MOCK_REPLAY_INPUT")
        report = self.report("recover-variants")
        validate.recover_variants(client, report, self.baseline,
                                  validate.ROOT / "reports" / validate.RECOVERY_FAILURE)
        self.assertEqual(report["recovery"]["emptyData"]["actual"], [{"count": 0}])
        self.assertEqual(len([tx for tx in client.lifecycle if tx["type"] == "schema"]), 6)
        self.assertEqual(len([tx for tx in client.lifecycle if tx["type"] == "write"]), 4)
        self.assertFalse(any(tx["database"] == VARIANTS["V17"] and tx["type"] == "schema"
                             for tx in client.lifecycle))
        self.assertFalse(any(path == "/v1/databases/" + VARIANTS["V17"]
                             for _, path, _ in opener.events))
        self.finish_and_run(opener, client, report)
        for mutation in ("emptyData", "preservedSchemaTransactions", "schemaComparison"):
            changed = copy.deepcopy(report)
            changed["recovery"][mutation] = {}
            with self.subTest(mutation=mutation), self.assertRaises(ValidationError):
                validate.verify_preparation(changed, validate.hashes())

    def test_recovery_wrong_schema_nonempty_or_other_db_stops_before_write(self):
        for kwargs, code in (({"bad_schema": True}, "RECOVERY_SCHEMA_MISMATCH"),
                             ({"nonempty": True}, "RECOVERY_DATA_NOT_EMPTY"),
                             ({"extra_db": True}, "RECOVERY_DATABASE_STATE")):
            with self.subTest(kwargs=kwargs):
                opener = ReplayOpener(partial=True, **kwargs)
                client = TypeDbClient(opener=opener, prepare=True, recover=True)
                client._token = "MOCK_SESSION_ONLY"
                with self.assertRaisesRegex(ValidationError, code):
                    validate.recover_variants(client, {}, self.baseline,
                                              validate.ROOT / "reports" / validate.RECOVERY_FAILURE)
                self.assertTrue(all(tx["type"] == "read" for tx in client.lifecycle))
                self.assertFalse(any(re.fullmatch(r"/v1/databases/[^/]+", path) and method == "POST"
                                     for method, path, _ in opener.events))
                self.assertFalse(opener.transactions)

    def test_write_structure_failure_rolls_back_and_stops_no_following_db(self):
        opener = ReplayOpener(fail_write=True)
        client = client_with(opener, prepare=True)
        with self.assertRaisesRegex(ValidationError, "QUERY_STRUCTURE_UNEXPECTED"):
            validate.prepare_variants(client, {}, self.baseline)
        self.assertEqual(set(opener.databases), {BASE_DB, VARIANTS["V17"]})
        self.assertFalse(opener.databases[VARIANTS["V17"]]["loaded"])
        write = [tx for tx in client.lifecycle if tx["type"] == "write"]
        self.assertEqual(len(write), 1)
        self.assertFalse(write[0]["committed"])
        self.assertTrue(write[0]["closed"])
        self.assertFalse(opener.transactions)

    def test_prepare_still_blocks_existing_partial_database(self):
        opener = ReplayOpener(partial=True)
        client = client_with(opener, prepare=True)
        with self.assertRaisesRegex(ValidationError, "VARIANT_DATABASE_EXISTS"):
            validate.prepare_variants(client, {}, self.baseline)
        self.assertTrue(all(tx["type"] == "read" for tx in client.lifecycle))

    def test_recovery_evidence_hash_path_and_source_are_pinned(self):
        path = validate.ROOT / "reports" / validate.RECOVERY_FAILURE
        self.assertEqual(validate.recovery_evidence(path)["error"], "QUERY_ENVELOPE")
        with self.assertRaisesRegex(ValidationError, "RECOVERY_FAILURE_PATH"):
            validate.recovery_evidence(validate.ROOT / "reports" / validate.BASELINE)
        with patch("validate.RECOVERY_FAILURE_SHA256", "not-the-approved-hash"):
            with self.assertRaisesRegex(ValidationError, "RECOVERY_FAILURE_HASH"):
                validate.recovery_evidence(path)
        failure = validate.load_json(path)
        for field in ("committed", "closed"):
            changed = copy.deepcopy(failure)
            changed["transactions"][-1][field] = not changed["transactions"][-1][field]
            with patch("validate.load_json", return_value=changed):
                with self.assertRaisesRegex(ValidationError, "RECOVERY_TRANSACTION_STATE"):
                    validate.recovery_evidence(path)

    def test_recovery_client_blocks_v17_create_and_schema(self):
        opener = QueueOpener()
        client = TypeDbClient(opener=opener, prepare=True, recover=True)
        client._token = "MOCK_SESSION_ONLY"
        with self.assertRaises(ValidationError):
            client.create(VARIANTS["V17"])
        with self.assertRaises(ValidationError):
            with client.transaction(VARIANTS["V17"], "schema"):
                pass
        self.assertFalse(opener.requests)


if __name__ == "__main__":
    unittest.main()
