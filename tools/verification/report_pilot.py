"""공식 이슈의 승인 근거 확인과 과거 P4 관측 기록 관리."""
import argparse
from contextlib import contextmanager
import csv
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile

import report_baseline
import report_evidence
import report_evaluation
import report_update

COLUMNS = ("issue", "area", "tier", "risk", "mode", "group", "conditions", "started", "finished",
           "plan_chars", "report_chars", "elapsed_s", "wait_s", "active_s", "editing_s", "copies")


def stamp(value):
    moment = datetime.fromisoformat(value) if value else datetime.now(timezone.utc)
    if moment.tzinfo is None:
        raise ValueError("시각에 시간대가 필요합니다")
    return moment.astimezone(timezone.utc).replace(microsecond=0)


def save(path, record):
    """중단된 쓰기와 중복 실행이 기존 관측을 대체하지 않게 한다."""
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=path.parent, delete=False) as tmp:
        name = Path(tmp.name)
        try:
            tmp.write(json.dumps(record, ensure_ascii=False).encode())
            tmp.close()
            os.link(name, path)
        finally:
            name.unlink(missing_ok=True)


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def finish(args, row):
    end = stamp(args.at)
    elapsed = int((end - stamp(row["started"])).total_seconds())
    if any(n is not None and n < 0 for n in (args.wait, args.editing, args.copies)):
        raise ValueError("관측값은 음수일 수 없습니다")
    if (args.wait or 0) + (args.editing or 0) > elapsed:
        raise ValueError("대기·편집 시간이 경과 시간을 초과합니다")
    path = args.report.resolve()
    number = row["issue"].split("#")[-1]
    if not re.fullmatch(r"task_m\d+_" + number + "_report.md", path.name):
        raise ValueError("이슈 번호와 보고서 경로를 확인하세요")
    plan = ""
    if row["tier"] != "LIGHT":
        source = path.parents[2] / "plans" / path.parent.name / path.name.replace("_report.md", ".md")
        plan = source.read_text(encoding="utf-8-sig")
    text = path.read_text(encoding="utf-8-sig")
    block = report_update.generated_block(text)
    if "waterfall:checks" in text and not block:
        raise ValueError("자동 영역이 변경되어 작성량을 구분할 수 없습니다")
    if block:
        text = text[:block.start()] + text[block.end():]
    if not text.strip() or (row["tier"] != "LIGHT" and not plan.strip()):
        raise ValueError("계획 또는 보고서가 비어 있습니다")
    plan_chars, report_chars, _ = report_baseline.measure(plan, text)
    return dict(row, finished=end.isoformat(), plan_chars=plan_chars, report_chars=report_chars,
                elapsed_s=elapsed, wait_s=args.wait, active_s=None if args.wait is None else elapsed-args.wait,
                editing_s=args.editing, copies=args.copies)


def validate_scope(row):
    tier, risk = row["tier"], row["risk"]
    if (tier == "FULL") != (risk in ("HIGH", "CRITICAL")):
        raise ValueError("Tier와 위험도를 확인하세요")
    if row["mode"] == "BATCH" and (tier, risk) not in {("STANDARD", "MEDIUM"), ("FULL", "HIGH")}:
        raise ValueError("Batch는 Standard MEDIUM과 Full HIGH만 기록합니다. 실제 승인된 모드를 확인하세요")
    if row["conditions"] is not None and row["conditions"] < 1:
        raise ValueError("수락 조건 수는 1 이상이어야 합니다")


def current(start):
    """이전 형식의 최초 기록도 그대로 읽고, 마지막으로 확정한 범위를 적용한다."""
    key = start.name.split(".")[0]
    versions = sorted(start.parent.glob(key + ".*.scope.json"))
    return read(versions[-1] if versions else start), len(versions)


def begin(args, start, done):
    row = {k: vars(args)[k] for k in COLUMNS[:7]}
    validate_scope(row)
    if not start.exists():
        if args.change is not None:
            raise ValueError("변경할 최초 측정이 없습니다")
        row["started"] = stamp(args.at).isoformat()
        save(start, row)
        return row

    previous, count = current(start)
    if row["conditions"] is None:
        row["conditions"] = previous["conditions"]
    changes = {k for k, v in row.items() if previous[k] != v}
    if not changes:
        return read(done) if done.exists() else previous
    if done.exists():
        raise ValueError("종료된 측정은 바꿀 수 없습니다")
    first_count = changes == {"conditions"} and previous["conditions"] is None
    if not first_count and not (args.change or "").strip():
        raise ValueError("분류나 조건 수를 바꾸려면 --change에 승인 근거를 적으세요")
    row.update(started=previous["started"], recorded=stamp(None).isoformat(),
               reason=(args.change or "").strip() or "최초 조건 수 확정")
    key = start.name.split(".")[0]
    save(start.parent / f"{key}.{count + 1:06d}.scope.json", row)
    return row


