"""고정 표본의 문서량을 측정한다. 소요 시간과 전사 횟수는 실측값만 사용한다."""
import argparse
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
# 이전 저장소의 이력 대신 계획서와 결과보고서 6쌍이 함께 보존된 최초 커밋을 고정한다.
REVISION = "1a8de9a605a2149c5340936d417eaac9d95c6c6d"
SAMPLES = ("m4_262", "m4_263", "m5_276", "m5_277", "m6_354", "m6_357")


def measure(plan, report, *, elapsed=None, wait=None, editing=None, copies=None):
    """시작부터 승인 요청까지 초 단위 경과·외부 대기·직접 편집과 수동 전사 횟수."""
    hashes = re.findall(r"\b(?:[a-fA-F0-9]{40}|[a-fA-F0-9]{64})\b", plan + "\n" + report)
    counts = (len("".join(plan.split())), len("".join(report.split())), len(hashes) - len(set(hashes)))
    values = elapsed, wait, editing, copies
    if all(v is None for v in values):
        return counts
    if any(type(v) is not int or v < 0 for v in values) or wait + editing > elapsed:
        raise ValueError("측정값은 음이 아닌 정수이며 대기와 편집의 합은 전체 시간 이하여야 합니다")
    return counts + (elapsed - wait, editing, copies)


def original(folder, key, suffix=""):
    path = f"aiworks/{folder}/2026_12/task_{key}{suffix}.md"
    return subprocess.check_output(["git", "show", f"{REVISION}:{path}"], cwd=ROOT).decode("utf-8-sig")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--observation", type=Path, help="신규 비교 건의 측정값 JSON")
    args = parser.parse_args()
    print("sample,plan_chars,report_chars,repeated_hashes,active_s,editing_s,copies")
    if args.observation:
        data = json.loads(args.observation.read_text(encoding="utf-8-sig"))
        plan, report = (Path(data[k]).read_text(encoding="utf-8-sig") for k in ("plan", "report"))
        values = {k: data[k] for k in ("elapsed", "wait", "editing", "copies")}
        if None in values.values():
            parser.error("실측값 누락")
        print("observed", *measure(plan, report, **values), sep=",")
    else:
        for key in SAMPLES:
            counts = measure(original("plans", key), original("report", key, "_report"))
            print(key, *counts, "NA", "NA", "NA", sep=",")


if __name__ == "__main__":
    main()
