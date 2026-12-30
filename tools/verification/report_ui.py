"""외부 검사 실행기가 남긴 최신 UI 원본만 읽는다. 검사 명령은 실행하지 않는다."""
import re


def require(condition):
    if not condition:
        raise ValueError("외부 검사 원본 불일치")


def read_run(wf, path, kind, commit, tree):
    require(path.resolve() == path and path.is_file())
    row = wf.metrics.read_run(path)
    require(row["kind"] == kind and row["commit"] == commit and row["tree"] == tree)
    require(row["status"] == "PASS" and type(row["count"]) is int and row["count"] > 0)
    require(type(row["elapsed_ms"]) is int and row["elapsed_ms"] >= 0)
    for key in ("commit", "tree", "kind", "command", "environment", "inputs", "cwd"):
        require(row[key] == row["identity"][key])
    return row


def verify_ui(wf, folder, kind, commit, tree):
    path = wf.checks.latest(folder, kind)
    if path is None:
        return None
    require(re.fullmatch(r"[0-9]+-" + kind, path.parent.name))
    row = read_run(wf, path, kind, commit, tree)
    source = "실행"
    if "origin" in row:
        # verify()는 최신 직접 실행만 허용하므로 재사용은 바로 앞 원본을 별도로 대조한다.
        require(kind == "vitest" and row["elapsed_ms"] == 0 and row["inputs"])
        runs = sorted(folder.glob("*-vitest"))
        require(len(runs) >= 2 and runs[-1] == path.parent)
        prior = runs[-2] / "run.json"
        require(str(prior) == row["origin"] and re.fullmatch(r"[0-9]+-vitest", prior.parent.name))
        original = read_run(wf, prior, kind, commit, tree)
        require("origin" not in original and original["identity"] == row["identity"])
        require(original["count"] == row["count"] and original["exit_code"] == 0)
        log = prior.with_suffix(".log")
        require(log.resolve() == log and original["sha256"] == wf.checks.digest(log))
        require(wf.checks.validate(kind, log.read_text(encoding="utf8")) == row["count"])
        source = "재사용"
    else:
        log = path.with_suffix(".log")
        require(log.resolve() == log and wf.checks.verify(path, kind, tree) == row)
    return path, source, row


def collect(wf, folder, commit, tree, required):
    folder = folder.resolve(strict=True)
    kinds = ("vitest", *wf.impact.UI_CHECKS)
    require(set(required) <= set(kinds))
    lines = ["## UI 검사", "", "| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |",
             "|---|---|---:|---:|"]
    refs = []
    for kind in kinds:
        result = verify_ui(wf, folder, kind, commit, tree)
        if result is None:
            require(kind not in required)
            continue
        path, source, row = result
        lines.append(f"| {kind} | {source} | {row['count']} | {row['elapsed_ms']} |")
        refs.append(f"- {kind} `{path.parent.name}/run.json`")
    require(refs)
    return "\n".join(lines + ["", "원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.",
                               "", "<details>", "<summary>UI 실행 원본</summary>", "", *refs, "", "</details>"])
