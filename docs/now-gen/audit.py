"""새 문서의 독립성, 링크, 코드 색인과 사례 매핑을 읽기 전용으로 점검한다."""
import re
from pathlib import Path

import atlas
import prove
import req

HERE = Path(__file__).resolve().parent
DOCS = HERE.parent
MANUAL = DOCS / "manual/now-gen.html"


def check():
    docs = {p: atlas.read(p) for p in [*HERE.rglob("*.md"), MANUAL.with_name("prd.html"), MANUAL]}
    index, summary = atlas.generate()
    actual = {p.name: body for p, body in docs.items() if p.parent == atlas.OUT}
    if actual != index:
        changed = [k for k in index.keys() | actual.keys() if actual.get(k) != index.get(k)]
        raise ValueError(f"색인 갱신 필요 {sorted(changed)}")
    seen = set()
    pending = [HERE / "README.md"]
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
            path, _, anchor = url.partition("#")
            dest = (p.parent / path).resolve() if path else p
            if dest.is_relative_to(DOCS) and dest not in docs and not (
                (dest.parent == HERE and dest.suffix == ".py") or dest in (HERE / "example/demo.dbml", HERE / "review.tsv")
            ):
                raise ValueError(f"이전 문서 의존 {p} → {url}")
            if not dest.is_file():
                raise ValueError(f"링크 대상 누락 {p} → {url}")
            if dest in docs:
                pending.append(dest)
                if anchor and f'id="{anchor}"' not in docs[dest] and f"## {anchor}\n" not in docs[dest]:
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
