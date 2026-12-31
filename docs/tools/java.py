"""운영 Java의 메서드 위치·분기·동일 본문을 JDK 구문 트리에서 추출한다."""
import argparse
from collections import Counter, defaultdict
from hashlib import sha256
import json
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

from atlas import DOCS, ROOT, OWNERS, source_files
import okf

TOOL = ROOT / "tools/verification/quality/JavaIndex.java"
REPORT = DOCS / "review/java-modules.md"
CACHE = ROOT / "build/reports/java-index.json"


def inventory():
    modules = set(OWNERS)
    sources = [p for p in source_files() if "/src/main/java/" in p and p.endswith(".java")]
    owners = {p.partition("/src/")[0] for p in sources}
    if not sources or owners - modules:
        raise ValueError(f"운영 소스 누락 또는 미등록 {owners - modules}")
    return modules, sources


def index(sources):
    with TemporaryDirectory() as folder:
        paths = Path(folder) / "files.txt"
        paths.write_text("\n".join(sources), encoding="utf-8")
        output = subprocess.check_output(
            ["java", "-Dstdout.encoding=UTF-8", str(TOOL), str(paths)], cwd=ROOT, encoding="utf-8"
        )
    files = {}
    for line in output.splitlines():
        if line.startswith("\t"):
            _, name, start, end, branches, group = line.split("\t")
            methods.append([name, int(start), int(end), int(branches), int(group)])
        else:
            methods = []
            body = (ROOT / line).read_bytes()
            files[line] = dict(lines=len(body.splitlines()), digest=sha256(body).hexdigest(), methods=methods)
    if sorted(files) != sources:
        raise ValueError("입력과 JDK 분석 파일 불일치")
    CACHE.parent.mkdir(parents=True, exist_ok=True)
    CACHE.write_text(json.dumps(files, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    return files


def report(modules, files):
    grouped = defaultdict(list)
    counts = Counter()
    for path, info in files.items():
        grouped[path.partition("/src/")[0]].append((path, info))
        counts.update(row[-1] for row in info["methods"] if row[-1])
    methods = sum(len(info["methods"]) for info in files.values())
    duplicates = sum(n for n in counts.values() if n > 1)
    rows = [
        "# Java 모듈별 검토 지도", "",
        "[시작](../guide/README.md) · [작업별 구현 위치](../ref/index.md) · [분석 방법](../tools/java.py)", "",
        f"운영 파일 {len(files):,}개 · 메서드와 생성자 {methods:,}개 · 동일 본문 후보 {duplicates:,}개", "",
        "JDK 25로 파싱한 선언 기준이다. 중첩 타입과 인터페이스를 포함하고 Lombok이 생성하는 멤버는 제외한다. "
        "분기는 조건문, 반복, case, catch, 삼항식과 단락 평가 연산자 수다. "
        "동일 본문은 최상위 문장 2개 이상이며 JDK가 출력한 본문 100자 이상이 같은 선언 수다. "
        "같은 본문이라도 트랜잭션과 정책이 다를 수 있다. 수치만으로 통합하지 않는다.", "",
        "`python -B -X utf8 docs/tools/java.py 'AbstractJPAAdapter#editExisting'`으로 현재 소스 경계를 확인한다. "
        "`--source`는 일치 메서드만, `--duplicates`는 동일 본문 위치를 출력한다. "
        "전체 재검사에는 `--check`, 코드 변경 후 표와 로컬 색인 갱신에는 `--write`를 쓴다.", "",
        "| 모듈 | 파일 | 선언 | 동일 본문 | 분기가 가장 많은 선언 |",
        "|---|---:|---:|---:|---|",
    ]
    for module in sorted(modules):
        entries = grouped[module]
        declared = [(row[3], path, row) for path, data in entries for row in data["methods"]]
        candidates = sum(counts[row[-1]] > 1 for _, _, row in declared)
        peak = "—"
        if declared:
            n, path, (name, start, *_) = max(declared)
            if n:
                label = Path(path).stem + "." + name.replace("<init>", "생성자")
                peak = f"[{label}](../../{path}#L{start}) · {n}"
        rows.append(f"| [{OWNERS[module]}](../../{module}/build.gradle) | {len(entries)} | "
                    f"{len(declared)} | {candidates} | {peak} |")
    return "\n".join(rows) + "\n"


def query(files, key, source, duplicates):
    owner, _, method = key.partition("#")
    selected = [p for p in files if owner in (Path(p).stem, p, p.partition("/src/")[0], OWNERS.get(p.partition("/src/")[0]))]
    if not selected:
        raise SystemExit("파일명·모듈명 또는 저장소 상대 경로를 확인하세요. 새 파일은 --write로 반영합니다.")
    groups = defaultdict(list)
    if duplicates:
        for path, info in files.items():
            for name, start, _, _, group in info["methods"]:
                if group:
                    groups[group].append(f"{path}:{start} {name}")
    matches = 0
    for path in selected:
        info = files[path]
        body = (ROOT / path).read_bytes()
        if sha256(body).hexdigest() != info["digest"]:
            raise SystemExit(f"변경된 파일 {path} · --write로 다시 분석하세요.")
        lines = body.decode("utf-8").splitlines()
        if not method and not source and not duplicates:
            print(f"{path} · {info['lines']}행 · 선언 {len(info['methods'])}개")
            matches += 1
            continue
        for name, start, end, branches, group in info["methods"]:
            if method and name != method or duplicates and len(groups[group]) < 2:
                continue
            matches += 1
            print(f"{path}:{start}-{end} {name} · 분기 {branches}")
            if source:
                print("\n".join(lines[start - 1:end]))
            if duplicates:
                print("\n".join(groups[group]))
    if not matches:
        raise SystemExit("해당 선언이 없습니다.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    action = parser.add_mutually_exclusive_group(required=True)
    action.add_argument("--write", action="store_true")
    action.add_argument("--check", action="store_true")
    action.add_argument("key", nargs="?")
    parser.add_argument("--source", action="store_true")
    parser.add_argument("--duplicates", action="store_true")
    args = parser.parse_args()
    if args.key:
        files = json.loads(CACHE.read_text(encoding="utf-8")) if CACHE.exists() else index(inventory()[1])
        query(files, args.key, args.source, args.duplicates)
        return
    modules, sources = inventory()
    text = report(modules, index(sources))
    if args.write:
        REPORT.write_text(okf.preserve(REPORT, text), encoding="utf-8", newline="")
    elif not REPORT.exists() or okf.body(REPORT.read_text(encoding="utf-8")) != text:
        raise SystemExit("모듈 표와 소스 불일치 · --write로 갱신하세요.")
    print(text.splitlines()[4])


if __name__ == "__main__":
    main()