def totals(start):
    key = start.name.split(".")[0]
    result = {"editing": None, "copies": None}
    for path in sorted(start.parent.glob(key + ".*.observation.json")):
        entry = read(path)
        for field in result:
            value = entry[field]
            if value is not None:
                if type(value) is not int or value < 0:
                    raise ValueError(f"관측값 확인 필요 {path.name}")
                result[field] = (result[field] or 0) + value
    return result


def observe(args, start):
    if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,47}", args.entry):
        raise ValueError("관측 ID는 영문 소문자·숫자로 시작하고 -와 _를 포함해 48자까지 가능합니다")
    record = dict(editing=args.editing, copies=args.copies)
    values = [v for v in record.values() if v is not None]
    if not values or min(values) < 0:
        raise ValueError("증분을 하나 이상 0 이상의 정수로 입력하세요")
    path = start.with_suffix("").with_suffix(f".{args.entry}.observation.json")
    if not path.exists():
        save(path, record)
    elif read(path) != record:
        raise ValueError("다른 관측에 사용한 ID입니다")
    return totals(start)


def confirm(args, start):
    for field, total in totals(start).items():
        value = getattr(args, field)
        if field in args.observed:
            if value is not None or total is None:
                raise ValueError(f"{field} 누적 기록이 필요하며 직접 입력과 함께 쓸 수 없습니다")
            setattr(args, field, total)
        elif total is not None and value is not None and value < total:
            raise ValueError(f"{field} 전체 값이 누적 기록보다 작습니다")


def show_status(start, done):
    if done.exists():
        row = read(done)
        fields = ("active_s", "editing_s", "copies")
        print("종료 · " + " · ".join(f"{k}={row[k] if row[k] is not None else 'NA'}" for k in fields))
    else:
        current(start)
        values = totals(start)
        print("진행 중 · 미확정 · " + " · ".join(
            f"{k}={v if v is not None else '미관측'}" for k, v in values.items()))
        print("검증자와 보고서 편집까지 확인한 항목만 finish --observed로 확정하세요. 외부 대기는 --wait로 지정하세요.")


@contextmanager
def issue_lock(folder, key):
    """같은 이슈의 관측 추가와 종료가 겹치면 재시도하게 한다."""
    folder.mkdir(parents=True, exist_ok=True)
    path = folder / (key + ".lock")
    try:
        path.touch(exist_ok=False)
    except FileExistsError as error:
        raise ValueError(f"다른 작업의 종료를 확인한 후 재시도하세요. {path}") from error
    try:
        yield
    finally:
        path.unlink()


def record(args, start, done):
    if args.action == "start":
        return begin(args, start, done)
    if done.exists():
        raise ValueError("이미 종료된 이슈입니다. status로 확인하세요")
    row, _ = current(start)
    validate_scope(row)
    if args.action == "observe":
        return observe(args, start)
    if row["conditions"] is None:
        raise ValueError("start에 수락 조건 수를 지정한 후 종료하세요")
    confirm(args, start)
    row = finish(args, row)
    save(done, row)
    missing = [key for key in ("active_s", "editing_s", "copies") if row[key] is None]
    if missing:
        print("미측정 NA · " + ", ".join(missing), file=sys.stderr)
    return row


