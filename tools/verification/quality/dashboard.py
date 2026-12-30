"""검증 JSON을 외부 리소스 없는 단일 HTML로 묶는다."""

import argparse
import glob
import os
from datetime import datetime
from html import escape
from pathlib import Path
from urllib.parse import quote

import history
import metrics

STYLE = """
*{box-sizing:border-box}body{margin:0;background:#f1f4f6;color:#173143;font:15px/1.6 system-ui,sans-serif}
main{max-width:1160px;margin:auto;padding:4vw}h1{font-size:34px;letter-spacing:-.04em;margin:0}
h2{font-size:20px;margin:0}article{background:white;border:1px solid #cad7db;border-radius:14px;
padding:24px;margin:20px 0;overflow:auto}header{display:flex;align-items:baseline;gap:18px;flex-wrap:wrap}
b{font-size:22px}small,summary{color:#435d6f}summary{cursor:pointer}a{color:#095f83}
table{width:100%;border-collapse:collapse;margin:16px 0;font-variant-numeric:tabular-nums}
td,th{text-align:left;border-bottom:1px solid #d9e3e7;padding:8px;overflow-wrap:anywhere}
th{font-size:13px;background:#f4f7f9}.PASS{color:#00654b}.FAIL{color:#a62924}.HOLD{color:#795307}
code{overflow-wrap:anywhere}details{padding:6px 0}li{overflow-wrap:anywhere}
"""


def link(file, output, label):
    try:
        href = quote(Path(os.path.relpath(file, output.parent)).as_posix(), safe="/.")
    except ValueError:
        # Windows에서 서로 다른 로컬 드라이브 사이에는 상대 경로가 없다.
        local = file.resolve()
        if not local.drive.endswith(":"):
            raise
        href = local.as_uri()
    return f'<a href="{href}">{escape(label)}</a>'


def evidence(base, name, output):
    path = (base / name).resolve()
    if (path.is_relative_to(base.resolve()) and path.suffix.lower() in {".json", ".xml", ".txt"}
            and path.is_file()):
        return link(path, output, name)
    return "원문 미확인 · " + escape(name)


def section(path, run, previous, output):
    summary = metrics.summarize(run)
    status = summary["verdict"]
    counts = summary["counts"]
    checks = {check["id"]: check for check in run["checks"]}
    change = "비교 대상 없음"
    if previous:
        comparison = metrics.compare(previous, run)
        if comparison["comparison"] == "READY":
            change = f'{comparison["pass_rate_delta_pp"]:+.2f}%p'
        else:
            change = "비교 보류 · " + ", ".join(comparison["reasons"])
    rows = []
    for key, module in sorted(run["required"].items(), key=lambda pair: pair[1]):
        check = checks.get(key, {})
        reason = summary["reasons"].get(key, [])
        raw = check.get("evidence", {}).get("path")
        source = evidence(path.parent, raw, output) if raw else "원문 없음"
        data = check.get("counts")
        value = "미확인"
        if data and set(reason) <= {"FAILED", "ERRORS", "SKIPPED", "EXIT_CODE"}:
            value = f'{data["passed"]} / {data["total"] - data["skipped"]}'
        message = ", ".join(reason) or "PASS"
        rows.append(f"<tr><td>{escape(module)}<br><small>{escape(key)}</small></td>"
                    f"<td>{value}</td><td>{escape(message)}</td>"
                    f"<td><details><summary>근거</summary>{source}</details></td></tr>")
    return f"""<article><header><h2 class="{status}">{status} · {escape(run['kind'])}</h2>
<b>{counts['passed']} / {summary['executed']}</b> 통과 / 실행　{change}</header>
<p>실패 {counts['failed']}　오류 {counts['errors']}　건너뜀 {counts['skipped']}　
미확인 {sum(k not in checks or bool(metrics.evidence_issues(run, checks[k])) for k in run['required'])}</p>
<code>{escape(run['commit'])}</code> · {link(path, output, run['run_id'])}
<br><small>{escape(run['started_at'])} → {escape(run['finished_at'])} ·
{escape(' / '.join(run['environment'].values()))}</small>
<table><thead><tr><th>모듈과 검사</th><th>통과 / 실행</th><th>상태</th><th>원문</th></tr></thead>
<tbody>{''.join(rows)}</tbody></table></article>"""


def domain_table(record):
    totals = record.get("totals", {})
    if not totals:
        return ""
    measurements = {key: value for run in record["runs"].values()
                    for key, value in run.get("measurements", {}).items()}
    rows = []
    for domain, counts in totals.items():
        result = measurements.get(domain, {})
        counters = {c["type"]: f"{c['covered']}/{int(c['covered']) + int(c['missed'])}"
                    for c in result.get("coverage", [])}
        mutations = result.get("mutations", [])
        pit = f"{mutations.count('KILLED')}/{len(mutations)}" if mutations else "—"
        cells = [domain, counts["PASS"], counts["FAIL"], counts["SKIP"],
                 counters.get("LINE", "—"), counters.get("BRANCH", "—"), pit]
        rows.append("<tr>" + "".join(f"<td>{escape(str(v))}</td>" for v in cells) + "</tr>")
    round_number = 2 if "full2" in record["runs"] else 1
    return (f"<p>Full {round_number}회차 기준입니다. 공유 사례는 도메인별로 표시하고 전체 실행에서는 한 번만 집계합니다. "
            "행·분기·변이는 도메인마다 대표 클래스 하나를 측정합니다.</p>"
            "<table><thead><tr><th>도메인</th><th>성공</th><th>실패</th><th>생략</th>"
            "<th>실행 행</th><th>실행 분기</th><th>검출 변이</th></tr></thead><tbody>"
            + "".join(rows) + "</tbody></table>")


def render(output, paths, rounds=(), verifications=(), workflow=None):
    if output.suffix.lower() != ".html" or any(output.resolve() == path.resolve() for path in paths):
        raise ValueError("새 HTML 출력 경로 필요")
    if not paths and not (workflow and metrics.read_run(workflow[1]).get("reused_from")):
        raise ValueError("검증 JSON 필요")
    entries = [(path, metrics.read_run(path)) for path in paths]
    for _, data in entries:
        metrics.summarize(data)
    entries.sort(key=lambda pair: datetime.fromisoformat(pair[1]["started_at"]))
    previous = {}
    parts = []
    for path, run in entries:
        key = (run["kind"], tuple(sorted(run["required"].items())))
        parts.append(section(path, run, previous.get(key), output))
        previous[key] = run
    banner = ""
    if workflow:
        title, report = workflow
        table = domain_table(metrics.read_run(report))
        banner = f'<article><h2>{escape(title)}</h2>{link(report, output, "실행 근거")}{table}</article>'
    page = f"""<!doctype html><html lang="ko"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'">
<title>검증 이력 · now-msa</title><style>{STYLE}</style>
<main><small>NOW-MSA　/　QUALITY</small><h1>검증 이력</h1>{banner}
<p>최근 실행부터 표시합니다. 증감은 같은 검사 목록의 직전 실행과 비교한 통과율 차이입니다.</p>
{''.join(reversed(parts))}{history.render(rounds, verifications, output, link)}</main></html>"""
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(page, encoding="utf-8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("files", nargs="+")
    parser.add_argument("--round", type=Path, action="append", default=[])
    parser.add_argument("--verify", type=Path, action="append", default=[])
    args = parser.parse_args()
    files = []
    for pattern in args.files:
        found = glob.glob(pattern)
        if not found:
            parser.error("입력 없음 " + pattern)
        files.extend(Path(item) for item in sorted(found))
    render(args.output, files, args.round, args.verify)
