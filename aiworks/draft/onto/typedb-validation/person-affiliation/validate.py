"""정적 작성: 빈 상태 검사·승인 해시 적재 흐름. 실제 DB 적용은 별도 승인 실행이다."""

import argparse
import datetime
import hashlib
import json
from pathlib import Path
import re

from typedb_http import (BASE_URL, DATABASE, TypeDbClient, ValidationError,
                         credentials, require, safe_error_code)

ROOT = Path(__file__).resolve().parent
SOURCE_NAMES = ("typedb_http.py", "validate.py", "test_validation.py", "README.md", ".gitignore")
SOURCE_NAMES += ("schema.tql", "functions.tql", "fixture.tql", "queries.json", "cases.json")
LOADS = (("schema.tql", "schema"), ("functions.tql", "schema"), ("fixture.tql", "write"))
TYPE_QUERIES = {
    kind: f'match {kind} $type; reduce $count = count; fetch {{"count": $count}};'
    for kind in ("entity", "relation", "attribute")
}


def source_hashes():
    return {name: hashlib.sha256((ROOT / name).read_bytes()).hexdigest()
            for name in SOURCE_NAMES}


def source_digest(hashes):
    """이름까지 포함한 결정적 소스 묶음 해시. 자격 정보는 입력하지 않는다."""
    return hashlib.sha256(json.dumps(hashes, sort_keys=True).encode("utf-8")).hexdigest()


RAW_PLACEHOLDERS = {"type", "logicalType", "attribute", "time"}
IDENTIFIER = re.compile(r"[a-z][a-z-]*")
DATETIME = re.compile(r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}")


def render(template, values):
    """타입/속성/시각은 리터럴로, 식별자 값은 JSON 문자열로 치환한다."""
    def replace(match):
        key = match.group(1)
        require(key in values, "MISSING_PARAMETER")
        value = values[key]
        if key in RAW_PLACEHOLDERS:
            text = str(value)
            if key == "time":
                require(DATETIME.fullmatch(text) is not None, "TIME_FORMAT")
            else:
                require(IDENTIFIER.fullmatch(text) is not None, "IDENTIFIER_FORMAT")
            return text
        require(type(value) is str, "IDENTIFIER_FORMAT")
        return json.dumps(value, ensure_ascii=False)

    return re.sub(r"\{\{(\w+)\}\}", replace, template)


def normalize(value):
    """datetime 소수점 표기를 기대값 형식으로 정규화한다."""
    if type(value) is str:
        return re.sub(r"\.0+$", "", value)
    if type(value) is dict:
        return {key: normalize(item) for key, item in value.items()}
    if type(value) is list:
        return [normalize(item) for item in value]
    return value


def canonical(rows):
    """집합 비교를 위해 중복을 제거한 정렬 문자열 목록을 만든다."""
    return sorted({json.dumps(normalize(row), sort_keys=True, ensure_ascii=False)
                   for row in rows})


