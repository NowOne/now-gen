"""기준표와 실행된 JUnit 결과를 대조한다. --run 없이 소스와 연결만 검사한다."""
import argparse
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from collections import defaultdict

from atlas import DOCS, ROOT, OWNERS


def plan():
    ids = set()
    selected = defaultdict(lambda: defaultdict(set))
    rows = [line for line in (DOCS / "review/baseline.md").read_text(encoding="utf-8").splitlines()
            if line.startswith("|")][2:]
    if not rows:
        raise ValueError("기준표가 비어 있습니다.")
    for row in rows:
        key, given, expected, name, method = [s.strip() for s in row.strip("|").split("|")]
        if (not all([key, given, expected, method]) or key in ids
                or not re.fullmatch(r"\w+Test", name) or not re.fullmatch(r"\w+", method)):
            raise ValueError(row)
        ids.add(key)
        paths = [p for folder in OWNERS for p in (ROOT / folder / "src/test/java").rglob(f"{name}.java")]
        if len(paths) != 1:
            raise ValueError(f"{key} 클래스 경로 후보 {paths}")
        path = paths[0]
        text = path.read_text(encoding="utf-8")
        if not re.search(rf"\bvoid\s+{method}\s*\(", text):
            raise ValueError(f"{key} 메서드 누락")
        module, java = path.relative_to(ROOT).as_posix().split("/src/test/java/")
        declarations = re.findall(r"^(?:public |final )*class\s+(\w+Test)\b", text, re.M)
        if len(declarations) != 1:
            raise ValueError(f"{key} 테스트 클래스 선언 확인 필요 {declarations}")
        package = re.search(r"^package\s+([\w.]+);", text, re.M)
        selected[module][package[1] + "." + declarations[0]].add(method)
    return selected, len(ids)


def verify(path, name, methods, start, display_name=None):
    if not path.exists() or path.stat().st_mtime_ns < start:
        raise ValueError(f"이번 실행 결과 없음 {name}")
    suite = ET.parse(path).getroot()
    cases = suite.findall("testcase")
    names = {c.attrib["name"].split("(")[0] for c in cases if c.get("classname") == name}
    expected = display_name or name
    if (suite.get("name") != expected or methods - names
            or any(c.get("classname") != name for c in cases)):
        raise ValueError(f"결과 불일치 {name} {methods - names}")
    if not cases or int(suite.attrib["tests"]) != len(cases) or any(
        int(suite.attrib[k]) for k in ("errors", "failures", "skipped")
    ) or any(c.find(k) is not None for c in cases for k in ("error", "failure", "skipped")):
        raise ValueError(f"실패·누락·건너뜀 {name}")
    return len(cases)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run", action="store_true", help="선택한 Gradle 테스트 실행")
    args = parser.parse_args()
    selected, count = plan()
    print(f"ids={count} classes={sum(map(len, selected.values()))} modules={len(selected)}", flush=True)
    if not args.run:
        return
    command = [str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")), "--offline", "--console=plain", "-q"]
    for module, classes in selected.items():
        command.append(":" + OWNERS[module] + ":test")
        for name in classes:
            command.extend(["--tests", name])
        command.append("--rerun")
    start = time.time_ns()
    subprocess.run(command, cwd=ROOT, check=True)
    total = 0
    for module, classes in selected.items():
        for name, methods in classes.items():
            path = ROOT / module / "build/test-results/test" / f"TEST-{name}.xml"
            passed = verify(path, name, methods, start)
            print(name.split(".")[-1], passed)
            total += passed
    print(f"passed={total} elapsed={(time.time_ns() - start)/1e9:.2f}s")


if __name__ == "__main__":
    main()
