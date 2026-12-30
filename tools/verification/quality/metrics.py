"""검증 결과 JSON을 판정한다."""

import argparse
import json
import re
from datetime import date, datetime
from pathlib import Path

TOKEN = r"[A-Za-z0-9_][A-Za-z0-9_.-]{0,254}"
COUNTS = ("passed", "failed", "errors", "skipped", "total")
IDENTITY = ("run_id", "commit", "tree")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def unique_keys(pairs):
    obj = dict(pairs)
    require(len(obj) == len(pairs), "중복 JSON 키")
    return obj


def parse_run(text):
    return json.loads(text, object_pairs_hook=unique_keys)


def read_run(path):
    return parse_run(Path(path).read_text(encoding="utf-8"))


def fields(obj, required, optional=()):
    require(isinstance(obj, dict), "객체가 필요합니다")
    require(set(required) <= obj.keys(), "필수 필드 누락")
    require(obj.keys() <= set(required).union(optional), "허용하지 않은 필드")


def matches(value, pattern):
    return isinstance(value, str) and re.fullmatch(pattern, value) is not None


def number(value):
    require(type(value) is int and value >= 0, "음수가 아닌 정수가 필요합니다")


def candidate(record):
    digest = r"[0-9a-f]{40}(?:[0-9a-f]{24})?"
    require(matches(record["commit"], digest), "전체 커밋 SHA 필요")
    require(record["tree"] == "clean" or matches(record["tree"], digest), "후보 식별값 오류")


def identity(record):
    candidate(record)
    require(matches(record["run_id"], TOKEN), "실행 ID 오류")


