"""작업 계획에 대응하는 결과보고서 경로 선택."""
import re


def combined_report(git, base, tree):
    """검증한 트리의 시작 문서에서만 합본 보고 경로를 결정한다."""
    paths = git("diff", "--no-renames", "--diff-filter=A", "--name-only", "-z", base, tree, "--", "aiworks/plans")
    reports = []
    for path in paths.split("\0"):
        match = re.fullmatch(r"aiworks/plans/(\d{4}_\d{2}/task_m\d+_\d+)\.md", path)
        if not match:
            continue
        plan = git("show", f"{tree}:{path}")
        lines = plan.removeprefix("\ufeff").splitlines()
        if not lines or lines[0] != "---" or "---" not in lines[1:]:
            raise ValueError("시작 문서 YAML 경계 확인 필요")
        header = lines[1:lines.index("---", 1)]
        modes = [line for line in header if re.match(r"""^\s*['"]?mode['"]?\s*:""", line)]
        if len(modes) != 1 or not re.fullmatch(
                r"""mode:[ \t]+(['"]?)(?:BATCH|INTERACTIVE)\1[ \t]*(?:#.*)?""", modes[0]):
            raise ValueError("시작 문서 mode 누락·중복·오류")
        reports.append(f"aiworks/report/{match[1]}_report.md")
    if len(reports) > 1:
        raise ValueError("통합 시작 문서가 여러 개입니다")
    return reports[0] if reports else None
