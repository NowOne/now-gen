"""새 문서의 독립성, 링크, 코드 색인과 사례 매핑을 읽기 전용으로 점검한다."""
import re
from pathlib import Path
from urllib.parse import unquote, urlsplit

import atlas
import business_tasks
import okf
import prove
import req

HERE = Path(__file__).resolve().parent
DOCS = HERE.parent
MANUAL = DOCS / "manual/now-gen.html"


def check():
    pages = [p for p in DOCS.rglob("*.md") if okf.visible(p, DOCS) and p.resolve().is_relative_to(DOCS)]
    docs = {p: okf.body(atlas.read(p)) for p in [*pages, MANUAL.with_name("prd.html"), MANUAL]}
    business_tasks.Catalog(atlas.MODULES).check()
    index, summary = atlas.generate()
    actual = {p.name: body for p, body in docs.items() if p.parent == atlas.OUT}
    if actual != index:
        changed = [k for k in index.keys() | actual.keys() if actual.get(k) != index.get(k)]
        raise ValueError(f"색인 갱신 필요 {sorted(changed)}")
    seen = set()
    pending = [DOCS / "index.md"]
    links = 0
    while pending:
        p = pending.pop()
        if p in seen:
            continue
        seen.add(p)
        text = docs[p]
        if text.count("```") % 2 or re.search(r"[ \t]+$", text, re.M):
            raise ValueError(f"서식 {p}")
        for match in re.finditer(r'(?:\[[^\]\n]+\]\(|href=")([^)"]+)', text):
            url = match.group(1)
            parsed = urlsplit(url)
            if parsed.scheme or parsed.netloc:
                continue
            path, anchor = unquote(parsed.path), unquote(parsed.fragment)
            dest = ((DOCS / path.lstrip("/")) if path.startswith("/") else
                    (p.parent / path)).resolve() if path else p
            if dest.is_dir():
                dest = dest / "index.md"
            if dest.is_relative_to(DOCS) and not okf.visible(dest, DOCS):
                continue
            if not dest.is_file():
                raise ValueError(f"링크 대상 누락 {p} → {url}")
            if dest in docs:
                pending.append(dest)
                headings = re.findall(r"^#{1,6} (.+?)\s*#*\s*$", docs[dest], re.M)
                slugs = {re.sub(r"[^\w\- ]", "", h.lower()).replace(" ", "-") for h in headings}
                if anchor and f'id="{anchor}"' not in docs[dest] and anchor not in slugs:
                    raise ValueError(f"링크 제목 누락 {p} → {url}")
            links += 1
    if set(docs) != seen:
        raise ValueError(f"도달 불가 {set(docs) - seen}")
    modules, ids = prove.plan()
    items, conditions, bindings = req.load()
    print(f"requirements={len(items)} conditions={len(conditions)} mapped={len(bindings)}")
    print(summary)
    print(f"documents={len(seen)} links={links} ids={ids} modules_in_baseline={len(modules)}")


if __name__ == "__main__":
    check()
