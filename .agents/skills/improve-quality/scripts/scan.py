"""품질 개선을 위한 소스·테스트 색인. 프로젝트를 빌드하거나 테스트를 실행하지 않는다."""
import argparse
import hashlib
import json
import subprocess
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[4] / "tools/verification"))
from docs_contracts import read_modules

INDEX = Path(__file__).with_name("SourceIndex.java").resolve()
TESTS = {"Test", "TestFactory", "ParameterizedTest", "RepeatedTest", "TestTemplate", "Testable"}


def git(root, *args):
    return subprocess.check_output(["git", *args], cwd=root).decode("utf-8")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def paths(root, selected):
    owners = {path: ":" + name for name, path in read_modules(root).items()}
    registry = json.loads((root / "gradle/quality-domains.json").read_text(encoding="utf-8"))
    roots = {folder + "/": domain for domain in selected for folder in registry[domain]["roots"]}
    files = git(root, "ls-files", "-z", "--cached", "--others", "--exclude-standard", "--", *owners)
    sources, tests, found = [], [], set()
    for name in sorted(set(files.split("\0"))):
        module = name.partition("/src/")[0]
        if module not in owners:
            continue
        domain = next((key for prefix, key in roots.items() if name.startswith(prefix)), None)
        if "/src/test/" in name:
            group = tests
        elif domain and "/src/main/" in name:
            group = sources
        else:
            continue
        path = root / name
        if (any(c in name for c in "\n\r\t") or path.is_symlink() or not path.resolve().is_relative_to(root)):
            raise ValueError(f"경로 확인 필요 {name!r}")
        if path.is_file():
            group.append(name)
            if group is sources:
                found.add(domain)
    missing = set(selected) - found
    if missing:
        raise ValueError("운영 소스가 없는 범위 " + ", ".join(sorted(missing)))
    return sources, tests, owners


def java_index(root, files):
    names = [p for p in files if p.endswith(".java")]
    if not names:
        return {}
    output = subprocess.run(["java", str(INDEX)], cwd=root, encoding="utf-8",
                            input="\n".join(names) + "\n", stdout=subprocess.PIPE, check=True).stdout
    result = {}
    for line in output.splitlines():
        path, package, imports, identifiers, calls, annotations, methods = line.split("\t")
        result[path] = {
            "type": (package + "." if package else "") + Path(path).stem,
            "package": package,
            "imports": set(filter(None, imports.split(","))),
            "names": set(filter(None, identifiers.split(","))),
            "calls": set(filter(None, calls.split(","))),
            "tags": set(filter(None, annotations.split(","))),
            "methods": [x.split(":") for x in methods.split(",") if x],
        }
    if set(result) != set(names):
        raise ValueError("Java 파일 목록과 구문 분석 결과가 다릅니다")
    return result


def test_kind(path, unit):
    if not unit:
        return "resource"
    tags = unit["tags"]
    if path.startswith("tools/ai/") or path.endswith("GenTest.java") or "source-generation" in tags:
        return "generator"
    if tags & {"Disabled", "Ignore"}:
        return "check-disabled"
    return "junit" if tags & TESTS else "check-manually"


def mentions(unit, test):
    fqcn = unit["type"]
    simple = fqcn.rsplit(".", 1)[-1]
    return fqcn in test["names"] or (simple in test["names"] and (
        unit["package"] == test["package"] or fqcn in test["imports"]
        or unit["package"] + ".*" in test["imports"]))


