"""CMS #12 익명 관찰. 한 파일에는 같은 후보의 같은 회차만 기록한다."""
import argparse
import csv
import json
import math
import statistics
from pathlib import Path

CANDIDATE = "2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac"
AUDIENCE = {"자유게시판 게시": "사내전체", "부서 게시판 게시": "소속부서",
            "댓글 작성": "사내전체", "답글 작성": "소속부서"}
SECONDS = {"공지 게시": 60, "사진 뉴스 게시": 180, "페이지 수정·검토 요청": 60,
           "메뉴 연결": 120, "예약 설정": 30}
CLICKS = {"자유게시판 게시": 1, "부서 게시판 게시": 1, "게시 중단": 2}
TASKS = {"직원": [*AUDIENCE, "본인 항목 수정·삭제"], "운영자": [*SECONDS, "게시 중단"]}
COUNTS = ("오조작", "오게시", "의도치않은공개", "무단접근", "입력유실")
OUTCOMES = ("무도움완료", "도움요청", "포기", "실패")
FIELDS = ("후보SHA256", "회차", "역할", "배정인원", "참여자", "과업", "기기", "입력방식",
          "결과", "소요초", "조작수", "예상독자", *COUNTS, "막힌지점", "원인", "조치")


def assignments(staff, operators, stage):
    if not (3 <= staff <= 5 and 3 <= operators <= 5 and stage >= 1):
        raise ValueError("역할별 3~5명, 회차는 1 이상이어야 합니다.")
    for role, total in (("직원", staff), ("운영자", operators)):
        for number in range(1, total + 1):
            for task in TASKS[role]:
                yield dict.fromkeys(FIELDS, "") | {
                    "후보SHA256": CANDIDATE, "회차": str(stage), "역할": role, "배정인원": str(total),
                    "참여자": f"P{number:02}", "과업": task,
                }


def create(path, staff, operators, stage):
    rows = list(assignments(staff, operators, stage))
    with path.open("x", encoding="utf-8-sig", newline="") as out:
        writer = csv.DictWriter(out, fieldnames=FIELDS)
        writer.writeheader()
        writer.writerows(rows)


def check(row, line):
    task, outcome, audience = row["과업"], row["결과"], row["예상독자"]
    if outcome and outcome not in OUTCOMES:
        raise ValueError(f"{line}행 결과는 {', '.join(OUTCOMES)} 중 하나여야 합니다.")
    if audience not in ("", "사내전체", "소속부서", "모름", "해당없음"):
        raise ValueError(f"{line}행 예상독자 확인")
    for key in (*COUNTS, "조작수"):
        if row[key] and not row[key].isdecimal():
            raise ValueError(f"{line}행 {key}는 0 이상 정수로 기록하세요.")
    if row["소요초"]:
        elapsed = float(row["소요초"])
        if not math.isfinite(elapsed) or elapsed < 0 or (elapsed == 0 and outcome == "무도움완료"):
            raise ValueError(f"{line}행 소요초 확인")
    required = ["기기", "입력방식", "결과", "소요초", *COUNTS]
    if task in AUDIENCE:
        required.append("예상독자")
    if task in CLICKS:
        required.append("조작수")
        if outcome == "무도움완료" and row["조작수"] and int(row["조작수"]) == 0:
            raise ValueError(f"{line}행 완료 과업의 조작 수 확인")
    if task in AUDIENCE and outcome == "무도움완료" and audience == "해당없음":
        raise ValueError(f"{line}행 게시 직전 예상독자 확인")
    return [key for key in required if not row[key]]


def summarize(rows):
    missing = sum(bool(row["누락"]) for row in rows)
    result = {"배정": len(rows), "미입력": missing}
    metrics = (*OUTCOMES, "무도움완료율(%)", *COUNTS, "독자오인", "중앙값초", "최장초", "목표초과")
    if missing:
        return result | dict.fromkeys(metrics) | {"판정": "자료미비"}

    times = []
    for key in (*COUNTS, *OUTCOMES, "독자오인", "목표초과"):
        result[key] = 0
    for row in rows:
        task = row["과업"]
        seconds = float(row["소요초"])
        times.append(seconds)
        for key in COUNTS:
            result[key] += int(row[key])
        wrong = task in AUDIENCE and row["예상독자"] not in (AUDIENCE[task], "해당없음")
        result["독자오인"] += wrong
        outcome = row["결과"]
        if outcome == "무도움완료" and (wrong or any(int(row[k]) for k in COUNTS[1:])):
            outcome = "실패"
        result[outcome] += 1
        if task in SECONDS:
            result["목표초과"] += seconds > SECONDS[task]
        if task in CLICKS:
            result["목표초과"] += int(row["조작수"]) > CLICKS[task]
    result["중앙값초"] = statistics.median(times)
    result["최장초"] = max(times)
    result["무도움완료율(%)"] = round(100 * result["무도움완료"] / len(rows), 2)
    passed = result["무도움완료"] * 10 >= 9 * len(rows) and not result["목표초과"]
    result["판정"] = "충족" if passed and not any(result[k] for k in COUNTS[1:]) else "미달"
    return result


def report(rows):
    if not rows or any(set(row) != set(FIELDS) or None in row.values() for row in rows):
        raise ValueError("관찰 양식의 열과 행을 확인하세요.")
    totals = {row["역할"]: int(row["배정인원"]) for row in rows}
    stage = int(rows[0]["회차"])
    expected = list(assignments(totals.get("직원", 0), totals.get("운영자", 0), stage))

    def keys(records):
        return sorted(tuple(row[k] for k in FIELDS[:6]) for row in records)

    if keys(rows) != keys(expected):
        raise ValueError("후보, 회차, 배정 인원, 익명 번호, 과업의 누락 또는 중복을 확인하세요.")
    observations = []
    for line, source in enumerate(rows, 2):
        row = {k: v.strip() for k, v in source.items()}
        row["누락"] = check(row, line)
        observations.append(row)
    summary = {"후보SHA256": CANDIDATE, "회차": stage}
    for role, tasks in TASKS.items():
        group = [r for r in observations if r["역할"] == role]
        summary[role] = summarize(group)
        summary[role]["과업별"] = {t: summarize([r for r in group if r["과업"] == t]) for t in tasks}
    summary["관찰"] = observations
    return summary


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    init = commands.add_parser("init", help="익명 CSV 생성. 기존 파일은 보존합니다.")
    init.add_argument("path", type=Path)
    init.add_argument("--staff", type=int, default=3)
    init.add_argument("--operators", type=int, default=3)
    init.add_argument("--round", type=int, default=1)
    commands.add_parser("report", help="한 회차의 역할·과업별 결과 출력").add_argument("path", type=Path)
    args = parser.parse_args()
    try:
        if args.command == "init":
            create(args.path, args.staff, args.operators, args.round)
        else:
            with args.path.open(encoding="utf-8-sig", newline="") as src:
                reader = csv.DictReader(src, strict=True)
                if reader.fieldnames != list(FIELDS):
                    raise ValueError("열 이름과 순서를 생성한 양식과 맞춰 주세요.")
                result = report(list(reader))
            print(json.dumps(result, ensure_ascii=False, indent=2))
    except (ValueError, OSError, csv.Error) as error:
        parser.error(str(error))


if __name__ == "__main__":
    main()
