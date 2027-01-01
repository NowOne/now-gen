"""요구 원문과 수락 판정으로 오프라인 개발자 매뉴얼과 요구 색인을 만든다."""
from collections import Counter, defaultdict
from html import escape
from hashlib import sha256
import json
from pathlib import Path
import re
import okf

HERE = Path(__file__).resolve().parent
DOCS = HERE.parents[1] / "docs"
SOURCE = DOCS / "requirements"
MANUAL = DOCS / "manual"
BASE = "../requirements/"
LABELS = {"충족": "완료", "부분": "부분 구현", "미구현": "미구현", "미검증": "미검증", "해당 없음": "해당 없음"}


def inline(text):
    return re.sub(r"`([^`]+)`", r"<code>\1</code>", escape(text.replace("**", "")))


def percent(done, size):
    return f"{100 * done / size:.1f}%" if size else "—"


def marked(path, fragment):
    before, start, rest = okf.read(path).partition("<!-- PRD:BEGIN -->")
    _, end, after = rest.partition("<!-- PRD:END -->")
    if not start or not end or start in rest or end in after:
        raise ValueError(f"{path} PRD 시작·종료 표시 확인")
    return f"{before}{start}\n{fragment}\n{end}{after}"


def index(items, conditions, chapters):
    by_file = defaultdict(list)
    for key in items:
        by_file[chapters[key]].append(key[4:])
    counts = Counter(chapters[k.partition(".")[0]] for k in conditions)
    rows = [f"제품 요구 {len(items)}개 · 수락 조건 {len(conditions)}개. 개별 조건이 없으면 본문과 출시 기준으로 기대 결과를 정한다.",
            "", "## 제품 요구", "", "| 번호 | 주제 | 요구 | 수락 조건 |", "|---|---|---:|---:|"]
    for name, numbers in by_file.items():
        title = okf.body(okf.read(SOURCE / name)).lstrip().splitlines()[0].removeprefix("# ")
        rows.append(f"| {numbers[0]}~{numbers[-1]} | [{title}]({name}) | {len(numbers)} | {counts[name]} |")
    return marked(SOURCE / "README.md", "\n".join(rows))


def requirement(key, source, checks, scope, state, notes):
    title, _, body = source.partition("\n")
    heading = escape(title.partition(" · ")[2] or key)
    parts = re.split(r"\n\s*\n", body.strip())
    phase = ""
    if re.fullmatch(r"[^\n]+ · [상중하—]", parts[0]):
        phase = escape(parts.pop(0))
    text = []
    for part in parts:
        if part.startswith(("연결 기준 · ", "- **REQ-", "이관 당시 · ", "이관 시점 · ")):
            break
        text.append(f"<p>{inline(part)}</p>")
    links = " ".join(f'<a href="#{cid}">{cid}</a>' for cid in dict.fromkeys(re.findall(r"연결 기준 · (AC-\d+)", source)))
    gaps = "".join(f"<li>{inline(n)}</li>" for n in notes)
    criteria = "".join(f'<li id="{cid}"><b>{cid}</b> {inline(value)}</li>' for cid, value in checks)
    lines = [f'<article id="{key}" data-scope="{scope}" data-state="{state}">',
             f'<div class="bar"><h4><a href="#{key}">{key}</a> {heading}</h4>'
             f'<span class="{scope}">{scope}</span> <a href="{BASE}coverage.md#{key.lower()}"><span class="{state}">{state}</span></a> {phase} {links}</div>',
             *text]
    if gaps:
        lines.append(f'<div class="gap"><b>남은 검증과 근거</b><ul>{gaps}</ul></div>')
    if criteria:
        lines.append(f'<details><summary>수락 조건 {len(checks)}건</summary><ul>{criteria}</ul></details>')
    lines.append("</article>")
    return "\n".join(lines)


