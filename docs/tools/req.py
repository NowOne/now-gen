"""요구와 수락 조건을 한 번에 확인하고 테스트 실행기와 대조한다."""
import argparse
import json
from pathlib import Path
import re

HERE = Path(__file__).resolve().parent
DOCS = HERE.parent
DOC = DOCS / "requirements"
TEST = DOCS.parent / "tools/verification/test"


def read_products():
    chapters = {}
    items = {}
    conditions = {}
    for path in sorted(DOC.glob("product-*.md")):
        for part in path.read_text("utf-8").split("\n## ")[1:]:
            title, _, body = part.strip().partition("\n")
            key = title.partition(" · ")[0]
            if key in items or not re.fullmatch(r"REQ-\d{3}(?:-\d+)?", key) or not body.strip():
                raise ValueError(f"{path.name} 요구 번호·본문 확인 {key}")
            chapters[key] = path.name
            items[key] = part.strip()
            for cid, text in re.findall(r"^- \*\*(REQ-[\d.-]+)\*\* (.+)$", body, re.M):
                if cid in conditions or cid.partition(".")[0] != key or not text.strip():
                    raise ValueError(f"{key} 조건 번호·본문 확인 {cid}")
                conditions[cid] = text
    if not items:
        raise ValueError("제품 요구 원문 없음")
    return items, conditions, chapters


def load():
    items, conditions, _ = read_products()
    expected = json.loads((TEST / "conditions.json").read_text("utf-8"))
    links = json.loads((TEST / "requirements.json").read_text("utf-8"))
    if sorted(conditions) != sorted(expected) or not links.keys() <= conditions.keys():
        raise ValueError(f"조건 불일치 {sorted(conditions.keys() ^ set(expected))} / 연결 오류 {sorted(links.keys() - conditions.keys())}")
    cases = re.findall(r"^\| (AC-\d+) \|", (DOC / "release.md").read_text("utf-8"), re.M)
    if not cases or len(cases) != len(set(cases)):
        raise ValueError("출시 시나리오 누락·중복 확인")
    return items, conditions, links


def describe(query, items, conditions, links, evidence):
    if query in conditions:
        print(query, conditions[query])
        keys = [query]
    elif query in items:
        print(items[query])
        keys = [cid for cid in conditions if cid.startswith(query + ".")]
        if not keys:
            keys = [query]
    else:
        matches = [text.splitlines()[0] for text in items.values() if query and query in text.upper()]
        if not matches:
            raise SystemExit("일치하는 요구 없음")
        print("\n".join(matches))
        return
    for cid in keys:
        if cid in conditions:
            print(cid, "·", ", ".join(links.get(cid, [])) or "테스트 미연결")
        if cid in evidence:
            row = evidence[cid]
            print(cid, row.get("scope", "출시"), row["status"], row["note"])
            print("검토 근거", ", ".join(row["source"]) or "—")
            print("검사", ", ".join(row["tests"]) or "—")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("key", nargs="+", help="REQ-037, REQ-094.2 또는 검색어")
    queries = parser.parse_args().key
    data = load()
    evidence = {}
    for path in sorted((TEST.parent / "contracts").glob("coverage-*.jsonl")):
        for line in path.read_text(encoding="utf-8").splitlines():
            row = json.loads(line)
            evidence[row["id"]] = row
    for query in queries:
        describe(query.strip().upper(), *data, evidence)


if __name__ == "__main__":
    main()
