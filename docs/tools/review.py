"""두 번째 Java 검토에서 특정 파일의 판단과 실행 줄 수를 찾아 현재 소스와 대조한다."""
import argparse
from collections import Counter, defaultdict
from hashlib import sha256
from pathlib import Path

from atlas import DOCS, ROOT, MODULES, OWNERS, source_files


def current_sources():
    """당시 패키지와 파일명이 일치하는 후보를 찾고 동명 엔티티는 모듈까지 구분한다."""
    sources = defaultdict(list)
    for path in source_files():
        if "/src/main/java/" in path and path.endswith(".java"):
            sources[path.partition("/src/")[2]].append(path)
    return sources


def current_path(path, sources):
    module, _, relative = path.partition("/src/")
    candidates = sources[relative]
    if len(candidates) == 1:
        return candidates[0]
    if folder := MODULES.get(Path(module).name):
        match = f"{folder}/src/{relative}"
        if match in candidates:
            return match
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("key", nargs="?", help="클래스명, 모듈명 또는 저장소 상대 경로")
    parser.add_argument("--uncovered", action="store_true", help="실행 가능 줄이 있지만 한 줄도 실행되지 않은 파일")
    args = parser.parse_args()
    totals = Counter()
    seen = set()
    sources = current_sources()
    with (DOCS / "review/review.tsv").open(encoding="utf-8") as rows:
        next(rows)
        for row in rows:
            path, digest, hits, lines, note = row.rstrip("\n").split("\t")
            if path in seen or not note or not 0 <= int(hits) <= int(lines):
                raise ValueError(path)
            seen.add(path)
            original = path
            path = current_path(original, sources)
            module = path.partition("/src/")[0]
            if args.key and args.key not in (original, original.split("/")[1], Path(path).stem,
                                              path, module, OWNERS.get(module)):
                continue
            if args.uncovered and (int(hits) or not int(lines)):
                continue
            source = ROOT / path
            state = "삭제 또는 이동"
            if source.is_file():
                content = source.read_bytes().replace(b"\r\n", b"\n")
                state = "일치" if sha256(content).hexdigest() == digest else "변경됨"
            totals[state] += 1
            if args.key or args.uncovered or state != "일치":
                execution = f"{hits}/{lines}행" if int(lines) else "계측 줄 없음"
                print(f"{path} · {state} · 검토 당시 {execution}\n{note}")
    if not totals:
        raise SystemExit("일치하는 검토 기록 없음")
    if not args.key:
        print(" · ".join(f"{key} {value}" for key, value in totals.items()))


if __name__ == "__main__":
    main()
