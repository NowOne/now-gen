"""AM 기준선의 선언과 실행 근거를 별도로 수집한다."""

import hashlib
import json
import os
import re
import subprocess
import time
import uuid
import xml.etree.ElementTree as ET
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

import metrics


def timestamp(ns):
    return datetime.fromtimestamp(ns / 1e9, timezone.utc).isoformat()


ROOT = Path(__file__).resolve().parents[3]
MODULES = metrics.read_run(ROOT / "gradle/modules.json")


def module_path(module):
    """등록된 Gradle ID에 해당하는 소스와 검사 결과만 사용한다."""
    name = module.removeprefix(":")
    metrics.require(name in MODULES, f"등록되지 않은 모듈 {module}")
    return MODULES[name]


def results(root, module):
    return root / module_path(module) / "build/test-results/test"


def parse_suite(content, name, source):
    metrics.require(b"<!DOCTYPE" not in content, "DTD 금지")
    suite = ET.fromstring(content.decode("utf-8"))
    metrics.require(suite.tag == "testsuite", "잘못된 XML 루트")
    # Gradle은 클래스의 표시명을 suite 이름에 쓰지만 각 사례에는 전체 클래스명을 쓴다.
    if suite.get("name") != name:
        metrics.require(source.is_file(), "클래스 소스 누락")
        match = re.search(r'^@DisplayName\("([^"\n]+)"\)\s*(?:public\s+)?class\s+'
                          + re.escape(name.split(".")[-1]) + r'\b',
                          source.read_text(encoding="utf-8"), re.M)
        metrics.require(match and suite.get("name") == match.group(1), "클래스 표시명 불일치")
    metrics.require(all(child.tag in {"properties", "testcase", "system-out", "system-err"}
                        for child in suite), "알 수 없는 항목")
    seen = set()
    cases = []
    for node in suite.findall("testcase"):
        case = {"name": node.attrib["name"], "status": "passed"}
        metrics.require(node.get("classname") == name and case["name"].strip()
                        and case["name"] not in seen, "사례 중복 또는 클래스 불일치")
        seen.add(case["name"])
        outcomes = [c.tag for c in node if c.tag not in {"system-out", "system-err"}]
        metrics.require(len(outcomes) <= 1 and set(outcomes) <= {"failure", "error", "skipped"},
                        "사례 상태 불일치")
        for tag, status in (("failure", "failed"), ("error", "errors"), ("skipped", "skipped")):
            child = node.find(tag)
            if child is not None:
                case["status"] = status
                if tag != "skipped":
                    case["type"] = child.get("type", "unknown")
        cases.append(case)
    counts = Counter(case["status"] for case in cases)
    for field, count in {"tests": len(cases), "failures": counts["failed"],
                         "errors": counts["errors"], "skipped": counts["skipped"]}.items():
        metrics.require(suite.get(field) == str(count), "XML 합계 불일치")
    return cases


def isolate(root, modules, archive):
    """실행 전 XML을 같은 작업 공간의 고유한 보관 폴더로 이동한다."""
    previous = []
    for module in modules:
        folder = results(root, module)
        metrics.require(folder.resolve() == root.resolve() / folder.relative_to(root), "결과 폴더 링크 금지")
        target = archive / module_path(module)
        target.mkdir(parents=True)
        for file in sorted(folder.glob("TEST-*.xml")):
            metrics.require(file.is_file() and not file.is_symlink(), "일반 파일 필요")
            previous.append(dict(module=module, file=file.name,
                                 sha256=hashlib.sha256(file.read_bytes()).hexdigest()))
            file.rename(target / file.name)
    return previous