def workflows(items, chapters, statuses, flows, articles):
    rows, sections = [], []
    # 기존 흐름의 시작 번호를 경계로 쓰고 새 장은 자체 흐름으로 구분한다.
    grouped = defaultdict(list)
    anchors = sorted(flows)
    for key in sorted(items):
        number = key[4:7]
        start = next((n for n in reversed(anchors) if n <= number), None)
        if not start or chapters.get("REQ-" + start) != chapters[key] or (
                start == anchors[-1] and number > flows[start]["end"]):
            start = "new-" + key[4:]
        grouped[start].append(key)
    for start, keys in grouped.items():
        flow = flows.get(start)
        if not flow:
            flow = dict(title=items[keys[0]].splitlines()[0].partition(" · ")[2],
                        question="새 요구의 처리 결과와 검증 범위는 무엇인가?",
                        steps=["요구 확인", "조건 검토", "구현 및 시험", "근거와 판정 확인"],
                        example="개별 요구와 검증표에서 수락 조건과 현재 판정을 대조한다.")
        title, question = escape(flow["title"]), escape(flow["question"])
        counts = Counter(statuses[k] for k in keys)
        badges = " ".join(f'<span class="{s}">{s} {counts[s]}</span>' for s in LABELS if counts[s])
        ids = keys[0][4:] if len(keys) == 1 else f"{keys[0][4:]}–{keys[-1][4:]}"
        extra = [k[4:] for k in keys if "-" in k[4:] and k not in (keys[0], keys[-1])]
        if extra:
            ids += " (" + ", ".join(extra) + " 포함)"
        rows.append(f'<tr><td><a href="#flow-{start}">{title}</a></td><td>{question}</td><td>{ids}</td><td>{badges}</td></tr>')
        steps = "".join(f"<li>{escape(step)}</li>" for step in flow["steps"])
        sections.extend([f'<section id="flow-{start}">',
                         f'<div class="bar"><h3>{title}</h3><a href="#index">요약표 ↑</a></div>',
                         f'<p class="question">{question}</p>',
                         f'<ol class="flow" aria-label="{title} 업무 흐름">{steps}</ol>',
                         f'<p class="example"><b>확인 예시</b> {escape(flow["example"])}</p>'])
        if flow.get("branches"):
            sections.append('<dl class="branches" aria-label="조건별 결과">')
            for cause, effect in flow["branches"]:
                sections.append(f"<div><dt>{escape(cause)}</dt><dd>{escape(effect)}</dd></div>")
            sections.append("</dl>")
        sections.extend(articles[k] for k in keys)
        sections.append(f'<p class="refs"><a href="{BASE}{chapters[keys[0]]}">요구 원문</a> · <a href="#index">요약표 ↑</a></p></section>')
    return "\n".join(rows), "\n".join(sections)


def scenarios(titles, items):
    """현재 문서에 존재하는 요구만 내부 링크로 연결한다."""
    def requirement_link(match):
        number = match[0].zfill(3)
        key = "REQ-" + number
        return f'<a href="#{key}">{number}</a>' if key in items else number

    release = (SOURCE / "release.md").read_text("utf-8")
    cases = re.findall(r"^\| (AC-\d+) \| (.*?) \| (.*?) \|$", release, re.M)
    lines = [f"<h2>출시 수락 시험 {len(cases)}개</h2>"]
    scope = release.split("## 수락 시험", 1)[-1].split("|", 1)[0]
    lines.extend(f"<p>{inline(line[2:])}</p>" for line in scope.splitlines() if line.startswith("- "))
    if not cases or len({case[0] for case in cases}) != len(cases):
        raise ValueError("출시 수락 시험 누락·중복 확인")
    for cid, numbers, goal in cases:
        links = re.sub(r"\d+(?:-\d+)?", requirement_link, escape(numbers))
        title = escape(titles.get(cid, "수락 시험"))
        lines.append(f'<article id="{cid}"><h3>{cid} · {title}</h3><p>{inline(goal)}</p>'
                     f'관련 요구　{links}　<a href="#index">요약표 ↑</a></article>')
    return "\n".join(lines)


def release_scopes(groups, evidence):
    return {key: evidence[ids[0]].get("scope", "출시") for key, ids in groups.items()}


