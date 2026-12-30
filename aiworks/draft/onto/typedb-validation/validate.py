"""#117 Stage3: 기대값과 분리된 DB 평가 및 신규 변형 준비. 자동 재시도 없음."""

import argparse
import datetime
import difflib
import hashlib
import json
from pathlib import Path
import re
import sys

from typedb_http import (
    BASE_DB, BASE_URL, VARIANTS, TypeDbClient, ValidationError, credentials, require,
    safe_error_code, utc_now,
)

ROOT = Path(__file__).resolve().parent
TIME = "2026-11-16T00:00:00"
BASELINE = "environment-transfer-baseline-20261117T014652949Z.json"
RECOVERY_FAILURE = "stage3-prepare-variants-20261117T024657277124Z.json"
RECOVERY_FAILURE_SHA256 = "de444333b397b6ff14610c0e9b5c6a20014e792dadcfa20115a579137516294b"
EMPTY_COUNT_QUERY = 'match $x isa $type; reduce $count = count; fetch {"count":$count};'
EXPECTED_IDS = {*(f"V{n:02}" for n in range(1, 22)), "MGT01", "MGT02", "MGT03"}
FUNCTIONS = {
    "valid-organizations", "resolve-account", "read-policies", "active-memberships",
    "descendant-paths", "active-descendants", "read-candidates", "active-read-denials",
    "management-candidates",
}
INPUT_FILES = (
    "schema.tql", "functions.tql", "fixture-s1.tql", "queries.json", "cases.json",
    "typedb_http.py", "validate.py", "test_validation.py",
)
ID_PATTERN = r"(?:[A-Z][A-Z0-9]*[0-9]+|P-(?:DIRECT|DESC)-v1)"