def collect(root, modules, code, start, end, identity, environment, folder=None):
    """명령 하나에 속한 모든 클래스의 판정 입력과 상세 근거를 만든다."""
    required = {name: module for module, classes in modules.items() for name in classes}
    unexpected = {}
    for module, classes in modules.items():
        expected = {f"TEST-{name}.xml" for name in classes}
        actual = {p.name for p in results(root, module).glob("TEST-*.xml")}
        if actual - expected:
            unexpected[module] = sorted(actual - expected)
    checks, details = [], {}
    for name, module in required.items():
        file = results(root, module) / f"TEST-{name}.xml"
        counts = dict.fromkeys(metrics.COUNTS, 0)
        check = dict(id=name, status="EXECUTED", exit_code=code, counts=counts)
        checks.append(check)
        if not file.is_file():
            details[name] = {"issue": "MISSING"}
            continue
        if file.is_symlink() or not start <= file.stat().st_mtime_ns <= end:
            details[name] = {"issue": "STALE"}
            continue
        content = file.read_bytes()
        try:
            source = root / module_path(module) / "src/test/java" / (name.replace(".", "/") + ".java")
            cases = parse_suite(content, name, source)
        except (ET.ParseError, KeyError, ValueError, LookupError):
            details[name] = {"issue": "INVALID"}
            continue
        counts.update(Counter(case["status"] for case in cases))
        counts["total"] = len(cases)
        details[name] = dict(identity, counts=counts, cases=cases,
                             sha256=hashlib.sha256(content).hexdigest())
        check["evidence"] = dict(identity, path=f"{identity['run_id']}/{name}.json")
    run = dict(identity, version=1, kind="standard", environment=environment,
               started_at=timestamp(start), finished_at=timestamp(end),
               required=required, checks=checks)
    if folder is not None:
        for name, detail in details.items():
            save(folder / f"{name}.json", detail)
        if unexpected:
            save(folder / "unexpected.json", unexpected)
    metrics.require(not unexpected, "예상 밖 XML 또는 중복 결과")
    metrics.validate(run)
    return run, details


def declarations(text):
    """이 후보의 직접 JUnit 애너테이션 수다. Disabled는 별도로 센다."""
    code = re.sub(r'''//[^\n]*|/\*.*?\*/|""".*?"""|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*' '''
                  .rstrip(), " ", text, flags=re.S)
    return Counter(re.findall(
        r"@(?:org\.junit\.jupiter\.(?:api|params)\.)?"
        r"(Test|ParameterizedTest|TestFactory|TestTemplate|RepeatedTest|Disabled)\b", code))


APPLICATION = ":now-am-application"
ADMIN = ":now-admin-mvc-server"


def inventory():
    """AM 표본 두 집합은 application을 공유하되 클래스 이름으로 분리한다."""
    totals = {":" + name: Counter() for name, folder in MODULES.items()
              if folder.startswith("components/authorization/")}
    metrics.require(set(totals) == {":now-am-" + role for role in
                                    ("api", "application", "graphql", "persistence-jpa", "starter")},
                    "AM 모듈 목록 변경")
    config = metrics.read_run(ROOT / "gradle/quality-domains.json")["now-am"]
    scopes = {"A": config["quick"], "B": config["full"]}
    sources = {}
    for module in (*totals, ADMIN):
        root = ROOT / module_path(module) / "src/test/java"
        sources[module] = set()
        for path in root.rglob("*.java"):
            if module in totals:
                totals[module].update(declarations(path.read_text(encoding="utf-8")))
            sources[module].add(".".join(path.relative_to(root).with_suffix("").parts))
    for scope, modules in scopes.items():
        for module, tests in modules.items():
            metrics.require(set(tests) <= sources[module] and not any(t.endswith("GenTest") for t in tests),
                            f"표본 소스 누락 또는 생성 테스트 포함: {scope} {module}")
    # 허용한 연동·업무 패키지의 신규 검사가 등록표에서 빠져도 실패시킨다.
    for scope, prefix in (("A", r"inter\.impl"), ("B", r"service\.(?:event|impl)")):
        classes = {name for name in sources[APPLICATION]
                   if re.fullmatch(rf"com\.nowone\.am\.{prefix}\.\w+Test", name)}
        metrics.require(classes == set(scopes[scope][APPLICATION]), f"AM {scope} 검사 목록 변경")
    metrics.require(scopes["A"][ADMIN] == ["com.nowone.web.mvc.spring.config.AmAuthorizationWiringTest"],
                    "관리자 배선 표본 변경")
    return totals, scopes


def save(path, data):
    with path.open("x", encoding="utf-8") as stream:
        json.dump(data, stream, ensure_ascii=False, indent=2)
        stream.write("\n")


def native(command):
    if os.name == "nt" and command[0] == "./gradlew":
        return [str(ROOT / "gradlew.bat"), *command[1:]]
    return command


def measure(root, modules, command, output, candidate, environment):
    identity = dict(candidate, tree="clean", run_id=uuid.uuid4().hex)
    local = output.parent / "private" / identity["run_id"]
    previous = isolate(root, modules, local / "previous")
    save(local / "previous.json", previous)
    start = time.time_ns()
    with (local / "gradle.log").open("xb") as log:
        code = subprocess.run(native(command), cwd=root, stdout=log, stderr=subprocess.STDOUT).returncode
    end = time.time_ns()
    save(local / "command.json", dict(identity, exit_code=code, start_ns=start, end_ns=end))
    folder = output / identity["run_id"]
    folder.mkdir(parents=True)
    save(folder / "command.json", dict(command=command, exit_code=code, previous_count=len(previous),
                                        elapsed_ns=end - start))
    run, _ = collect(root, modules, code, start, end, identity, environment, folder)
    return run