def baseline(client):
    """기준선 기대값과 실제 조회를 집합 비교한다. 쓰기는 하지 않는다."""
    contract = json.loads((ROOT / "queries.json").read_text(encoding="utf-8"))
    queries = contract["queries"]
    expected = contract["baselineExpected"]
    moment = contract["evaluationTimeUtc"]
    report = {"operation": "baseline", "url": BASE_URL, "database": DATABASE,
              "status": "failed", "writesPerformed": False,
              "sourceSha256": source_hashes(), "version": client.version,
              "checks": [], "failures": []}

    def compare(label, template, values, want):
        print(f"baseline check {label}", flush=True)
        rendered = render(template, values)
        with client.transaction() as tx:
            result = client.query(tx, rendered)
        require(result["answerType"] == "conceptDocuments", "ANSWER_TYPE")
        rows = [normalize(row) for row in result["answers"]]
        ok = canonical(rows) == canonical(want)
        report["checks"].append({"label": label, "actualCount": len(rows),
                                 "expectedCount": len(want), "passed": ok})
        if not ok:
            report["failures"].append(label)
        return ok

    try:
        for type_name, ids in expected["oidsByType"].items():
            compare(f"inventory:{type_name}", queries["inventory"], {"type": type_name},
                    [{"oid": value} for value in ids])
        for logical in ("principal", "organization", "resource", "affiliation"):
            compare(f"logical:{logical}", queries["logical-abstraction"],
                    {"logicalType": logical}, [{"count": 0}])
        compare("ends", queries["ends"], {"type": "employment"}, expected["ends"])
        compare("workforce-users", queries["workforce-users"], {"time": moment},
                expected["workforce-users"])
        compare("active-affiliations:P1", queries["active-affiliations"],
                {"person": "P1", "time": moment}, expected["active-affiliations:P1"])
        compare("active-employments:P1", queries["active-employments"],
                {"person": "P1", "time": moment}, expected["active-employments:P1"])
        compare("active-advisories:P1", queries["active-advisories"],
                {"person": "P1", "time": moment}, expected["active-advisories:P1"])
        for person in ("P1", "P2", "P3", "P4"):
            compare(f"active-memberships:{person}", queries["active-memberships"],
                    {"person": person, "time": moment}, expected[f"active-memberships:{person}"])
        for root in ("O1", "O7"):
            compare(f"active-descendants:{root}", queries["active-descendants"],
                    {"root": root, "time": moment}, expected[f"active-descendants:{root}"])
        annotations = expected["read-candidate-annotations"]
        for index, (person, resource) in enumerate((("P1", "D1"), ("P1", "D2"), ("P1", "D3"),
                                                   ("P2", "D2"), ("P2", "D3"), ("P3", "D3"))):
            compare(f"read-candidates:{person}:{resource}", queries["read-candidates"],
                    {"person": person, "resource": resource, "time": moment},
                    [expected["read-candidates"][index]])
        for person, resource in (("P2", "D2"), ("P1", "D2"), ("P4", "D2")):
            compare(f"deny-candidates:{person}:{resource}", queries["deny-candidates"],
                    {"person": person, "resource": resource, "time": moment}, [])
        for name in queries:
            if (name.startswith("organization-integrity") or name.startswith("resource-integrity")
                    or name == "membership-integrity"):
                compare(name, queries[name], {"time": moment}, [])
        report["status"] = "passed" if not report["failures"] else "failed"
    except Exception as error:
        report["error"] = safe_error_code(error)
    report["transactions"] = [dict(record) for record in client.lifecycle]
    report["http"] = [dict(entry) for entry in client.audit]
    client.assert_no_secrets(report)
    return report


def inspect(client):
    """타입 수는 실제 조회, 인스턴스 부재는 타입 전무에 따른 추론으로 분리한다."""
    report = {
        "operation": "inspect", "url": BASE_URL, "database": DATABASE,
        "status": "failed", "sourceSha256": source_hashes(),
        "version": client.version, "writesPerformed": False,
        "typeCounts": {}, "instanceCounts": None,
        "instanceAbsenceBasis": "not-established",
    }
    try:
        require(client.database_exists(), "DATABASE_MISSING")
        schema = client.schema()
        report["schemaSha256"] = hashlib.sha256(schema.encode("utf-8")).hexdigest()
        normalized = re.sub(r"#[^\n]*", "", schema).strip()
        require(normalized in ("", "define"), "SCHEMA_NOT_EMPTY")
        report["schemaEmpty"] = True
        with client.transaction() as tx:
            for kind, query in TYPE_QUERIES.items():
                result = client.query(tx, query)
                answers = result["answers"]
                require(result["answerType"] == "conceptDocuments"
                        and type(answers) is list and len(answers) == 1
                        and type(answers[0]) is dict and set(answers[0]) == {"count"}
                        and type(answers[0]["count"]) is int
                        and 0 <= answers[0]["count"] <= 2**63 - 1, "TYPE_COUNT_FORMAT")
                report["typeCounts"][kind] = answers[0]["count"]
                require(answers[0]["count"] == 0, "TYPES_EXIST")
        report["instanceAbsenceBasis"] = "inferred-from-empty-schema-and-zero-defined-types"
        report["status"] = "passed"
    except Exception as error:
        report["error"] = safe_error_code(error)
    report["transactions"] = [dict(record) for record in client.lifecycle]
    report["http"] = [dict(entry) for entry in client.audit]
    client.assert_no_secrets(report)
    return report


def write_report(report):
    """자유 형식 외부 오류 대신 inspect가 구성한 정제 보고서를 저장한다."""
    directory = ROOT / "reports"
    directory.mkdir(exist_ok=True)
    stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%S%fZ")
    require(report.get("operation") in {"inspect", "prepare", "baseline", "cases",
                                       "apply-functions"}, "REPORT_FAILURE")
    path = directory / f"{report['operation']}-{stamp}.json"
    path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return path