def digest(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def load_json(path):
    try:
        return json.loads(Path(path).read_text(encoding="utf-8"))
    except Exception:
        raise ValidationError("INPUT_JSON_INVALID") from None


def hashes():
    return {name: hashlib.sha256((ROOT / name).read_bytes()).hexdigest() for name in INPUT_FILES}


def validate_time(value):
    """문자열 문법·달력을 검사할 뿐 기간 평가를 Python에서 수행하지 않는다."""
    require(isinstance(value, str) and re.fullmatch(r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}", value),
            "TIME_FORMAT")
    try:
        datetime.datetime.strptime(value, "%Y-%m-%dT%H:%M:%S")
    except ValueError:
        raise ValidationError("TIME_VALUE") from None
    require(value == TIME, "FIXED_TIME_REQUIRED")
    return value


def validate_cases(document):
    """정확히 24개 고유 ID·입력 구조를 검사한다. 판정 계산에는 expected를 넘기지 않는다."""
    require(isinstance(document, dict) and document.get("snapshot") == "FIXTURE-S1", "SNAPSHOT")
    validate_time(document.get("time"))
    require(document.get("policies") == ["P-DIRECT-v1", "P-DESC-v1"], "POLICY_VERSIONS")
    cases = document.get("cases")
    require(isinstance(cases, list) and len(cases) == 24, "CASE_COUNT")
    require(all(isinstance(c, dict) for c in cases), "CASE_FORMAT")
    ids = [c.get("id") for c in cases]
    require(all(isinstance(i, str) for i in ids), "CASE_ID")
    require(len(set(ids)) == 24 and set(ids) == EXPECTED_IDS, "CASE_IDS")
    for c in cases:
        require(re.fullmatch(r"A[1-6]", c.get("accountId", "")), "ACCOUNT_INPUT")
        require(re.fullmatch(r"D[1-6]", c.get("documentId", "")), "DOCUMENT_INPUT")
        require(c.get("action") in {"READ", "WRITE", "MANAGE_READ_DENIAL"}, "ACTION_INPUT")
        require(c.get("expected") in {"ALLOW", "DENY", "INDETERMINATE"}, "EXPECTED_FORMAT")
        require(isinstance(c.get("required"), list), "REQUIRED_EVIDENCE")
        require(all(isinstance(x, str) and re.fullmatch(ID_PATTERN, x) for x in c["required"]),
                "EVIDENCE_ID")
        require(c.get("variant") == (c["id"] if c["id"] in VARIANTS else None), "VARIANT_INPUT")
        injections = {"V15": "membership-unverified", "V16": "identity-ambiguous",
                      "V21": "path-unverified"}
        require(c.get("injection") == injections.get(c["id"]), "INJECTION_INPUT")
        require((c["id"].startswith("MGT")) == (c["action"] == "MANAGE_READ_DENIAL"),
                "MANAGEMENT_ACTION")
    return cases


def render(templates, name, parameters):
    """시간은 고정 문법, 문자열은 JSON 리터럴로만 삽입한다."""
    query = templates[name]["query"]
    values = {**parameters, "time": TIME}
    for key in re.findall(r"\{\{(\w+)\}\}", query):
        value = values.get(key)
        require(isinstance(value, str), "MISSING_PARAMETER")
        encoded = validate_time(value) if key == "time" else json.dumps(value)
        query = query.replace("{{" + key + "}}", encoded)
    require("{{" not in query, "UNRENDERED_PARAMETER")
    return query


def documents(client, tx, query, fields, trace):
    """예상 타입·필드의 실제 문서만 증거에 넣는다. 비정상 원문은 저장하지 않는다."""
    result = client.query(tx, query)
    require(result.get("answerType") == "conceptDocuments", "DOCUMENTS_REQUIRED")
    rows = result["answers"]
    for row in rows:
        require(isinstance(row, dict) and set(row) == set(fields), "DOCUMENT_FIELDS")
        for key, value in row.items():
            if key in {"active", "includeDescendants"}:
                require(type(value) is bool, "BOOLEAN_REQUIRED")
            elif key == "path":
                require(isinstance(value, str) and re.fullmatch(r"(?:H[1-3](?:\|H[1-3])*)?", value),
                        "PATH_FORMAT")
            elif key == "kind":
                require(value in {"representative", "general"}, "MEMBERSHIP_KIND")
            else:
                require(isinstance(value, str) and re.fullmatch(ID_PATTERN, value), "FACT_ID_FORMAT")
    client.assert_no_secrets(rows)
    trace.append({"transactionId": tx, "query": query, "querySha256": digest(query),
                  "actual": rows, "answerType": result["answerType"]})
    return rows


def evaluate(client, db, inputs, templates):
    """실제 조회만으로 결과를 조립한다. 사례 번호와 기대값에는 접근하지 않는다."""
    validate_time(inputs["time"])
    result = {"database": db, "inputs": dict(inputs), "trace": [], "raw": {},
              "injection": inputs.get("injection"), "snapshot": "FIXTURE-S1"}
    trace, raw = result["trace"], result["raw"]
    with client.transaction(db) as tx:
        result["transactionId"] = tx

        def query_template(name, params):
            return documents(client, tx, render(templates, name, params),
                             templates[name]["output"], trace)

        raw["identity"] = query_template("resolve-account", {"accountId": inputs["accountId"]})
        # 0행·복수행은 선택하지 않는다. U4는 현 함수에서 L4와 반환된다.
        # resolve-account는 사용자 active가 아니라 L의 active/기간만 필터링한다.
        if len(raw["identity"]) != 1:
            result.update(actual="INDETERMINATE", reason="IDENTITY_UNRESOLVED", complete=False)
        else:
            identity = raw["identity"][0]
            params = {"userId": identity["user"], "documentId": inputs["documentId"],
                      "action": inputs["action"]}
            user = json.dumps(identity["user"])
            doc = json.dumps(inputs["documentId"])
            raw["userState"] = documents(
                client, tx,
                f'match $u isa workforce-user, has object-id {user}, has active $a; '
                'fetch { "active": $a };', ["active"], trace)
            require(len(raw["userState"]) == 1, "USER_STATE_UNRESOLVED")
            raw["candidates"] = query_template("read-candidates", params)
            require(all(row["user"] == identity["user"] for row in raw["candidates"]),
                    "IDENTITY_HANDOFF_MISMATCH")
            raw["denials"] = query_template("active-read-denials", params)
            raw["management"] = query_template("management-candidates", params)
            raw["policies"] = query_template("read-policies", params)
            raw["memberships"] = query_template("active-memberships", params)
            # 책임·기간·조직 유효성은 DB에서 평가한다. Python은 조직 그래프를 순회하지 않는다.
            raw["responsibilities"] = documents(
                client, tx,
                f'match let $t = {TIME}; $d isa document, has object-id {doc}; '
                'let $o in valid-organizations($t); '
                '$r isa document-responsibility, links (organization: $o, document: $d), '
                'has active true, has valid-from $s, has fact-id $rid; $s <= $t; '
                '{ not { $r has valid-until $absent-end; }; } or '
                '{ $r has valid-until $e; $t < $e; }; '
                '$o has object-id $oid; fetch { "responsibility": $rid, "organization": $oid };',
                ["responsibility", "organization"], trace)
            result["identityEvidence"] = {**identity, "accountId": inputs["accountId"],
                                          "transactionId": tx, "time": TIME}
            result["complete"] = not bool(inputs.get("injection"))
            action = inputs["action"]
            if action == "MANAGE_READ_DENIAL":
                actual = "ALLOW" if raw["management"] else "DENY"
                reason = "MANAGEMENT_WITNESS_FOUND" if raw["management"] else "NO_MANAGEMENT_SCOPE"
            elif action != "READ":
                actual, reason = "DENY", "ACTION_NOT_COVERED"
            elif raw["denials"]:
                actual, reason = "DENY", "EXPLICIT_READ_DENIAL"
            elif inputs.get("injection") == "identity-ambiguous":
                actual, reason = "INDETERMINATE", "IDENTITY_UNRESOLVED"
            elif inputs.get("injection"):
                actual, reason = "INDETERMINATE", "REQUIRED_FACTS_UNVERIFIED"
            elif not raw["userState"][0]["active"]:
                actual, reason = "DENY", "USER_INACTIVE"
            elif not raw["policies"]:
                actual, reason = "DENY", "NO_APPLICABLE_POLICY"
            elif not raw["responsibilities"]:
                actual, reason = "DENY", "NO_RESPONSIBLE_ORGANIZATION"
            elif raw["candidates"]:
                actual, reason = "ALLOW", "POLICY_WITNESS_FOUND"
            else:
                actual, reason = "DENY", "NO_ELIGIBLE_MEMBERSHIP"
            result.update(actual=actual, reason=reason)
    # 거래 close 성공 후에만 완성된 결과를 반환한다.
    return result


def references(rows):
    refs = set()
    for row in rows:
        for key, value in row.items():
            if isinstance(value, str):
                refs.update(value.split("|") if key == "path" else [value])
    return refs - {""}


def compare(case, actual):
    """기대값은 이 사후 비교에서만 사용한다. witness의 서로 다른 행을 혼합하지 않는다."""
    raw = actual["raw"]
    refs = references([row for rows in raw.values() for row in rows])
    required = set(case["required"])
    passed = actual["actual"] == case["expected"] and required <= refs
    passed = passed and (not case.get("reason") or actual["reason"] == case["reason"])
    passed = passed and all(not raw.get(name) for name in case.get("absent", []))
    if case["expected"] == "ALLOW":
        witness_name = "management" if case["action"] == "MANAGE_READ_DENIAL" else "candidates"
        identity_refs = references(raw.get("identity", []))
        passed = passed and any(
            required <= references([row]) | identity_refs for row in raw.get(witness_name, [])
        )
    return {**actual, "caseId": case["id"], "expected": case["expected"],
            "required": case["required"], "absent": case.get("absent", []),
            "limitation": case.get("limitation"), "evidenceReferences": sorted(refs), "passed": passed}


def variant_fixture(source, variant):
    """정확한 한 관계 구문만 변형한다. 파일·공유 속성·다른 관계는 변경하지 않는다."""
    require(variant in VARIANTS, "VARIANT_NOT_ALLOWED")
    target = "B1" if variant == "V17" else "M1"
    pattern = rf'(?m)^[^\n#]*has fact-id "{target}"[^;\n]*;'
    matches = list(re.finditer(pattern, source))
    require(len(matches) == 1, "VARIANT_TARGET_COUNT")
    match = matches[0]
    before = match.group()
    if variant == "V17":
        require('isa read-denial,' in before, "VARIANT_TARGET_TYPE")
        after = ""
    elif variant == "V18":
        # 결과 상태는 S1 그대로다. 등록/해제 명령을 실행했다고 주장하지 않는다.
        after = before
    elif variant == "V19":
        require("has valid-until" not in before, "VARIANT_END_ALREADY_PRESENT")
        require("isa organization-membership," in before, "VARIANT_TARGET_TYPE")
        after = before[:-1] + f", has valid-until {TIME};"
    else:
        old = "has valid-from 2025-12-31T15:00:00"
        require(before.count(old) == 1, "VARIANT_START_COUNT")
        require("isa organization-membership," in before, "VARIANT_TARGET_TYPE")
        after = before.replace(old, f"has valid-from {TIME}")
    text = source[:match.start()] + after + source[match.end():]
    return text, {"variant": variant, "target": target, "before": before, "after": after,
                  "sourceSha256": digest(source), "variantSha256": digest(text),
                  "diff": "".join(difflib.unified_diff(source.splitlines(True), text.splitlines(True))),
                  "limitation": "V18은 결과 상태만 검증하며 실제 등록·해제 실행이 아니다."
                  if variant == "V18" else None}


def baseline_evidence():
    evidence = load_json(ROOT / "reports" / BASELINE)
    require(evidence.get("executionPassed") is True, "BASELINE_NOT_PASSED")
    for name in ("schema.tql", "functions.tql", "fixture-s1.tql", "queries.json"):
        require(hashlib.sha256((ROOT / name).read_bytes()).hexdigest()
                == evidence["sourceHashes"]["beforeExecution"][name], "BASELINE_SOURCE_HASH")
    return evidence


def verify_baseline(client, db, evidence, variant=None):
    """이관 증거의 ID12/상세6을 재사용하되 실제 DB에서 다시 검산한다."""
    schema = client.schema(db)
    names = re.findall(r"\bfun\s+([\w-]+)\s*\(", schema)
    require(len(names) == 9 and set(names) == FUNCTIONS, "PERSISTED_FUNCTIONS")
    trace = []
    with client.transaction(db) as tx:
        for check in evidence["readValidation"]["checks"][:18]:
            expected = check["expected"]
            if check["label"].startswith("baseline/id/"):
                query = evidence["readValidation"]["baselineQueryPattern"].replace(
                    "{type}", check["type"]).replace("{attribute}", check["attribute"])
            else:
                query = check["query"]
            if variant == "V17" and check["label"] == "baseline/id/read-denial":
                expected = []
            rows = documents(client, tx, query, list(expected[0]) if expected else ["id"], trace)
            normalize = lambda data: sorted(json.dumps(row, sort_keys=True) for row in data)
            require(normalize(rows) == normalize(expected), "BASELINE_ACTUAL_MISMATCH")
        if variant in {"V19", "V20"}:
            field = "valid-until" if variant == "V19" else "valid-from"
            documents(client, tx,
                      f'match $m isa organization-membership, has fact-id "M1", has {field} {TIME}; '
                      'fetch { "id": "M1" };', ["id"], trace)
            require(trace[-1]["actual"] == [{"id": "M1"}], "VARIANT_BOUNDARY")
    return {"database": db, "transactionId": tx, "trace": trace, "passed": True}


def prepare_variants(client, report, baseline):
    """모든 이름 충돌 검사를 먼저 끝낸 뒤 정확히 신규4개만 한 번 생성한다."""
    report["baselineChecks"] = [verify_baseline(client, BASE_DB, baseline)]
    names = client.database_names()
    require(not names.intersection(VARIANTS.values()), "VARIANT_DATABASE_EXISTS")
    fixture = (ROOT / "fixture-s1.tql").read_text(encoding="utf-8")
    # 변형 구문 검사도 첫 CREATE 이전에 모두 완료한다.
    variants = {case: variant_fixture(fixture, case) for case in VARIANTS}
    report["variants"] = []
    for case, db in VARIANTS.items():
        text, change = variants[case]
        entry = {"caseId": case, "database": db, "change": change, "loads": []}
        report["variants"].append(entry)
        client.create(db)
        entry["created"] = True
        load_sources(client, db, entry, (
            ("schema.tql", "schema", (ROOT / "schema.tql").read_text(encoding="utf-8")),
            ("functions.tql", "schema", (ROOT / "functions.tql").read_text(encoding="utf-8")),
            ("variant-fixture", "write", text),
        ))
        entry["baseline"] = verify_baseline(client, db, baseline, case)


def load_sources(client, db, entry, sources):
    """실제 요청 전에 해시를 기록하며 commit/close 실패는 호출자에게 전파한다."""
    for name, kind, source in sources:
        load = {"source": name, "querySha256": digest(source), "committed": False}
        entry["loads"].append(load)
        with client.transaction(db, kind) as tx:
            load["transactionId"] = tx
            loaded = client.query(tx, source)
            load.update(queryType=loaded["queryType"], answerType=loaded["answerType"],
                        warningPresent=bool(loaded.get("warning")))
            if "summary" in loaded:
                load["projectedSummary"] = loaded["summary"]
            require(kind != "schema" or loaded["answerType"] == "ok", "SCHEMA_COMPILE")
            client.commit(tx)
            load["committed"] = True


def recovery_evidence(path):
    """이번 승인으로 고정한 정확한 실패 문서만 허용한다. Python 구버전 해시는 요구하지 않는다."""
    expected = ROOT / "reports" / RECOVERY_FAILURE
    require(path is not None and Path(path).resolve() == expected.resolve(), "RECOVERY_FAILURE_PATH")
    require(hashlib.sha256(expected.read_bytes()).hexdigest() == RECOVERY_FAILURE_SHA256,
            "RECOVERY_FAILURE_HASH")
    failure = load_json(expected)
    require(failure.get("command") == "prepare-variants" and failure.get("passed") is False
            and failure.get("error") == "QUERY_ENVELOPE" and failure.get("baseUrl") == BASE_URL
            and failure.get("version") == "3.14.2", "RECOVERY_FAILURE_STATE")
    for name in ("schema.tql", "functions.tql", "fixture-s1.tql", "queries.json"):
        require(hashlib.sha256((ROOT / name).read_bytes()).hexdigest()
                == failure["sourceHashes"][name], "RECOVERY_SOURCE_HASH")
    variants = failure.get("variants")
    require(isinstance(variants, list) and len(variants) == 1, "RECOVERY_FAILURE_STATE")
    variant = variants[0]
    require(variant.get("caseId") == "V17" and variant.get("database") == VARIANTS["V17"]
            and variant.get("created") is True, "RECOVERY_FAILURE_STATE")
    loads = variant.get("loads", [])
    require(len(loads) == 3 and [load.get("source") for load in loads]
            == ["schema.tql", "functions.tql", "variant-fixture"], "RECOVERY_LOAD_STATE")
    require([load.get("committed") for load in loads] == [True, True, False],
            "RECOVERY_LOAD_STATE")
    expected_txs = [
        ("223c9a56-d6f6-4141-a800-b7e052175fe1", BASE_DB, "read", False),
        ("8f78201c-0f3d-479d-97cd-464fcf4dfc0a", VARIANTS["V17"], "schema", True),
        ("c79d99a9-741f-4955-8333-a011d943b40b", VARIANTS["V17"], "schema", True),
        ("ec2f1b12-a54c-4954-bc4f-69cb5ad3aa31", VARIANTS["V17"], "write", False),
    ]
    require([(t.get("id"), t.get("database"), t.get("type"), t.get("committed"))
             for t in failure.get("transactions", [])] == expected_txs
            and all(t.get("closed") is True for t in failure["transactions"]),
            "RECOVERY_TRANSACTION_STATE")
    require([load.get("transactionId") for load in loads] == [t[0] for t in expected_txs[1:]],
            "RECOVERY_TRANSACTION_STATE")
    audit = failure.get("http", [])
    require(bool(audit) and all(a.get("status") == 200 for a in audit), "RECOVERY_HTTP_STATE")
    for tx, _, kind, committed in expected_txs:
        operations = [a["path"].rsplit("/", 1)[-1] for a in audit
                      if a.get("path", "").startswith(f"/v1/transactions/{tx}/")]
        require(operations[-1:] == ["close"] and operations.count("commit") == int(committed),
                "RECOVERY_HTTP_STATE")
    return failure


def recover_variants(client, report, baseline, failure_path):
    """이전 V17 schema는 보존하고 fixture만 적재한다. 모든 선검사는 첫 write 전 완료한다."""
    failure = recovery_evidence(failure_path)
    report["recovery"] = {
        "failureEvidence": RECOVERY_FAILURE, "failureSha256": RECOVERY_FAILURE_SHA256,
        "preservedSchemaTransactions": failure["transactions"][1:3],
        "originalSourceHashes": {name: failure["sourceHashes"][name] for name in
                                 ("schema.tql", "functions.tql", "fixture-s1.tql", "queries.json")},
    }
    names = client.database_names()
    require(names.intersection(VARIANTS.values()) == {VARIANTS["V17"]}, "RECOVERY_DATABASE_STATE")
    report["baselineChecks"] = [verify_baseline(client, BASE_DB, baseline)]
    canonical = client.schema(BASE_DB)
    actual = client.schema(VARIANTS["V17"])
    require(actual == canonical, "RECOVERY_SCHEMA_MISMATCH")
    require(len(re.findall(r"\bfun\s+([\w-]+)\s*\(", actual)) == 9
            and set(re.findall(r"\bfun\s+([\w-]+)\s*\(", actual)) == FUNCTIONS,
            "RECOVERY_SCHEMA_MISMATCH")
    report["recovery"]["schemaComparison"] = {
        "method": "기준선 검산한 test_db canonical 전체와 V17 canonical 전체 exact equality",
        "expectedSha256": digest(canonical), "actualSha256": digest(actual),
        "characters": len(actual), "passed": True,
    }
    query = EMPTY_COUNT_QUERY
    with client.transaction(VARIANTS["V17"]) as tx:
        response = client.query(tx, query)
        require(response.get("answerType") == "conceptDocuments"
                and response.get("answers") == [{"count": 0}]
                and type(response["answers"][0]["count"]) is int, "RECOVERY_DATA_NOT_EMPTY")
        report["recovery"]["emptyData"] = {
            "transactionId": tx, "query": query, "querySha256": digest(query),
            "actual": response["answers"], "expected": [{"count": 0}], "passed": True,
        }
    fixture = (ROOT / "fixture-s1.tql").read_text(encoding="utf-8")
    variants = {case: variant_fixture(fixture, case) for case in VARIANTS}
    require(variants["V17"][1]["variantSha256"]
            == failure["variants"][0]["change"]["variantSha256"], "RECOVERY_SOURCE_HASH")
    report["variants"] = []
    for case, db in VARIANTS.items():
        text, change = variants[case]
        entry = {"caseId": case, "database": db, "change": change, "loads": []}
        report["variants"].append(entry)
        if case == "V17":
            # 보존된 두 schema load를 출처와 함께 연결한다. 이번 실행의 schema commit으로 위장하지 않는다.
            entry["created"] = True
            entry["creationOrigin"] = "pinned-failure-evidence"
            entry["loads"] = [dict(load, preservedFrom=RECOVERY_FAILURE)
                              for load in failure["variants"][0]["loads"][:2]]
        else:
            client.create(db)
            entry["created"] = True
            load_sources(client, db, entry, (
                ("schema.tql", "schema", (ROOT / "schema.tql").read_text(encoding="utf-8")),
                ("functions.tql", "schema", (ROOT / "functions.tql").read_text(encoding="utf-8")),
            ))
        load_sources(client, db, entry, (("variant-fixture", "write", text),))
        entry["baseline"] = verify_baseline(client, db, baseline, case)


def verify_preparation(preparation, current_hashes):
    require(preparation.get("command") in {"prepare-variants", "recover-variants"}
            and preparation.get("passed") is True,
            "PREPARATION_NOT_PASSED")
    require(preparation.get("sourceHashes") == current_hashes, "PREPARATION_SOURCE_HASH")
    require(preparation.get("baseUrl") == BASE_URL and preparation.get("version") == "3.14.2",
            "PREPARATION_ENVIRONMENT")
    variants = preparation.get("variants", [])
    require(len(variants) == 4, "PREPARATION_VARIANTS")
    require({(v.get("caseId"), v.get("database")) for v in variants} == set(VARIANTS.items()),
            "PREPARATION_VARIANT_IDS")
    require(all(v.get("created") and v.get("baseline", {}).get("passed") for v in variants),
            "PREPARATION_BASELINE")
    for variant in variants:
        loads = variant.get("loads", [])
        require(len(loads) == 3 and all(load.get("committed") for load in loads),
                "PREPARATION_LOADS")
        require([load.get("source") for load in loads]
                == ["schema.tql", "functions.tql", "variant-fixture"], "PREPARATION_LOAD_ORDER")
    transactions = preparation.get("transactions", [])
    require(bool(transactions) and all(t.get("closed") for t in transactions), "PREPARATION_CLOSE")
    if preparation["command"] == "recover-variants":
        recovery = preparation.get("recovery", {})
        require(recovery.get("failureSha256") == RECOVERY_FAILURE_SHA256
                and recovery.get("schemaComparison", {}).get("passed") is True
                and recovery.get("emptyData", {}).get("passed") is True, "RECOVERY_PROVENANCE")
        failure = recovery_evidence(ROOT / "reports" / RECOVERY_FAILURE)
        require(recovery.get("preservedSchemaTransactions") == failure["transactions"][1:3],
                "RECOVERY_PROVENANCE")
        empty = recovery.get("emptyData", {})
        require(empty.get("query") == EMPTY_COUNT_QUERY
                and empty.get("querySha256") == digest(EMPTY_COUNT_QUERY)
                and empty.get("actual") == [{"count": 0}]
                and type(empty["actual"][0]["count"]) is int
                and empty.get("expected") == [{"count": 0}]
                and any(t.get("id") == empty.get("transactionId") and t.get("type") == "read"
                        and t.get("database") == VARIANTS["V17"] and t.get("closed") is True
                        for t in transactions), "RECOVERY_PROVENANCE")
        schema = recovery["schemaComparison"]
        require(isinstance(schema.get("expectedSha256"), str)
                and re.fullmatch(r"[0-9a-f]{64}", schema["expectedSha256"])
                and schema.get("actualSha256") == schema["expectedSha256"]
                and type(schema.get("characters")) is int and schema["characters"] > 0,
                "RECOVERY_PROVENANCE")
        preserved = next(v for v in variants if v["caseId"] == "V17")
        require(preserved.get("creationOrigin") == "pinned-failure-evidence"
                and preserved["loads"][:2] == [
                    dict(load, preservedFrom=RECOVERY_FAILURE)
                    for load in failure["variants"][0]["loads"][:2]
                ], "RECOVERY_PROVENANCE")


def run_cases(client, report, cases, templates, baseline):
    report["baselineChecks"] = [
        verify_baseline(client, db, baseline, variant)
        for variant, db in [(None, BASE_DB), *VARIANTS.items()]
    ]
    report["results"] = []
    for case in cases:
        inputs = {key: case[key] for key in ("accountId", "documentId", "action")}
        inputs.update(time=TIME, injection=case.get("injection"))
        db = VARIANTS.get(case.get("variant"), BASE_DB)
        actual = evaluate(client, db, inputs, templates)
        checked = compare(case, actual)
        report["results"].append(checked)
        require(checked["passed"], "CASE_ACTUAL_EXPECTED_MISMATCH")
    require(len(report["results"]) == 24, "RESULT_COUNT")


def save_report(report, client):
    """원문 오류는 일절 넣지 않는다. 동적 비밀 반사는 최종 직렬화에서도 제거한다."""
    report["http"] = client.audit
    report["transactions"] = client.lifecycle
    report["finishedUtc"] = utc_now()
    try:
        client.assert_no_secrets(report)
    except ValidationError:
        # 보고서 전체를 포기한다. 비밀로 오염된 trace/path/입력을 재사용하지 않는다.
        report = {"command": report["command"], "passed": False, "error": "SECRET_REFLECTION",
                  "finishedUtc": utc_now()}
    path = ROOT / "reports" / (
        "stage3-" + report["command"] + "-"
        + datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%S%fZ") + ".json"
    )
    with path.open("x", encoding="utf-8") as stream:
        json.dump(report, stream, ensure_ascii=False, indent=2)
        stream.write("\n")
    return path, report["passed"]


def main(argv=None):
    parser = argparse.ArgumentParser(description="승인된 #117 고정 가상 검증 전용")
    parser.add_argument("command", choices=["prepare-variants", "recover-variants", "run"])
    parser.add_argument("--preparation", type=Path, help="run에 필요한 성공 준비 JSON")
    parser.add_argument("--failure", type=Path, help="recover-variants에 필요한 정확한 승인 실패 JSON")
    args = parser.parse_args(argv)
    report = {"command": args.command, "startedUtc": utc_now(), "passed": False,
              "baseUrl": BASE_URL, "version": "3.14.2", "time": TIME,
              "snapshot": "FIXTURE-S1", "baselineEvidence": BASELINE}
    client = TypeDbClient(prepare=args.command != "run", recover=args.command == "recover-variants")
    try:
        cases = validate_cases(load_json(ROOT / "cases.json"))
        report["sourceHashes"] = hashes()
        report["baselineEvidenceSha256"] = hashlib.sha256((ROOT / "reports" / BASELINE).read_bytes()).hexdigest()
        baseline = baseline_evidence()
        templates = load_json(ROOT / "queries.json")["templates"]
        if args.command == "recover-variants":
            require(args.failure is not None, "RECOVERY_REQUIRED")
            recovery_evidence(args.failure)
        if args.command == "run":
            require(args.preparation is not None, "PREPARATION_REQUIRED")
            verify_preparation(load_json(args.preparation), report["sourceHashes"])
            report["preparationEvidenceSha256"] = hashlib.sha256(args.preparation.read_bytes()).hexdigest()
        username, password = credentials()
        report["environment"] = client.connect(username, password)
        username = password = None
        if args.command == "prepare-variants":
            prepare_variants(client, report, baseline)
        elif args.command == "recover-variants":
            recover_variants(client, report, baseline, args.failure)
        else:
            run_cases(client, report, cases, templates, baseline)
        report["passed"] = True
    except Exception as error:
        # 고정 allowlist의 단일 ValidationError 코드만 남긴다. 임의 예외 원문은 기록하지 않는다.
        report["error"] = safe_error_code(error)
    finally:
        path, passed = save_report(report, client)
        client.forget()
    print(("PASS " if passed else "FAIL ") + str(path))
    return 0 if passed else 1


if __name__ == "__main__":
    sys.exit(main())
