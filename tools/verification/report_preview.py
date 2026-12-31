"""합본 보고서의 검사 요약을 미리 보고 선택해서 적용한다."""
import argparse
import re
import subprocess
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import report_update
import report_ui

sys.path.insert(0, str(Path(__file__).resolve().parent / "quality"))
import regression


def require(condition):
    if not condition:
        raise ValueError("입력 대조 실패")


def candidate(base, blob, final=None):
    # 이번 요청에서만 한 번 읽고, 적용 요청이 들어오면 다시 대조한다.
    commit, tree = regression.git("rev-parse", "HEAD", "HEAD^{tree}").splitlines()
    if final is not None:
        require((final["base"], final["commit"], final["tree"]) == (base, commit, tree))
    require(regression.git("merge-base", base, commit) == base)
    path = regression.combined_report(regression.git, base, tree)
    require(path and regression.changes(tree) <= {path})
    plan = path.replace("/report/", "/plans/").removesuffix("_report.md") + ".md"
    require(regression.git("rev-parse", f"{tree}:{plan}") == blob)
    return path, commit, tree


def validate(root, base, first, stage, final):
    baseline_key, initial = first
    stage_key, step = stage
    require(final["baseline"] == baseline_key and final["stage"] == stage_key)
    require(re.fullmatch("[0-9a-f]{40}", step["tree"]))
    require(regression.check_stage(root, base, baseline_key, final["tree"]) == stage_key)
    require(regression.domains.parse(",".join(final["domains"])) == final["domains"])
    require(final["risk"] in ("MEDIUM", "HIGH", "CRITICAL"))
    require(initial["risk"] == step["risk"] == final["risk"])
    require(all(r["before"] == r["after"] for r in (initial, step, final)))
    baseline = regression.checked_baseline(initial, final)
    require(regression.assess(final, baseline, step) == final["status"] in ("PASS", "KNOWN"))
    for record in (initial, step, final):
        if "reused_from" in record:
            require(isinstance(record["reused_from"], str) and record["reused_from"].strip())
    if "reused_from" in final or "retry_final" in step or "reused_from" in step:
        origin = step["retry_final"]
        require(re.fullmatch(r"[0-9a-f]{32}|\d{4}-\d\d-\d\d_\d\d-\d\d-\d\d_final(?:_\d+)?", origin))
        require(origin == final["reused_from"] and "reused_from" in step)
        require(regression.file_digest(root / origin / "evidence.json") == step["retry_digest"])
        old = regression.metrics.read_run(root / origin / "evidence.json")
        require(old["phase"] == "final" and old["runs"] == final["runs"])


def render(path, records):
    final = records[-1][1]
    env = final["environment"]
    versions = [env[k] for k in ("os", "jdk", "gradle")]
    require(all(re.fullmatch(r"[\w.-]{1,128}", v) for v in versions))
    lines = ["## 검사 요약", "", f"자체 검사 **{final['status']}** · {final['risk']}", "",
             "| 단계 | 검사 | 출처 | 종료 | 통과 | 실패 | 건너뜀 |",
             "|---|---|---|---:|---:|---:|---:|"]
    refs = ["<details>", "<summary>실행 환경과 원본</summary>", "",
            "- 대상 " + path, "- 도메인 " + ", ".join(final["domains"]),
            "- {} · JDK {} · Gradle {}".format(*versions),
            f"- 기준 `{final['base']}`", f"- 후보 `{final['commit']}`", f"- 트리 `{final['tree']}`"]
    for key, record in records:
        phase = record["phase"]
        refs.append(f"- {phase} 원본 `{key}/evidence.json`")
        source = "재사용" if "reused_from" in record else "실행"
        for name, item in sorted(record["runs"].items()):
            values = list(item["cases"].values())
            require(values and type(item["exit_code"]) is int)
            counts = [values.count(state) for state in ("PASS", "FAIL", "SKIP")]
            lines.append(f"| {phase} | {name} | {source} | {item['exit_code']} | "
                         f"{counts[0]} | {counts[1]} | {counts[2]} |")
    return "\n".join(lines + ["", *refs, "", "</details>"])


