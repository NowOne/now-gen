"""평가 진행, 발견 상태, 독립 판정을 각각 원문 위치에 연결한다."""

import re
from html import escape

SHA = re.compile(r"\b[0-9a-f]{40}\b")
STATES = {"COMPLETED", "PARTIAL", "HOLD", "STALE", "N/A", "PENDING", "IN_PROGRESS"}


def evaluation(folder):
    source = folder / "README.md"
    text = source.read_text(encoding="utf-8")
    findings, reports, stages = {}, [], []
    seen = set()
    reuse = []
    for line_no, line in enumerate(text.splitlines(), 1):
        if re.search(r"F-0[1-7]-\d{3}", line) and ("재사용" in line or "재검증" in line):
            for old in re.findall(r"\]\((\.\./\d{4}-\d{2}-\d{2}/[^)]+\.md)\)", line):
                path = (folder / old).resolve()
                if path.is_relative_to(folder.parent.resolve()) and path.is_file():
                    reuse.append(dict(path=path, text=line, line=line_no))
        if not line.startswith("|"):
            continue
        cells = [cell.strip(" \x60") for cell in line.strip("|").split("|")]
        if len(cells) >= 8 and re.fullmatch(r"F-0[1-7]-\d{3}", cells[0]):
            item = findings.setdefault(cells[0], dict(state=cells[6], locations=[]))
            item["locations"].append((line_no, cells[1], cells[2]))
            if item["state"] != cells[6]:
                item["state"] = "RECHECK"
        elif any(c in STATES for c in cells):
            stages.append((line_no, cells))
        refs = re.findall(r"\]\(([^)]+\.md(?:#[^)]+)?)\)", line)
        for ref in refs + re.findall(r"`([\w./-]+\.md)`", line):
            path = (folder / ref.split("#")[0]).resolve()
            if not path.is_relative_to(folder.resolve()) or not path.is_file():
                continue
            if ref in seen:
                continue
            seen.add(ref)
            report = path.read_text(encoding="utf-8")
            reports.append(dict(reference=ref, path=path, line=line_no,
                                commits=list(dict.fromkeys(SHA.findall(report)))))
    return dict(source=source, round=folder.name, findings=findings, stages=stages,
                reports=reports, reuse=reuse, commits=SHA.findall(text.partition("## 2.")[0]))


def verification(path):
    text = path.read_text(encoding="utf-8")
    results = re.findall(r"(?m)^(?:- 판정 |\*\*FINAL \d+회차 )(PASS|FAIL|BLOCKED|N/A|HOLD|STALE|PARTIAL|생략)(?=\s|\*|$)", text)
    heads = re.findall(r"(?:검증 HEAD .?|→ )([0-9a-f]{40})\b", text)
    return dict(source=path, result=results[-1] if results else "미확인", commits=heads)


def render(rounds, verifications, output, link):
    chunks = []
    for folder in rounds:
        data = evaluation(folder)
        chunks.append("<article><h2>평가 회차 " + link(data["source"], output, data["round"])
                      + "</h2><code>" + escape(", ".join(data["commits"]) or "기준 미확인")
                      + "</code><details><summary>단계 진행</summary><ul>")
        for line, values in data["stages"]:
            chunks.append(f"<li>L{line}　{escape(' · '.join(values))}</li>")
        chunks.append(f'</ul></details><details><summary>발견 {len(data["findings"])}건</summary><ul>')
        for key, item in data["findings"].items():
            places = " / ".join(f"L{n} {module} · {title}" for n, module, title in item["locations"])
            chunks.append(f'<li>{key} <strong>{escape(item["state"])}</strong> {escape(places)}</li>')
        chunks.append("</ul></details><details><summary>프로젝트 보고서와 참조 커밋</summary><ul>")
        for item in data["reports"]:
            label = f'L{item["line"]} {item["reference"]}'
            ref = link(item["path"], output, label)
            fragment = item["reference"].partition("#")[2]
            if re.fullmatch(r"[A-Za-z0-9_-]+", fragment):
                ref = ref.replace('">', '#' + fragment + '">', 1)
            commits = ", ".join(item["commits"]) or "전체 SHA 미확인"
            chunks.append(f"<li>{ref} <code>{commits}</code></li>")
        chunks.append("</ul></details>")
        for item in data["reuse"]:
            old = link(item["path"], output, f'이전 회차 근거 · L{item["line"]}')
            chunks.append(f'<p>{old} {escape(item["text"])}</p>')
        chunks.append("</article>")
    if rounds or verifications:
        chunks.append("<article><h2>독립 검증 이력</h2>")
        if not verifications:
            chunks.append("<p>검증 기록 없음</p>")
        for path in verifications:
            data = verification(path)
            commits = ", ".join(data["commits"]) or "검증 커밋 미확인"
            chunks.append(f'<p>{link(path, output, path.name)} · {data["result"]} <code>{commits}</code></p>')
        chunks.append("</article>")
    return "".join(chunks)
