"""첫 부모 이력에 추가된 이슈 보고서를 조회한다. 승인이나 측정을 기록하지 않는다."""
import argparse
import re
import subprocess
from statistics import median

from report_baseline import measure
from quality.verification_report import final_attempt, latest_final, verification_sections
from report_update import generated_block


REPORT = re.compile(r"aiworks/report/(\d{4}_\d{2})/task_(m\d+)_([1-9]\d*)_report\.md")


def git(*args):
    return subprocess.check_output(["git", *args], encoding="utf-8").strip()


def reports(base):
    start = git("rev-parse", "--verify", "--end-of-options", base + "^{commit}")
    tip = git("rev-parse", "HEAD")
    if start not in git("rev-list", "--first-parent", tip).splitlines():
        raise ValueError("현재 브랜치의 첫 부모 이력에 있는 기준 커밋을 선택하세요")
    log = git("log", "--first-parent", "--diff-merges=first-parent", "--no-renames", "--diff-filter=A",
              "--format=@%H %ct %P", "--name-only", f"{start}..{tip}", "--", "aiworks/report")
    for line in log.splitlines():
        if line.startswith("@"):
            commit, timestamp, *parents = line[1:].split()
            continue
        match = REPORT.fullmatch(line)
        if not match:
            continue
        month, milestone, number = match.groups()
        if milestone == "m0" and len(number) == 12:
            continue  # 내부 작업 시각
        plan = f"aiworks/plans/{month}/task_{milestone}_{number}.md"
        yield f"{milestone}/#{number}", commit, int(timestamp), parents, line, plan


def chars(commit, path, plan):
    raw = git("show", f"{commit}:{path}")
    source = git("show", f"{commit}:{plan}") if git("ls-tree", "--name-only", commit, "--", plan) else ""
    block = generated_block(raw)
    text = raw[:block.start()] + raw[block.end():] if block else raw
    pc, rc, _ = measure(source, text)
    if "quality:checks" in raw and not block:
        rc = None
    return raw, pc or None, rc or None


def candidate_time(raw, report, path):
    if not report:
        return None
    try:
        _, head, tree = latest_final(raw)
        timestamp, actual = git("show", "-s", "--format=%ct %T", head).split()
        git("merge-base", "--is-ancestor", head, report)
        if actual == tree and git("diff", "--name-only", head, report) == path:
            return int(timestamp)
    except (ValueError, subprocess.CalledProcessError):
        return None


def verification(raw, report, path):
    """보고서의 마지막 회차만 판정한다. 이전 실패와 보류는 따로 센다."""
    sections = verification_sections(raw)
    outcomes = [re.findall(r"(?m)^- 판정 (\S+)\s*$", section) for section in sections]
    if not sections or any(v not in (["PASS"], ["FAIL"], ["BLOCKED"]) for v in outcomes):
        return "NA", None, None, None
    failures, blocked = outcomes.count(["FAIL"]), outcomes.count(["BLOCKED"])
    if final_attempt(sections[-1]) is None:
        return "NA", failures, blocked, None
    result = outcomes[-1][0]
    if result != "PASS":
        return result, failures, blocked, None
    stamp = candidate_time(raw, report, path)
    return "PASS" if stamp is not None else "NA", failures, blocked, stamp


def display(value, unit=""):
    return "NA" if value is None or value < 0 else f"{value:g}{unit}"


def summary(base):
    lines, checks, merges = [], [], []
    for issue, commit, timestamp, parents, path, plan in reports(base):
        raw, pc, rc = chars(commit, path, plan)
        report = commit if len(parents) == 1 else None
        report_time = timestamp
        merge_s = None
        if len(parents) == 2 and not git("diff", "--name-only", parents[1], commit, "--", path, plan):
            # 두 번째 부모가 보고서 추가 커밋일 때만 보고→통합 구간을 구할 수 있다.
            additions = git("diff-tree", "--no-commit-id", "--diff-filter=A", "--name-only", "-r",
                            parents[1], "--", path)
            if additions == path:
                report = parents[1]
                report_time = int(git("show", "-s", "--format=%ct", report))
                merge_s = timestamp - report_time
        verdict, failed, blocked, verified_at = verification(raw, report, path)
        review_s = report_time - verified_at if verified_at is not None else None
        if review_s is not None and review_s >= 0:
            checks.append(review_s)
        if merge_s is not None and merge_s >= 0:
            merges.append(merge_s)
        lines.append(f"{issue} {commit[:9]} · 계획 {display(pc, '자')} · 보고서 {display(rc, '자')}"
                     f" · 검증→보고 {display(review_s, '초')} · 보고→통합 {display(merge_s, '초')}"
                     f" · FINAL {verdict} · 실패 {display(failed)} · 보류 {display(blocked)}")
    title = f"보고서 {len(lines)}건 · Git 커밋 간 경과 시간 · 전체 개발시간과 승인 여부는 별도 확인"
    for label, values in (("검증→보고", checks), ("보고→통합", merges)):
        title += f"\n{label} 중앙값 {display(median(values) if values else None, '초')} ({len(values)}건)"
    return "\n".join([title, *lines])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", required=True)
    print(summary(parser.parse_args().base))