def prepare(client, approved_source_sha256):
    """명시 해시 승인·빈 DB 게이트 후 분리 commit. 실패 시 중단하며 복구하지 않는다."""
    report = {
        "operation": "prepare", "url": BASE_URL, "database": DATABASE,
        "status": "failed", "writesPerformed": False, "loads": [],
        "persistedOids": {}, "persistedVerification": False,
        "sourceOrder": [name for name, _ in LOADS],
        "version": client.version,
    }
    try:
        require(client._approved_write, "WRITE_APPROVAL_REQUIRED")
        hashes = source_hashes()
        report["sourceSha256"] = hashes
        report["sourceBundleSha256"] = source_digest(hashes)
        require(type(approved_source_sha256) is str
                and approved_source_sha256 == report["sourceBundleSha256"],
                "SOURCE_APPROVAL_MISMATCH")
        # 승인한 바이트를 메모리에 고정하고 질의 직전 파일을 다시 읽지 않는다.
        contents = {name: (ROOT / name).read_bytes() for name in
                    ("schema.tql", "functions.tql", "fixture.tql", "queries.json")}
        require(all(hashlib.sha256(raw).hexdigest() == hashes[name]
                    for name, raw in contents.items()), "SOURCE_CHANGED")
        baseline = inspect(client)
        report["baseline"] = baseline
        require(baseline["status"] == "passed", "PREPARATION_GATE_FAILED")
        for sequence, (name, kind) in enumerate(LOADS, start=1):
            load = {"sequence": sequence, "source": name, "sourceSha256": hashes[name],
                    "transactionType": kind, "transactionId": None,
                    "queryResponse": None, "commitResponse": None,
                    "committed": False, "closed": False}
            report["loads"].append(load)
            try:
                with client.transaction(kind) as tx:
                    load["transactionId"] = tx
                    record = client.transactions[tx]
                    report["writesPerformed"] = True
                    result = client.query(tx, contents[name].decode("utf-8"))
                    # 외부 결과 값 대신 검증된 응답 분류·개수만 보존한다.
                    load["queryResponse"] = {
                        "queryType": result["queryType"], "answerType": result["answerType"],
                        "answerCount": (None if result["answers"] is None
                                        else len(result["answers"])),
                        "query": None, "warning": None,
                    }
                    client.commit(tx)
                    load["commitResponse"] = {"status": client.audit[-1]["status"],
                                              "emptyBody": True}
            finally:
                if "record" in locals():
                    load["committed"] = record["committed"]
                    load["closed"] = record["closed"]
                    del record
        # 새 read 거래에서 oid 실재를 대조한다. 기대값을 실제 응답으로 대체하지 않는다.
        contract = json.loads(contents["queries.json"].decode("utf-8"))
        expected = contract["baselineExpected"]["oidsByType"]
        with client.transaction() as tx:
            for type_name, ids in expected.items():
                require(re.fullmatch(r"[a-z][a-z-]*", type_name), "PERSISTED_OIDS")
                query = contract["queries"]["inventory"].replace("{{type}}", type_name)
                result = client.query(tx, query)
                rows = result["answers"]
                require(result["answerType"] == "conceptDocuments"
                        and all(type(row) is dict and set(row) == {"oid"}
                                and type(row["oid"]) is str for row in rows),
                        "PERSISTED_OIDS")
                actual = [row["oid"] for row in rows]
                require(len(actual) == len(set(actual)) and set(actual) == set(ids),
                        "PERSISTED_OIDS")
                # 검증된 선언 oid만 보고서에 남기며 외부 문자열은 반사하지 않는다.
                report["persistedOids"][type_name] = sorted(actual)
        report["persistedVerification"] = True
        report["status"] = "passed"
    except Exception as error:
        report["error"] = safe_error_code(error)
    report["transactions"] = [dict(record) for record in client.lifecycle]
    report["http"] = [dict(entry) for entry in client.audit]
    client.assert_no_secrets(report)
    return report


def stored_function_names(client):
    """현재 DB에 저장된 함수 이름을 스키마 본문에서 읽는다."""
    schema = client.schema()
    return sorted(set(re.findall(r"(?m)^fun ([a-z0-9-]+)\(", schema)))