def timestamp(value):
    require(matches(value, r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(?:\.\d{1,6})?(?:Z|[+-](?:[01]\d|2[0-3]):[0-5]\d)"),
            "시간대가 포함된 시각 필요")
    try:
        # Python 3.9의 fromisoformat은 소수 초를 3자리 또는 6자리만 허용한다.
        fmt = "%Y-%m-%dT%H:%M:%S.%f%z" if "." in value else "%Y-%m-%dT%H:%M:%S%z"
        return datetime.strptime(value, fmt)
    except ValueError:
        raise ValueError("날짜 또는 시각 오류") from None


def validate_check(check, paths):
    if check["status"] == "NOT_RUN":
        fields(check, ("id", "status"))
        return
    require(check["status"] == "EXECUTED", "검사 상태 오류")
    fields(check, ("id", "status", "exit_code", "counts"), ("evidence",))
    require(type(check["exit_code"]) is int, "종료 코드 오류")
    counts = check["counts"]
    fields(counts, COUNTS)
    for value in counts.values():
        number(value)
    require(sum(counts[name] for name in COUNTS[:-1]) == counts["total"], "검사 합계 불일치")
    if "evidence" in check:
        evidence = check["evidence"]
        fields(evidence, (*IDENTITY, "path"))
        identity(evidence)
        path = evidence["path"]
        require(isinstance(path, str) and all(matches(part, TOKEN) for part in path.split("/")),
                "근거는 안전한 상대 경로만 허용합니다")
        require(path not in paths, "같은 근거 경로 중복")
        paths.add(path)


def validate(data):
    fields(data, (*IDENTITY, "version", "started_at", "finished_at", "kind",
                  "environment", "required", "checks"), ("declared", "evaluation", "verification"))
    require(type(data["version"]) is int and data["version"] == 1, "지원하지 않는 형식 버전")
    identity(data)
    require(timestamp(data["started_at"]) <= timestamp(data["finished_at"]), "시각 순서 오류")
    require(data["kind"] in ("example", "quick", "standard", "full"), "실행 종류 오류")
    fields(data["environment"], ("os", "jdk", "gradle"))
    for value in data["environment"].values():
        require(matches(value, TOKEN), "환경 식별값 오류")
    if "declared" in data:
        number(data["declared"])

    expected = data["required"]
    require(isinstance(expected, dict) and expected, "필수 검사 목록이 비어 있습니다")
    for key, module in expected.items():
        require(matches(key, TOKEN) and matches(module, r"(?::[A-Za-z0-9_-]+)+"), "검사 대상 오류")
    require(isinstance(data["checks"], list), "검사 배열 필요")
    observed = set()
    paths = set()
    for check in data["checks"]:
        fields(check, ("id", "status"), ("exit_code", "counts", "evidence"))
        key = check["id"]
        require(isinstance(key, str) and key in expected and key not in observed, "미등록 또는 중복 검사")
        observed.add(key)
        validate_check(check, paths)
    return expected.keys() - observed


def evidence_issues(data, check):
    if check["status"] == "NOT_RUN":
        return ["NOT_RUN"]
    evidence = check.get("evidence")
    if not evidence:
        return ["NO_EVIDENCE"]
    return [key.upper() + "_MISMATCH" for key in IDENTITY if evidence[key] != data[key]]


def review_context(data):
    """평가 및 독립 검증 이력은 검사 집계와 별개로 반환한다."""
    context = {}
    if "evaluation" in data:
        review = data["evaluation"]
        fields(review, ("round", "stage", "progress", "findings"))
        require(matches(review["round"], r"[0-9]{4}-[0-9]{2}-[0-9]{2}(?:-[0-9]{2})?"), "회차 오류")
        date.fromisoformat(review["round"][:10])
        require(matches(review["stage"], r"0[1-7]"), "단계 오류")
        require(review["progress"] in ("PENDING", "IN_PROGRESS", "COMPLETED", "PARTIAL",
                                       "HOLD", "STALE", "N/A"), "평가 진행 상태 오류")
        require(isinstance(review["findings"], dict), "발견 목록 오류")
        for finding, state in review["findings"].items():
            require(matches(finding, r"F-0[1-7]-[0-9]{3}"), "발견 ID 오류")
            require(state in ("OPEN", "RESOLVED", "PARTIAL", "ACCEPTED", "RECHECK"), "해결 상태 오류")
        context["evaluation"] = review
    if "verification" in data:
        verification = data["verification"]
        fields(verification, ("commit", "tree", "result"))
        candidate(verification)
        require(verification["result"] in ("PENDING", "PASS", "FAIL", "BLOCKED", "N/A"),
                "독립 검증 상태 오류")
        same = all(data[key] == verification[key] for key in ("commit", "tree"))
        context["verification"] = {**verification, "matches_candidate": same}
    return context


def summarize(data):
    """이번 실행의 근거만 합산하고 실패와 미확인 사유를 함께 보존한다."""
    missing = validate(data)
    reasons = {key: ["MISSING_CHECK"] for key in sorted(missing)}
    totals = dict.fromkeys(COUNTS, 0)
    failed = False
    complete = not missing
    for check in data["checks"]:
        key = check["id"]
        issues = evidence_issues(data, check)
        if issues:
            # 명령 종료 코드는 이번 실행에 속한다. XML이 없어도 실패를 유지한다.
            if check.get("exit_code"):
                issues.append("EXIT_CODE")
                failed = True
            reasons[key] = issues
            complete = False
            continue

        counts = check["counts"]
        for field in COUNTS:
            totals[field] += counts[field]
        issues = [field.upper() for field in ("failed", "errors") if counts[field]]
        if check["exit_code"]:
            if not issues:
                # 보고된 실패가 없으면 명령이 모든 검사를 마쳤는지 알 수 없다.
                complete = False
            issues.append("EXIT_CODE")
        if issues:
            failed = True
        if counts["skipped"] or not counts["total"]:
            issues.append("SKIPPED" if counts["skipped"] else "EMPTY")
            complete = False
        if issues:
            reasons[key] = issues

    executed = totals["total"] - totals["skipped"]
    return {
        **review_context(data),
        "verdict": "FAIL" if failed else ("PASS" if complete else "HOLD"),
        "complete": complete,
        "reasons": reasons,
        "counts": totals,
        "executed": executed,
        "pass_rate": totals["passed"] / executed if executed else None,
    }


def compare(before, after):
    """기준 실행 대비 새 실행의 통과율 변화량을 퍼센트포인트로 계산한다."""
    for data in (before, after):
        require(isinstance(data, dict) and type(data.get("version")) is int and data["version"] > 0,
                "형식 버전 오류")
    reasons = []
    delta = None
    if before["version"] != after["version"]:
        reasons.append("VERSION_MISMATCH")
    else:
        old, new = summarize(before), summarize(after)
        for field in ("kind", "required", "environment"):
            if before[field] != after[field]:
                reasons.append(field.upper() + "_MISMATCH")
        if not old["complete"] or not new["complete"]:
            reasons.append("INCOMPLETE")
        if not reasons and before["run_id"] == after["run_id"]:
            reasons.append("SAME_RUN_ID")
        if not reasons:
            delta = round((new["pass_rate"] - old["pass_rate"]) * 100, 6)
    return {
        "comparison": "HOLD" if reasons else "READY",
        "reasons": reasons,
        "pass_rate_delta_pp": delta,
    }


def main():
    parser = argparse.ArgumentParser(description="검증 결과를 판정하거나 두 실행의 통과율을 비교합니다.")
    parser.add_argument("first", help="결과 JSON 또는 비교 기준 JSON")
    parser.add_argument("second", nargs="?", help="비교할 새 결과 JSON")
    args = parser.parse_args()
    try:
        first = read_run(args.first)
        if args.second is None:
            result = summarize(first)
            code = {"PASS": 0, "FAIL": 1, "HOLD": 3}[result["verdict"]]
        else:
            result = compare(first, read_run(args.second))
            code = 0 if result["comparison"] == "READY" else 3
        # 개별 입력이 허용돼도 합계는 정수의 문자열 변환 한도를 넘을 수 있다.
        output = json.dumps(result, ensure_ascii=False, sort_keys=True)
    except (OSError, ValueError, OverflowError, RecursionError):
        # 잘못된 JSON, 원본 값, 로컬 경로를 결과에 복사하지 않는다.
        output = json.dumps({"error": "INPUT_ERROR"})
        code = 2
    print(output)
    return code


if __name__ == "__main__":
    raise SystemExit(main())