def compare(first, second):
    result = metrics.compare(first, second)
    if any(first[field] != second[field] for field in ("commit", "tree")):
        return dict(comparison="HOLD", reasons=["CANDIDATE_MISMATCH"], pass_rate_delta_pp=None)
    return result


def command_for(modules):
    command = ["./gradlew", "--offline", "--console=plain", "--continue"]
    for module in modules:
        command.extend([module + ":test", "--rerun"])
        for pattern in modules[module]:
            command.extend(["--tests", pattern])
    return command + ["-x", ":now-cm-webui:minifyJS"]


def check_tasks(text, modules):
    tasks = re.findall(r"^(:\S+) SKIPPED", text, re.M)
    tests = {task for task in tasks if task.endswith(":test")}
    metrics.require(tests == {module + ":test" for module in modules}, "태스크 범위 변경")
    metrics.require(not any(t.endswith((":generateSources", ":minifyJS")) or
                            t.startswith(":now-quality:") or ":now-cm-gen:" in t
                            for t in tasks), "허용하지 않은 태스크")
    return tasks


def environment(version):
    def value(label):
        match = re.search("^" + label + r"[ \t]+(.+)$", version, re.M)
        metrics.require(match, "Wrapper 버전 출력 확인 필요")
        return match.group(1)

    jdk = value("Launcher JVM:")
    gradle = value("Gradle")
    metrics.require(jdk.startswith("25.") and gradle == "9.1.0"
                    and "using current Java home" in value("Daemon JVM:"), "JDK 또는 Wrapper 불일치")
    return {"os": re.sub(r"[^\w.-]+", "-", value("OS:")),
            "jdk": re.sub(r"[^\w.-]+", "-", jdk).strip("-"), "gradle": gradle}


def candidate(root):
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=root, text=True)

    metrics.require(not git("status", "--short", "-uall"), "작업 트리 변경 감지")
    commit, tree = git("rev-parse", "HEAD", "HEAD^{tree}").splitlines()
    return dict(commit=commit, tree=tree)


def repeat(scopes, output, invoke):
    runs = {key: [] for key in scopes}
    for number in (1, 2):
        for scope, modules in scopes.items():
            run = invoke(scope, modules, output)
            save(output / f"{scope}{number}.json", run)
            runs[scope].append(run)
    return {scope: compare(*pair) for scope, pair in runs.items()}


def main():
    fixed = candidate(ROOT)
    manifest = ROOT / "aiworks/.scratch" / ("am-" + uuid.uuid4().hex)
    output = manifest / "results"
    output.mkdir(parents=True)
    print(manifest.relative_to(ROOT), flush=True)

    def gradle(*args):
        return subprocess.check_output(native(["./gradlew", *args]), cwd=ROOT, text=True, errors="replace")

    env = environment(gradle("--version"))
    totals, scopes = inventory()
    commands = {key: command_for(modules) for key, modules in scopes.items()}
    for key, modules in scopes.items():
        text = gradle(*commands[key][1:], "--dry-run")
        save(manifest / f"{key}-tasks.json", check_tasks(text, modules))
    save(output / "manifest.json", dict(fixed, environment=env, declarations=totals,
                                        scopes=scopes, commands=commands))

    def invoke(scope, modules, folder):
        metrics.require(environment(gradle("--version")) == env, "환경 변경")
        metrics.require(candidate(ROOT) == fixed, "측정 후보 변경")
        run = measure(ROOT, modules, commands[scope], folder, fixed, env)
        metrics.require(candidate(ROOT) == fixed, "실행 중 변경")
        print(scope, metrics.summarize(run), flush=True)
        return run

    comparisons = repeat(scopes, output, invoke)
    save(output / "comparisons.json", comparisons)
    print(comparisons)
    verdicts = [metrics.summarize(metrics.read_run(p))["verdict"]
                for p in output.glob("[AB][12].json")]
    if "FAIL" in verdicts:
        return 1
    return 3 if any(item["comparison"] == "HOLD" for item in comparisons.values()) else 0


if __name__ == "__main__":
    raise SystemExit(main())