def checked_summary(root, revision, blob):
    require(re.fullmatch(r"[0-9a-f]{7,40}|HEAD", revision) and re.fullmatch("[0-9a-f]{40}", blob))
    base = regression.git("rev-parse", "--verify", revision + "^{commit}")
    records = [regression.latest(root, phase) for phase in ("baseline", "stage", "final")]
    first, stage, (_, final) = records
    path, commit, tree = candidate(base, blob, final)
    validate(root, base, first, stage, final)
    output = render(path, records)
    for key, record in records:
        require((root / (record["phase"] + ".txt")).read_text(encoding="ascii") == key)
    return path, output, commit, tree


def preview(root, revision, blob):
    return checked_summary(root, revision, blob)[1]


def with_ui(args):
    if args.session:
        path, summary, commit, tree = checked_summary(args.session, args.base, args.plan_blob)
    else:
        require(re.fullmatch(r"[0-9a-f]{7,40}", args.base))
        base = regression.git("rev-parse", "--verify", args.base + "^{commit}")
        path, commit, tree = candidate(base, args.plan_blob)
        changes = regression.changes(base)
        require(not regression.domains.affected(changes) and any(p.startswith("ui/") for p in changes))
        require(all(p.startswith(("ui/", "aiworks/", "docs/")) for p in changes))
        summary = f"## 검사 요약\n\nUI 외부 검사만 수집했다.\n\n후보 `{commit}` · 트리 `{tree}`"
    task = path.split("/")[-1].removesuffix("_report.md")
    folder = args.ui or regression.ROOT / "aiworks/.scratch" / task / "external"
    if args.ui or folder.exists() or not args.session or args.require_ui:
        summary += "\n\n" + report_ui.collect(regression, folder, commit, tree, args.require_ui)
    return path, summary


def update(args):
    path, summary = with_ui(args)
    change = report_update.prepare(regression.ROOT, path, summary)
    if change is None:
        require(args.apply is None)
        return summary + "\n\n미리보기 전용 — 기존 보고서의 표식 위치와 수동 편집을 확인하세요."
    if change.before:
        block = report_update.generated_block(change.before.decode("utf-8"))
        if block and "## UI 검사" in block[3]:
            previous = set(re.findall(r"(?m)^- (\w+) `\d+-\w+/run.json`", block[3]))
            require(previous <= set(re.findall(r"(?m)^- (\w+) `\d+-\w+/run.json`", summary)))
    if args.apply is not None:
        change.apply(args.apply)
        return "검사 요약 적용 완료 · " + path
    if not change.diff:
        return summary + "\n\n변경 없음"
    return f"대상 {path}\n\n" + change.diff + "\n\n적용하려면 같은 명령에 추가하세요.\n--apply " + change.token


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("--session", type=Path, help="baseline.txt·stage.txt·final.txt가 있는 폴더")
    parser.add_argument("--base", required=True, help="분기 기준 커밋")
    parser.add_argument("--plan-blob", required=True, help="승인 범위와 대조해 고정한 계획 Git blob 전체 ID")
    parser.add_argument("--apply", metavar="TOKEN", help="미리보기에서 확인한 변경만 적용")
    parser.add_argument("--ui", type=Path, help="외부 UI 검사 실행 폴더")
    parser.add_argument("--require-ui", action="append", default=[], help="필수 UI 검사 종류, 여러 번 지정 가능")
    args = parser.parse_args()
    try:
        output = update(args)
    except (ValueError, OSError, KeyError, TypeError, AttributeError, IndexError, subprocess.CalledProcessError):
        print("미확인 — 세션·UI 원본·후보·계획과 보고서 변경을 확인한 뒤 다시 미리 보세요.", file=sys.stderr)
        return 2
    print(output)
    return 0


if __name__ == "__main__":
    sys.exit(main())
