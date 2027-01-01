"""제품 요구, 세부 조건, 구현 근거 및 테스트 실행 대상을 함께 검사한다."""
import argparse
from collections import Counter, defaultdict
import json
import os
from pathlib import Path
import re
import sys
import tempfile
import time
from xml.etree import ElementTree

import prd

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
WIKI = ROOT / "docs"
STATES = ("충족", "부분", "미구현", "미검증")
SCOPES = ("출시", "후속", "제외")


def inventory(expected, rows):
    result = {}
    scopes = {}
    for row in rows:
        key = row["id"]
        scope = row.get("scope", "출시")
        allowed = ("해당 없음",) if scope == "제외" else STATES
        if scope not in SCOPES or scopes.setdefault(key.partition(".")[0], scope) != scope:
            raise ValueError(f"{key} 요구별 출시 범위 확인")
        if key in result or key not in expected or row["status"] not in allowed or not row["note"].strip():
            raise ValueError(f"{key} 중복·번호·분류·근거 확인")
        if not all(isinstance(row[k], list) for k in ("tests", "source")):
            raise ValueError(key)
        if row["status"] == "충족" and not (row["tests"] and row["source"]):
            raise ValueError(key + " 구현과 테스트 모두 필요")
        result[key] = row
    if expected - result.keys():
        raise ValueError("누락 " + str(sorted(expected - result.keys())))
    return result


def aggregate(states):
    return states[0] if len(set(states)) == 1 else "부분"


def sources():
    modules = json.loads((ROOT / "gradle/modules.json").read_text())
    index = {"source": defaultdict(list), "tests": defaultdict(list)}
    for base in modules.values():
        for kind, tree in (("source", "main"), ("tests", "test")):
            for file in (ROOT / base / "src" / tree / "java").rglob("*.java"):
                index[kind][file.stem].append(file)
    return index


def resolve(name, index):
    target, _, method = name.partition("#")
    files = index.get(target, [ROOT / target])
    if len(files) != 1 or not files[0].is_file() or not files[0].resolve().is_relative_to(ROOT):
        raise ValueError("파일 없음 또는 중복 " + name)
    if method and not re.search(r"\b" + re.escape(method) + r"\s*\(", files[0].read_text()):
        raise ValueError("메서드 확인 " + name)
    return files[0]


def scope_table(scopes, statuses):
    lines = ["| 출시 범위 | 요구 수 | 충족 | 부분 | 미구현 | 미검증 | 해당 없음 |",
             "|---|---:|---:|---:|---:|---:|---:|"]
    for label in (*SCOPES, "전체"):
        counts = Counter(statuses[k] for k in scopes if label == "전체" or scopes[k] == label)
        values = [str(counts[s]) for s in (*STATES, "해당 없음")]
        lines.append(f"| {label} | {sum(counts.values())} | " + " | ".join(values) + " |")
    return lines


def summary(states):
    counts = Counter(states)
    labels = (*STATES, "해당 없음") if counts["해당 없음"] else STATES
    return " · ".join(f"{key} {counts[key]}" for key in labels)


def result_key(ref, tests):
    name, _, method = ref.partition("#")
    path = resolve(name, tests)
    declarations = re.findall(r"^(?:public |final )*class\s+(\w+Test)\b", path.read_text(), re.M)
    if len(declarations) != 1:
        raise ValueError(f"{name} 테스트 클래스 선언 확인 필요")
    return declarations[0] + ("#" + method if method else "")


def results(modules, additional=()):
    passed = set()
    folders = [ROOT / base / "build/test-results/test" for base in modules.values()]
    for folder in folders + list(additional):
        for xml in folder.glob("TEST-*.xml"):
            suite = ElementTree.parse(xml).getroot()
            for case in suite.iter("testcase"):
                if any(case.find(k) is not None for k in ("skipped", "error", "failure")):
                    continue
                cls = case.attrib["classname"].split(".")[-1].split("$")[0]
                method = case.attrib["name"].split("(")[0]
                passed.update([cls, cls + "#" + method])
    return passed