def manuals(items, conditions, chapters, groups, evidence, statuses, mapped):
    specs = json.loads((HERE / "prd-flows.json").read_text("utf-8"))
    scopes = release_scopes(groups, evidence)
    articles = {}
    for key, ids in groups.items():
        checks = [(cid, conditions[cid]) for cid in ids if cid in conditions]
        notes = [evidence[c]["note"] for c in ids if evidence[c]["status"] in ("부분", "미구현", "미검증")]
        articles[key] = requirement(key, items[key], checks, scopes[key], statuses[key], notes)
    rows, sections = workflows(items, chapters, statuses, specs["flows"], articles)
    counts = Counter(statuses[k] for k in items if scopes[k] == "출시")
    total = len(items)
    active = sum(counts.values())
    done = counts["충족"]
    rate = percent(done, active)
    condition_rate = percent(len(mapped), len(conditions)) if conditions else '0%'
    progress = " · ".join(f"{LABELS[label]} {counts[label]}건" for label in LABELS
                          if counts[label] or label in ("부분", "충족"))
    overall_done = sum(state == "충족" for state in statuses.values())
    overall = percent(overall_done, total)
    scoped = f"출시 대상 {active}건 · {progress}"
    with_checks = len({cid.partition(".")[0] for cid in conditions})
    values = dict(rows=rows, sections=sections, cases=scenarios(specs["cases"], items),
                  rate=rate, overall=overall, max=max(1, active), done=done, scope=scoped,
                  ranges=" · ".join(f"{s} {n}건" for s, n in Counter(scopes.values()).items()),
                  total=f"후속·제외 포함 {total}건 중 완료 {overall_done}건",
                  counts=f"제품 요구 {total}건 중 {with_checks}건에 수락 조건 {len(conditions)}개가 있다.")
    template = (HERE / "prd.html.in").read_text("utf-8")
    page = re.sub(r"\{\{(\w+)\}\}", lambda match: str(values[match[1]]), template)
    guide = marked(MANUAL / "now-gen.html", f"""<h3><a href="prd.html#dashboard">출시 범위 완료율 {rate}</a></h3>
<p>{scoped} · 전체 {total}건 대비 완료율 {overall}</p>
<div class="chart">
<span>요구 {total}개</span><div class="track"><div class="bar" style="width:{percent(with_checks, total)}">{with_checks}</div><div class="bar blue" style="flex:1">{total-with_checks}</div></div>
<span>조건 {len(conditions)}개</span><div class="track"><div class="bar" style="width:{condition_rate}">{len(mapped)}</div><div class="bar blue" style="flex:1">{len(conditions)-len(mapped)}</div></div>
</div>
<p class="note">첫 행은 개별 수락 조건 유무, 둘째 행은 자동 시험 연결 여부로 구분합니다. 완료율은 제품 요구별 검증 판정으로 계산합니다.</p>""")
    return page, guide

def live_pages(page, guide):
    """두 문서와 변경 신호에 같은 내용 식별자를 붙인다. 로컬 파일에서도 읽을 수 있게 한다."""
    body = page.split("<main>", 1)[1].split("</main>", 1)[0]
    panel = guide.split("<!-- PRD:BEGIN -->", 1)[1].split("<!-- PRD:END -->", 1)[0]
    snapshot = {"prd": body, "guide": panel}
    version = sha256(json.dumps(snapshot, ensure_ascii=False).encode("utf-8")).hexdigest()
    snapshot["version"] = version
    data = json.dumps(snapshot, ensure_ascii=False).replace("<", r"\u003c")
    tag = f'<script src="prd-live.js" data-version="{version}"></script>'

    def attach(text):
        # 이전 출력에서 읽은 가이드의 태그를 한 번만 교체한다.
        text = re.sub(r'<script src="prd-live\.js" data-version="[a-f0-9]+"></script>(?:\r?\n)?', '', text)
        return text.replace("</body>", tag + "\n</body>")

    return {
        MANUAL / "prd.html": attach(page),
        MANUAL / "now-gen.html": attach(guide),
        MANUAL / "prd-data.js": f'window.nowPrdUpdate = {data};\n',
        MANUAL / "prd-version.js": f'document.currentScript.dataset.revision = "{version}";\n',
    }