def run(args):
    if args.action == "history":
        import report_history
        print(report_history.summary(args.base))
        return
    common = subprocess.check_output(["git", "rev-parse", "--path-format=absolute", "--git-common-dir"],
                                     encoding="utf-8").strip()
    folder = Path(common) / "p4-observations"
    if args.action in ("list", "evaluate"):
        rows = []
        for path in sorted(folder.glob("*.start.json")):
            done = path.with_suffix("").with_suffix(".finish.json")
            rows.append(read(done) if done.exists() else current(path)[0])
        if args.action == "list":
            writer = csv.writer(sys.stdout, lineterminator="\n")
            writer.writerow(COLUMNS)
            for row in rows:
                writer.writerow(["NA" if row.get(key) is None else row[key] for key in COLUMNS])
        else:
            if args.project:
                rows = [r for r in rows if r["issue"].rsplit("#", 1)[0] == args.project]
                if not rows:
                    raise ValueError("해당 프로젝트의 측정 기록이 없습니다")
            for row in rows:
                validate_scope(row)
            evidence = (read(args.evidence) if args.evidence else
                        report_evidence.stored(folder, [r["issue"] for r in rows]))
            print(report_evaluation.summary(rows, evidence))
        return

    if not re.fullmatch(r"(github|gitlab):[\w.-]+(?:/[\w.-]+)+#[1-9]\d*", args.issue):
        raise ValueError("예시 github:NowOne/now-msa#364")
    key = hashlib.sha256(args.issue.encode()).hexdigest()
    start = folder / (key + ".start.json")
    done = folder / (key + ".finish.json")
    if args.action in ("link", "check"):
        existing = report_evidence.stored(folder, [args.issue])
        if args.action == "check" and not start.exists() and not done.exists() and args.issue not in existing:
            print(json.dumps(report_evidence.verify_approval(args.issue), ensure_ascii=False))
            return
        if not done.exists():
            raise ValueError("측정 종료 후 품질 근거를 확인하세요")
        row = read(done)
        if row["issue"] != args.issue:
            raise ValueError("측정 이슈가 다릅니다")
        if args.action == "check":
            row = report_evidence.check(row, existing.get(args.issue, {}))
        else:
            row = report_evidence.review(row, args.approved, args.problem)
            if args.issue not in existing:
                save(folder / (key + ".evidence.json"), dict(issue=args.issue, review=row))
            elif existing[args.issue] != row:
                raise ValueError("기존 품질 근거를 덮어쓸 수 없습니다")
    elif args.action == "status":
        show_status(start, done)
        return
    else:
        with issue_lock(folder, key):
            row = record(args, start, done)
    print(json.dumps(row, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    history = commands.add_parser("history", help="Git과 보고서로 이슈 처리 구간·문서량·검증 이력 조회")
    history.add_argument("--base", required=True, help="조회에서 제외할 시작 기준 커밋")
    commands.add_parser("list")
    evaluate = commands.add_parser("evaluate", help="R4 표본과 목표 달성 여부를 읽기 전용으로 확인")
    evaluate.add_argument("--project", help="플랫폼과 저장소 (예: github:NowOne/now-msa)")
    evaluate.add_argument("--evidence", type=Path, help="이슈별 승인·검증·품질 확인 근거 JSON")
    commands.add_parser("check", help="측정 등록 없이 독립 승인 근거 대조, 과거 P4는 저장된 품질 근거도 확인").add_argument("issue")
    link = commands.add_parser("link", help="최종 승인 뒤 독립 검증 근거 연결")
    link.add_argument("issue")
    link.add_argument("--approved", help="상태 이력과 추가 대조할 승인 보고서 커밋 SHA")
    verdict = link.add_mutually_exclusive_group(required=True)
    verdict.add_argument("--reviewed", action="store_true", help="네 가지 품질 위반이 없음을 직접 확인")
    verdict.add_argument("--problem", action="append", choices=report_evaluation.PROBLEMS)
    start = commands.add_parser("start")
    end = commands.add_parser("finish")
    for sub in (start, end):
        sub.add_argument("issue")
        sub.add_argument("--at", help="실제 승인 또는 요청 시각 ISO 8601, 생략 시 현재")
    start.add_argument("area", choices=("ui", "backend", "quality", "other"))
    start.add_argument("tier", choices=("LIGHT", "STANDARD", "FULL"))
    start.add_argument("risk", choices=("LOW", "MEDIUM", "HIGH", "CRITICAL"))
    start.add_argument("mode", choices=("INTERACTIVE", "BATCH"))
    start.add_argument("group", choices=("manual", "pilot"))
    start.add_argument("conditions", type=int, nargs="?", help="계획에서 확정한 수락 조건 수")
    start.add_argument("--change", help="기존 측정 범위를 바꿀 때 참조할 승인 근거")
    end.add_argument("report", type=Path)
    end.add_argument("--wait", type=int, help="외부 대기 초")
    commands.add_parser("status", help="미확정 관측 또는 종료값 확인").add_argument("issue")
    entry = commands.add_parser("observe", help="작업 중 직접 관측한 증분 기록")
    entry.add_argument("issue")
    entry.add_argument("entry", help="이슈 안에서 고유한 관측 ID")
    for sub in (entry, end):
        sub.add_argument("--editing", type=int, help="직접 편집 초")
        sub.add_argument("--copies", type=int, help="중복 전사 횟수")
    end.add_argument("--observed", nargs="+", choices=("editing", "copies"), default=[],
                     help="작업 전체를 관측한 항목의 누적값 사용")
    args = parser.parse_args()
    try:
        run(args)
    except (ValueError, KeyError, IndexError, OSError, subprocess.CalledProcessError) as error:
        parser.error(str(error))


if __name__ == "__main__":
    main()