def generate():
    if str(WIKI / "tools") not in sys.path:
        sys.path.insert(0, str(WIKI / "tools"))
    import req
    import atlas
    items, conditions, chapters = req.read_products()
    for _, ids, _, _ in atlas.decision_rows():
        if any("REQ-" + code not in items for code in ids.split()):
            raise ValueError("모듈 판정에 존재하지 않는 요구가 있습니다. " + ids)
    groups = {k: [c for c in conditions if c.startswith(k + ".")] or [k] for k in items}
    expected = {c for group in groups.values() for c in group}
    rows = [json.loads(line) for path in sorted((HERE / "contracts").glob("coverage-*.jsonl"))
            for line in path.read_text().splitlines() if line]
    index = sources()
    paths, errors, java = {}, [], set()
    for row in rows:
        for kind in index:
            for ref in row[kind]:
                try:
                    paths[kind, ref] = resolve(ref, index[kind])
                    if kind == "tests" and ref.partition("#")[0] in index[kind]:
                        java.add(ref)
                except ValueError as exc:
                    errors.append(f"{row['id']} {exc}")
    if errors:
        raise ValueError("\n".join(errors))
    evidence = inventory(expected, rows)
    statuses = {key: aggregate([evidence[c]["status"] for c in group]) for key, group in groups.items()}
    scopes = prd.release_scopes(groups, evidence)
    suites = json.loads((HERE / "test/suites.json").read_text())
    if not suites.keys() <= conditions.keys():
        raise ValueError("추가 실행 대상의 조건 번호 확인")
    mapped = {}
    for cid in sorted(conditions):
        tests = set(suites.get(cid, []))
        for ref in evidence[cid]["tests"]:
            if ref.startswith("tools/verification/check-hr-minimal-server.py"):
                tests.add("hr-load" if ref.endswith("#measure_hr") else "hr-jar")
            if ref in ("tools/verification/check-docs.py", "tools/verification/test_check_workflow.py"):
                tests.add("docs" if ref.endswith("check-docs.py") else "workflow")
            if ref.startswith("ui/runtime/test/"):
                tests.add("ui-browser" if ref.endswith(".mjs") else "ui-unit")
            name = ref.partition("#")[0]
            if name == "A2uiBrowserTest":
                tests.add("a2ui")
            if ref in java and name not in ("A2uiBrowserTest", "CompanyBrowserTest", "NowBrowserTest"):
                tests.add(name)
        if tests:
            mapped[cid] = sorted(tests)
    lines = ["# 제품 요구 검증표", "", "[요구 색인](README.md) · [출시 기준](release.md)", "",
             f"제품 요구 {len(items)}개 · " + summary(statuses.values()), "",
             f"세부 조건 {len(conditions)}개 · " + summary(evidence[c]["status"] for c in conditions), "",
             *scope_table(scopes, statuses), "",
             "출시 완료율은 출시 대상 중 충족 비율이다. 후속은 소스를 대조해 일부 업무에만 구현된 경우도 부분으로 판정했다. "
             "제외는 보류·철회한 요구로 구현 판정 대상에서 뺀다.", "",
             f"자동 실행기에 연결된 조건은 {len(mapped)}개다. 연결은 관련 회귀 시험을 찾았다는 뜻이다. "
             "브라우저·별도 스크립트·생성기 시험 등은 표의 근거를 함께 확인한다. "
             "판정은 구현과 검증 범위에 대한 검토 결과다. 실행 시점의 통과 여부는 해당 실행 결과에서 확인한다.", "",
             "조건별 판정이 다르면 요구 전체를 부분으로 집계한다. "
             f"개별 조건이 없는 {len(expected - conditions.keys())}개 요구는 본문을 직접 대조한다.", "",
             "수정할 때는 `tools/verification/contracts/coverage-*.jsonl`의 근거를 갱신하고 "
             "`python -B tools/verification/acceptance.py --write`로 이 문서와 실행 목록, PRD와 개발자 가이드를 함께 갱신한다."]
    # 근거 파일의 상위 폴더만 조회해 갱신마다 모든 모듈과 경로를 교차 비교하지 않는다.
    module_dirs = {ROOT / base: name for name, base in atlas.MODULES.items()}
    owners = {ref: {module_dirs[parent] for parent in path.parents if parent in module_dirs}
              for (kind, ref), path in paths.items() if kind == "source"}
    for key, group in groups.items():
        lines += ["", f'<a id="{key.lower()}"></a>', "## " + items[key].splitlines()[0] + " · " + scopes[key] + " · " + statuses[key], ""]
        for cid in group:
            row = evidence[cid]
            if cid in conditions:
                lines += [f"**{cid}** {conditions[cid]}", ""]
            lines += [f"- **{row['status']}** · {row['note']}"]
            modules = {name for ref in row["source"] for name in owners[ref]}
            if modules:
                labels = [f"[{name}](../ref/{atlas.module_page(name, atlas.MODULES[name])}.md#{name})"
                          for name in sorted(modules)]
                lines += ["- 모듈과 직접·간접 소비자 · " + " · ".join(labels)]
            for kind, label in (("source", "구현" if row["status"] == "충족" else "검토 근거"), ("tests", "검사")):
                refs = [f"[{ref.split('/')[-1]}]({Path(os.path.relpath(paths[kind, ref], WIKI / 'requirements')).as_posix()})"
                        for ref in row[kind]]
                if refs:
                    lines += [f"- {label} · " + " · ".join(refs)]
            lines += [""]
    page, guide = prd.manuals(items, conditions, chapters, groups, evidence, statuses, mapped)
    outputs = {
        req.DOC / "coverage.md": prd.okf.preserve(req.DOC / "coverage.md", "\n".join(lines).rstrip() + "\n"),
        req.TEST / "conditions.json": json.dumps(sorted(conditions), indent=2) + "\n",
        req.TEST / "requirements.json": json.dumps(mapped, indent=2) + "\n",
        req.DOC / "README.md": prd.index(items, conditions, chapters),
        **prd.live_pages(page, guide),
    }
    return outputs, java, (lines[4], lines[6], f"자동 연결 {len(mapped)}")


