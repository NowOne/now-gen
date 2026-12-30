"""현재 작업 트리에서 구현 후보와 호출 위치만 조회한다. 인덱스 파일을 쓰지 않는다."""

import argparse
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ROOTS = ("platform/", "components/", "adapters/", "ui/", "solutions/", "tools/", "gradle/", "settings.gradle", "build.gradle", "gradle.properties")
SUFFIXES = (
    ".java", ".graphqls", ".js", ".mjs", ".cjs", ".ts", ".tsx", ".expr", ".html", ".css",
    ".sql", ".xml", ".properties", ".json", ".gradle", ".py", ".ps1", ".txt",
)


def fold(value):
    return re.sub(r"[\W_]", "", value.casefold())


def search(query, scope, refs):
    command = (["grep", "--untracked", "-I", "-n", "-o", "-F", "-e", query]
               if refs else ["ls-files", "-co", "--exclude-standard", "--deduplicate"])
    result = subprocess.run(
        ["git", "-c", "core.quotePath=false", *command, "--", *ROOTS],
        cwd=ROOT, stdout=subprocess.PIPE, encoding="utf-8", errors="replace",
    )
    if result.returncode and not (refs and result.returncode == 1):
        raise SystemExit(result.returncode)

    hits = {}
    key = fold(query)
    for row in result.stdout.splitlines():
        path, _, match = row.partition(":")
        if scope not in path.casefold() or not path.lower().endswith(SUFFIXES):
            continue
        if refs:
            hits.setdefault(path, set()).add(int(match.partition(":")[0]))
        elif key in fold(path.rsplit("/", 1)[-1]) and (ROOT / path).is_file():
            hits[path] = set()

    def rank(path):
        name = fold(Path(path).stem)
        preferred = (key, "default" + key + "service", "default" + key + "servicetest",
                     key + "jparepository", key + "queryintegrationtest", key + "a2ui")
        return (preferred.index(name) if name in preferred else len(preferred), len(name), path)

    return sorted(hits.items(), key=lambda pair: rank(pair[0]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("query", help="파일명 일부 또는 정확한 참조 문자열")
    parser.add_argument("--refs", action="store_true", help="본문에서 대소문자를 구분해 줄 번호 조회")
    parser.add_argument("--in", dest="scope", default="", help="경로 일부로 제한 (구분자 /)")
    parser.add_argument("--all", action="store_true", help="파일 수와 줄 번호의 출력 제한 해제")
    args = parser.parse_args()
    if not fold(args.query) or len(args.query.splitlines()) != 1:
        parser.error("글자나 숫자가 포함된 한 줄을 입력하세요.")
    hits = search(args.query, args.scope.casefold(), args.refs)
    print(f"files={len(hits)}" + (" shown=8" if len(hits) > 8 and not args.all else ""))
    for path, lines in hits if args.all else hits[:8]:
        numbers = sorted(lines)
        suffix = ",".join(map(str, numbers if args.all else numbers[:6]))
        if len(numbers) > 6 and not args.all:
            suffix += f" (+{len(numbers) - 6})"
        print(path + (":" + suffix if lines else ""))
    return 0 if hits else 1


if __name__ == "__main__":
    raise SystemExit(main())