def inventory(root, selected, bindings):
    sources, tests, owners = paths(root, selected)
    inputs = sources + tests
    hashes = {p: digest(root / p) for p in inputs}
    parsed = java_index(root, inputs)
    catalog, candidates = {}, {}
    for path in tests:
        unit = parsed.get(path)
        kind = test_kind(path, unit)
        module = owners[path.partition("/src/")[0]]
        fqcn = unit["type"] if unit else None
        catalog[path] = dict(kind=kind, module=module, test=fqcn, sha256=hashes[path],
                             in_profile=fqcn in bindings.get(module, set()))
        if kind == "junit":
            candidates[path] = unit

    records = {}
    for path in sources:
        row = records[path] = dict(sha256=hashes[path], status="resource")
        if path not in parsed:
            continue
        unit = parsed[path]
        linked = [name for name, test in candidates.items() if mentions(unit, test)]
        calls = set().union(*(candidates[name]["calls"] for name in linked))
        methods = [dict(name=name, line=int(line), decisions=int(branches),
                        call_hint=name in calls if name != "<init>" else None)
                   for name, line, branches in unit["methods"]]
        if not linked:
            status = "no-reference" if methods else "contract-review"
        elif not any(catalog[t]["in_profile"] for t in linked):
            status = "outside-profile"
        else:
            status = "profile-reference"
        row.update(status=status, type=unit["type"], tests=linked, methods=methods)
    # 서비스 등을 거친 간접 검증을 찾을 실마리다. 참조만으로 검증 상태를 승격하지 않는다.
    for path, row in records.items():
        if row["status"] not in {"no-reference", "outside-profile", "contract-review"}:
            continue
        row["consumer_tests"] = {
            other: candidate["tests"] for other, candidate in records.items()
            if other != path and candidate.get("tests") and mentions(parsed[path], parsed[other])
        }
    if paths(root, selected) != (sources, tests, owners) or any(digest(root / p) != hashes[p] for p in inputs):
        raise ValueError("분석 도중 입력 변경. 다시 실행하세요")
    return dict(version=1, domains=selected, commit=git(root, "rev-parse", "HEAD").strip(),
                sources=records, tests=catalog, counts=dict(Counter(r["status"] for r in records.values())),
                test_counts=dict(Counter(t["kind"] for t in catalog.values())))


def compare(before, after):
    if before["domains"] != after["domains"] or before["version"] != after["version"]:
        raise ValueError("같은 도메인과 버전의 이전 결과가 필요합니다")
    diff = {}
    for key in ("sources", "tests"):
        old, new = before[key], after[key]
        diff[key] = dict(added=sorted(new.keys() - old.keys()), removed=sorted(old.keys() - new.keys()),
                         changed=sorted(p for p in old.keys() & new.keys() if old[p]["sha256"] != new[p]["sha256"]))
    diff["status_changes"] = {p: [before["sources"][p]["status"], row["status"]]
                              for p, row in after["sources"].items()
                              if p in before["sources"] and row["status"] != before["sources"][p]["status"]}
    return diff


def review(data):
    yield "# 전체 소스 검토 목록"
    yield ""
    yield "대상 " + ", ".join(data["domains"]) + " · HEAD " + data["commit"]
    yield "참조와 호출명은 구문 단서다. 실제 실행, 단언, 분기 커버리지는 별도로 확인한다."
    yield ""
    labels = {"no-reference": "직접 테스트 참조 미발견", "outside-profile": "선택 표본 밖에서만 참조",
              "profile-reference": "선택 표본에서 참조", "contract-review": "계약·타입 검토", "resource": "기타 파일 검토"}
    for status, label in labels.items():
        rows = [(p, r) for p, r in data["sources"].items() if r["status"] == status]
        if not rows:
            continue
        yield f"## {label} ({len(rows)})"
        yield ""
        for path, row in rows:
            methods = sorted((m for m in row.get("methods", []) if not m["call_hint"]),
                             key=lambda m: (-m["decisions"], m["line"]))
            hints = ", ".join(f"{'생성자' if m['name'] == '<init>' else m['name']} L{m['line']}" for m in methods[:3])
            if len(methods) > 3:
                hints += f" 외 {len(methods) - 3}개"
            yield f"- [ ] `{path}`" + (" — " + hints if hints else "")
            for consumer, tests in row.get("consumer_tests", {}).items():
                yield f"  - 간접 검증 후보 `{consumer}` → " + ", ".join(f"`{p}`" for p in tests)
        yield ""


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--domain", required=True, help="now-hr, now-hr,now-login 또는 all")
    parser.add_argument("--before", help="비교할 이전 분석 폴더 경로")
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[4]
    sys.path.insert(0, str(root / "tools/verification/quality"))
    import domains
    import results
    selected = domains.parse(args.domain)
    previous = None
    if args.before:
        source = results.previous_scan(args.before)
        previous = json.loads(source.read_text(encoding="utf-8"))
    data = inventory(root, selected, domains.bindings(selected, "full"))
    if previous is not None:
        data["before"] = source.parent.relative_to(root).as_posix()
        data["diff"] = compare(previous, data)
    folder = results.run_folder("improve-quality", selected)
    (folder / "inventory.json").write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    (folder / "review.md").write_text("\n".join(review(data)), encoding="utf-8")
    print(folder.relative_to(root))
    print("운영 소스", len(data["sources"]), data["counts"])
    print("저장소 테스트 경로", len(data["tests"]), data["test_counts"])


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as error:
        sys.exit(f"분석 중단 {error}")