def refresh(write):
    outputs, java, totals = generate()
    # Git 체크아웃에 따른 CRLF 차이만 비교에서 제외하고 원본과 생성 결과는 그대로 둔다.
    changed = [p for p, text in outputs.items()
               if not p.exists() or prd.okf.read(p).replace("\r\n", "\n") != text.replace("\r\n", "\n")]
    if changed and not write:
        raise ValueError("갱신 필요 " + ", ".join(p.name for p in changed))
    for path in changed:
        # 브라우저가 쓰는 중간 결과를 읽지 않도록 완성된 파일을 교체한다.
        with tempfile.NamedTemporaryFile(dir=path.parent, mode="w", encoding="utf-8", newline="", delete=False) as tmp:
            tmp.write(outputs[path])
        try:
            os.chmod(tmp.name, path.stat().st_mode & 0o777 if path.exists() else 0o644)
            os.replace(tmp.name, path)
        finally:
            Path(tmp.name).unlink(missing_ok=True)
    print(*totals, sep="\n", flush=True)
    return java


def watch():
    """입력 변경을 묶어 처리하고 저장 중인 문법 오류는 다음 저장에서 재시도한다."""
    previous = None
    while True:
        inputs = [*prd.SOURCE.glob("product-*.md"), prd.SOURCE / "release.md",
                  *HERE.glob("contracts/coverage-*.jsonl"), HERE / "test/suites.json",
                  HERE / "prd-flows.json", HERE / "prd.html.in"]
        current = {p: p.stat().st_mtime_ns for p in inputs if p.exists()}
        if current != previous:
            time.sleep(0.15)
            try:
                refresh(True)
            except (OSError, ValueError, KeyError, TypeError) as exc:
                print(f"갱신 대기 · {exc}", file=sys.stderr, flush=True)
            previous = current
        time.sleep(0.4)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--write", action="store_true")
    mode.add_argument("--watch", action="store_true", help="제품 요구와 판정 변경을 감지해 문서를 자동 갱신")
    parser.add_argument("--results", action="store_true", help="로컬 JUnit XML에서 성공 사례가 없는 연결 표시")
    parser.add_argument("--reports", action="append", type=Path, default=[], help="같은 후보의 별도 브라우저 실행 JUnit XML 폴더")
    args = parser.parse_args()
    if args.watch:
        if args.results:
            parser.error("--watch와 --results는 따로 실행하세요")
        try:
            watch()
        except KeyboardInterrupt:
            return
    java = refresh(args.write)
    if args.results:
        observed = results(json.loads((ROOT / "gradle/modules.json").read_text()), args.reports)
        tests = sources()["tests"]
        missing = {name for name in java if result_key(name, tests) not in observed}
        print(f"JUnit 성공 사례가 있는 연결 {len(java)-len(missing)}/{len(java)}")
        if missing:
            raise ValueError("성공 기록 없음 " + str(sorted(missing)))


if __name__ == "__main__":
    main()