def apply_functions(client):
    """저장 함수만 교체한다. 타입과 데이터는 건드리지 않는다."""
    report = {"operation": "apply-functions", "url": BASE_URL, "database": DATABASE,
              "status": "failed", "writesPerformed": False, "sourceSha256": source_hashes(),
              "version": client.version, "undefined": [], "defined": []}
    try:
        require(client._approved_write, "WRITE_APPROVAL_REQUIRED")
        require(client._approved_schema_rewrite, "WRITE_APPROVAL_REQUIRED")
        hashes = source_hashes()
        report["sourceBundleSha256"] = source_digest(hashes)
        existing = stored_function_names(client)
        report["existingFunctions"] = existing
        contents = (ROOT / "functions.tql").read_bytes()
        require(hashlib.sha256(contents).hexdigest() == hashes["functions.tql"],
                "SOURCE_CHANGED")
        text = contents.decode("utf-8")
        declared = sorted(set(re.findall(r"(?m)^fun ([a-z0-9-]+)\(", text)))
        report["declaredFunctions"] = declared
        with client.transaction("schema") as tx:
            for name in existing:
                client.query(tx, f"undefine fun {name};")
                report["undefined"].append(name)
            client.query(tx, text)
            report["defined"] = declared
            client.commit(tx)
        report["writesPerformed"] = True
        report["status"] = "passed"
    except Exception as error:
        report["error"] = safe_error_code(error)
    report["transactions"] = [dict(record) for record in client.lifecycle]
    report["http"] = [dict(entry) for entry in client.audit]
    client.assert_no_secrets(report)
    return report


def run_case_checks(client, queries, case, moment, entry):
    """조건의 검사들을 실행하고 실패 목록을 돌려준다. 정적 단언도 함께 처리한다."""
    failures = []
    kind = "read"
    with client.transaction(kind) as tx:
        for check in case["checks"]:
            if check.get("schemaContains"):
                source = (ROOT / "schema.tql").read_text(encoding="utf-8")
                ok = check["schemaContains"] in source
                entry["checks"].append({"label": check["label"], "passed": ok})
                if not ok:
                    failures.append(f"{case['id']}:{check['label']}")
                continue
            values = dict(check.get("values") or {})
            values.setdefault("time", moment)
            print(f"  check {case['id']}/{check['label']}", flush=True)
            result = client.query(tx, render(queries[check["query"]], values))
            rows = [normalize(row) for row in (result["answers"] or [])]
            ok = canonical(rows) == canonical(check["expect"])
            record = {"label": check["label"], "actualCount": len(rows),
                      "expectedCount": len(check["expect"]), "passed": ok}
            if not ok:
                record["actual"] = rows
            entry["checks"].append(record)
            if not ok:
                failures.append(f"{case['id']}:{check['label']}")
    return failures


def run_cases(client):
    """PA/RH 조건을 독립 변형으로 실행한다. 변형은 커밋하지 않아 기본 사실이 보존된다."""
    contract = json.loads((ROOT / "cases.json").read_text(encoding="utf-8"))
    queries = json.loads((ROOT / "queries.json").read_text(encoding="utf-8"))["queries"]
    moment = contract["evaluationTimeUtc"]
    report = {"operation": "cases", "url": BASE_URL, "database": DATABASE,
              "status": "failed", "writesPerformed": False, "sourceSha256": source_hashes(),
              "version": client.version, "cases": [], "failures": [],
              "summary": {"total": 0, "passed": 0, "conditional": 0, "failed": 0}}

    for case in contract["cases"]:
        entry = {"id": case["id"], "category": case["category"],
                 "classification": case["classification"], "checks": [],
                 "variantStatements": len(case.get("variant") or [])}
        report["cases"].append(entry)
        report["summary"]["total"] += 1
        case_failures = []
        print(f"case {case['id']} start", flush=True)
        try:
            if case.get("expectVariantError"):
                # 변형 자체가 거부되어야 하는 조건이다. 거래 생성·종료 오류와
                # 서버가 변형 질의를 거부한 경우를 구분한다.
                with client.transaction("write") as tx:
                    for statement in case.get("variant") or []:
                        try:
                            client.query(tx, statement)
                        except Exception as inner:
                            # 변형 질의 단계에서 서버가 거부한 경우만 거절로 인정한다.
                            entry["variantFailureStage"] = "query"
                            raise
                entry["variantRejected"] = False
                case_failures.append(f"{case['id']}:variant-not-rejected")
            else:
                with client.transaction("write" if case.get("variant") else "read") as tx:
                    for statement in case.get("variant") or []:
                        client.query(tx, statement)
                    for check in case["checks"]:
                        if check.get("schemaContains"):
                            source = (ROOT / "schema.tql").read_text(encoding="utf-8")
                            ok = check["schemaContains"] in source
                            entry["checks"].append({"label": check["label"], "passed": ok})
                            if not ok:
                                case_failures.append(f"{case['id']}:{check['label']}")
                            continue
                        values = dict(check.get("values") or {})
                        values.setdefault("time", moment)
                        print(f"  check {case['id']}/{check['label']}", flush=True)
                        result = client.query(tx, render(queries[check["query"]], values))
                        rows = [normalize(row) for row in (result["answers"] or [])]
                        ok = canonical(rows) == canonical(check["expect"])
                        record = {"label": check["label"], "actualCount": len(rows),
                                  "expectedCount": len(check["expect"]), "passed": ok}
                        if not ok:
                            record["actual"] = rows
                        entry["checks"].append(record)
                        if not ok:
                            case_failures.append(f"{case['id']}:{check['label']}")
        except Exception as error:
            code = safe_error_code(error)
            closed = bool(client.lifecycle) and bool(client.lifecycle[-1].get("closed"))
            if (case.get("expectVariantError")
                    and code == "HTTP_STATUS_FAILURE"
                    and entry.get("variantFailureStage") == "query"
                    and closed):
                # 서버가 요청을 거부하고 해당 거래가 정상 종료된 경우만 거절로 인정한다.
                # 통신 오류나 거래 종료 실패는 실패로 처리한다.
                entry["variantRejected"] = True
                entry["variantErrorCode"] = code
                try:
                    case_failures.extend(run_case_checks(client, queries, case, moment, entry))
                except Exception as inner:
                    entry["error"] = safe_error_code(inner)
                    case_failures.append(f"{case['id']}:check-error:{safe_error_code(inner)}")
            else:
                entry["error"] = code
                case_failures.append(f"{case['id']}:variant-or-query-error:{code}")
        if case.get("combination") == "deny-wins":
            # 금지 우선 결합은 DB 함수가 아니라 검증기 규칙이다. 두 witness가 모두 있으면
            # 금지 쪽을 먼저 본다는 규칙을 기록하고 최종 인가 함수 아님을 명시한다.
            deny_rows = 0
            allow_rows = 0
            for record in entry["checks"]:
                if record["label"].startswith("deny-candidates"):
                    deny_rows = record.get("actualCount", 0)
                elif record["label"].startswith("read-candidates"):
                    allow_rows = record.get("actualCount", 0)
            entry["combinedDecision"] = ("DENY" if deny_rows and allow_rows
                                         else ("DENY" if deny_rows else
                                               ("CANDIDATE" if allow_rows else "NONE")))
            entry["combinationRule"] = "deny-wins (검증기 규칙, DB 최종 인가 함수 아님)"
        report["failures"].extend(case_failures)
        if case_failures:
            report["summary"]["failed"] += 1
        elif case["classification"] == "conditional":
            report["summary"]["conditional"] += 1
        else:
            report["summary"]["passed"] += 1
    report["status"] = "passed" if not report["failures"] else "failed"
    report["transactions"] = [dict(record) for record in client.lifecycle]
    report["http"] = [dict(entry) for entry in client.audit]
    client.assert_no_secrets(report)
    return report


def main():
    parser = argparse.ArgumentParser(description="test_db 빈 상태 검사·승인 해시 기반 적재·기준선·조건 검증")
    parser.add_argument("command", choices=["inspect", "prepare", "baseline", "cases",
                                           "apply-functions"])
    parser.add_argument("--approved-source-sha256",
                        help="별도로 검토·승인한 소스 묶음 SHA256. 비밀 입력이 아님")
    args = parser.parse_args()
    client = TypeDbClient(approved_write=args.command in ("prepare", "cases", "apply-functions"),
                          approved_schema_rewrite=args.command == "apply-functions")
    try:
        username, password = credentials()
        client.connect(username, password)
        del username, password
        if args.command == "inspect":
            report = inspect(client)
        elif args.command == "prepare":
            report = prepare(client, args.approved_source_sha256)
        elif args.command == "baseline":
            report = baseline(client)
        elif args.command == "apply-functions":
            report = apply_functions(client)
        else:
            report = run_cases(client)
        write_report(report)
        print(report["status"])
        return 0 if report["status"] == "passed" else 1
    except Exception as error:
        print(safe_error_code(error))
        return 1
    finally:
        client.forget()


if __name__ == "__main__":
    raise SystemExit(main())
