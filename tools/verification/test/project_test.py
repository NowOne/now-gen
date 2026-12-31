"""로컬과 CI가 같은 Gradle 표본, 테스트 이름 및 결과 형식을 사용한다."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import time
import uuid
from xml.etree import ElementTree

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
sys.path.insert(0, str(ROOT / "tools/verification"))
sys.path.insert(0, str(ROOT / "tools/verification/quality"))
from worktree import build_lock, tool_env
import domains
import observe
from collect_am import ADMIN, native

OUT = ROOT / "build/test-evidence"
CONFIG = "com.nowone.web.mvc.spring.config."
BROWSER = {"hr", "cms", "tenant", "visual", "a2ui"}
SUPPORT = ["E2eDataTest", "FixtureTest", "TestToolsTest"]
TASKS = ["quick", "domain", "api", "e2e", "req", "changed", "full", "fixtures", "visual", "coverage"]


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT, stderr=subprocess.DEVNULL).decode("utf-8")


def full_regression(path):
    return path.startswith(("tools/verification/test/", "tools/verification/a2ui", "tools/verification/test-a2ui",
                            "ui/")) or path in {"project-test", "tools/verification/worktree.py", "gradle/modules.json",
                                                "settings.gradle"}


def impact(paths):
    if any(full_regression(path) or path.startswith("tools/ai/") for path in paths):
        return list(domains.REGISTRY)
    affected = domains.affected(paths)
    return [d for d in domains.REGISTRY if d in affected]


def changed(base):
    commit = git("rev-parse", "--verify", "--end-of-options", base + "^{commit}").strip()
    paths = git("diff", "--no-renames", "--name-only", "-z", commit, "--")
    paths += git("ls-files", "-z", "--others", "--exclude-standard")
    return [p for p in paths.split("\0") if p]


def requirements():
    ids = json.loads((HERE / "conditions.json").read_text(encoding="utf-8"))
    if not isinstance(ids, list) or not all(isinstance(c, str) and re.fullmatch(r"[A-Z]+-\d+(?:-\d+)?\.\d+", c) for c in ids):
        raise ValueError("수락 조건 ID 형식을 확인하세요")
    conditions = set(ids)
    links = json.loads((HERE / "requirements.json").read_text(encoding="utf-8"))
    if not ids or len(conditions) != len(ids) or not set(links) <= conditions or any(not v for v in links.values()):
        raise ValueError("수락 조건과 테스트 연결표를 확인하세요")
    return sorted(conditions), links


def registry():
    table = {}
    for module, classes in domains.bindings(domains.REGISTRY, "full").items():
        for name in classes:
            short = name.split(".")[-1]
            if short in table and table[short] != (module, name):
                raise ValueError("테스트 이름 중복 " + short)
            table[short] = (module, name)
    for name in SUPPORT + ["CompanyLoginTest", "CompanyPoolTest", "CompanyIsolationTest", "CmsMenuAccessTest", "CmsContentGraphQlContractTest", "A2uiBrowserTest", "NowBrowserTest"]:
        table[name] = (ADMIN, CONFIG + name if name != "CmsContentGraphQlContractTest"
                       else "com.nowone.cms.graphql." + name)
    required = {name for tests in requirements()[1].values() for name in tests}
    for module, base in json.loads((ROOT / "gradle/modules.json").read_text()).items():
        folder = ROOT / base / "src/test/java"
        for path in folder.rglob("*Test.java"):
            if path.stem not in required:
                continue
            text = path.read_text(encoding="utf-8")
            declarations = re.findall(r"^(?:public |final )*class\s+(\w+Test)\b", text, re.M)
            package = re.search(r"^package\s+([\w.]+);", text, re.M)
            if not package or len(declarations) != 1:
                raise ValueError("테스트 클래스 선언 확인 " + path.stem)
            name = package[1] + "." + declarations[0]
            value = (":" + module, name)
            if path.stem in table and table[path.stem] != value:
                raise ValueError("테스트 이름 중복 " + path.stem)
            table[path.stem] = value
    return table


def plan(args):
    action, name = args.action, args.name
    needs_name = action in ("req", "domain", "api")
    if (needs_name and not name) or (name and not needs_name and action != "e2e"):
        raise ValueError("명령과 대상 이름을 확인하세요")
    if args.update_baseline and action != "visual":
        raise ValueError("화면 기준 저장은 visual 명령에서만 지원합니다")
    steps, names, linked, unmapped, mapping = [], [], [], [], {}
    table = registry()
    if action in ("quick", "domain", "changed", "full"):
        selected = list(domains.REGISTRY)
        paths = []
        if action == "domain":
            selected = domains.parse(name)
        if action == "changed":
            paths = changed(args.base)
            selected = impact(paths)
        if selected:
            level = "quick" if action == "quick" else "full"
            steps.append({"quality":level, "domains":selected})
        if action == "full" or (action == "changed" and "now-mvc-server" in selected):
            names.extend(SUPPORT)
        if action == "full" or (action == "changed" and any(
                full_regression(p) or "A2ui" in p or "BrowserTest" in p or "E2eData" in p
                or "/resources/e2e/" in p for p in paths)):
            names.extend(["hr", "cms", "a2ui"])
    elif action == "fixtures":
        names = SUPPORT
    elif action == "api":
        domain, = domains.parse(name)
        names = sorted({c.split(".")[-1] for classes in domains.bindings([domain], "full").values()
                        for c in classes if re.search("graphql|gql", c, re.I)})
    elif action in ("e2e", "visual"):
        mode = name or ("a2ui" if action == "e2e" else action)
        if mode not in BROWSER or (action == "e2e" and mode == "visual"):
            raise ValueError("지원하는 화면은 hr, cms, tenant, a2ui입니다")
        names = [mode]
    elif action in ("req", "coverage"):
        conditions, links = requirements()
        selected = [c for c in conditions if not name or c == name.upper() or c.split(".")[0] == name.upper()]
        if not selected:
            raise ValueError("수락 기준에 없는 요구 번호입니다")
        linked = [c for c in selected if c in links]
        mapping = {c:links[c] for c in linked}
        unmapped = [c for c in selected if c not in links]
        names = sorted({n for c in linked for n in links[c]})
    by_module = {}
    for n in dict.fromkeys(names):
        if n in BROWSER:
            steps.append({"browser":n})
        elif n in ("hr-jar", "hr-load", "docs", "workflow"):
            steps.append({"check": n})
        elif n in ("ui-unit", "ui-browser"):
            steps.append({"runtime": n})
        elif n in table:
            module, cls = table[n]
            by_module.setdefault(module, []).append(cls)
        else:
            raise ValueError("실행할 수 없는 테스트 연결 " + n)
    if by_module:
        steps.insert(0, {"tests":by_module})
    return dict(target=" ".join(x for x in (action, name) if x), steps=steps, linked=linked, unmapped=unmapped,
                related_tests=mapping, scope="related_tests" if action in ("req","coverage") else "tests")


def verdict(code, cases, missing):
    if "FAIL" in cases.values():
        return "FAIL"
    if code:
        return "ERROR"
    if missing or not cases or "MISSING" in cases.values():
        return "MISSING"
    if "SKIP" in cases.values():
        return "SKIPPED"
    return "PASS"


def safe_case(key):
    # 매개변수 표시명, 입력값, 예외 메시지는 출력하지 않는다.
    cls, _, label = key.partition("/")
    method = re.fullmatch(r"(\w+)\(\)", label)
    if not re.fullmatch(r"[\w.$]+", cls):
        cls = "test"
    return cls + "/" + (method[1] if method else hashlib.sha256(label.encode()).hexdigest()[:16])


def write_report(out, report):
    report = dict(report)
    report["cases"] = {safe_case(k): v for k, v in report["cases"].items()}
    (out/"summary.json").write_text(json.dumps(report, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
    summary = [f"# {report['target']} · {report['status']}", "",
               f"통과 {report['passed']} · 실패 {report['failed']} · 미실행 {report['skipped']}", ""]
    if report.get("scope") == "related_tests":
        summary.extend(["연관 회귀 시험 결과다. 수락 조건 충족과 PRD 완료 여부는 별도로 판정한다.", ""])
    if report.get("failed_tasks"):
        summary.extend(["## 실패한 Gradle 작업", "", *["- "+x for x in report["failed_tasks"]], ""])
    for label, field in (("실패", [k for k,v in report["cases"].items() if v == "FAIL"]),
                         ("누락", report["missing"]), ("관련 수락 조건", report["linked"]),
                         ("미연결 조건", report["unmapped"])):
        if field:
            summary.extend([f"## {label}", "", *["- "+x for x in field], ""])
    (out/"result.md").write_text("\n".join(summary)+"\n", encoding="utf-8")


def server_evidence(out, modules, task, start):
    # 원본 XML의 메시지, 표준 출력, SQL에는 비밀값이 섞일 수 있다.
    with (out/"server.log").open("a", encoding="utf-8") as log:
        for module in modules:
            folder = ROOT / observe.module_path(module) / "build/test-results" / task
            for xml in folder.glob("TEST-*.xml"):
                if xml.is_symlink() or xml.stat().st_mtime_ns < start:
                    continue
                for case in ElementTree.parse(xml).findall("testcase"):
                    for problem in case.findall("failure") + case.findall("error"):
                        key = case.attrib["classname"] + "/" + case.attrib["name"]
                        causes = re.findall(r"^(?:Caused by: )?([\w.$]+(?:Exception|Error))\b",
                                            problem.text or "", re.M)
                        frames = re.findall(r"\b(com\.nowone\.[\w.$]+\(\w+\.java:\d+\))", problem.text or "")
                        print(safe_case(key), *causes[:8], *frames[:2], file=log)


def browser_evidence(out, mode, start):
    directory = out / mode
    if mode == "a2ui":
        directory.mkdir(exist_ok=True)
        folder = ROOT / observe.module_path(ADMIN) / "build"
        trace = []
        for name in ("a2ui-browser.log", "a2ui-reopened.log"):
            source = folder / name
            if not source.is_file() or source.is_symlink() or source.stat().st_mtime_ns < start:
                return [name]
            log = source.read_text(encoding="utf-8",errors="replace")
            if name == "a2ui-browser.log":
                screens = re.findall(r"^PASS ([a-z][a-z0-9-]*) [1-9]\d* open\b", log, re.M)
                coverage = re.search(r"^COVERAGE (.+)$", log, re.M)
                summary = json.loads(coverage[1]) if coverage else {}
                if (not screens or len(set(screens)) != len(screens)
                        or summary.get("screens") != len(screens) or summary.get("failed") != 0):
                    return ["a2ui 화면 목록"]
                trace.append(dict(source=name, screens=screens))
            else:
                if "PASS 권한 회수" not in log.splitlines():
                    return ["a2ui 권한 회수"]
                trace.append(dict(source=name, accessRevoked=True))
        (directory/"trace.json").write_text(json.dumps(trace, indent=2)+"\n",encoding="utf-8")
        return []
    path = directory/"trace.json"
    trace = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else []
    return [] if trace and trace[-1].get("step") == "done" else [mode + "/trace.json"]


def browser_env(out, mode, update):
    env = tool_env(ROOT, os.environ)
    env.update(A2UI_E2E="true", NOW_TEST_MODE=mode, NOW_EVIDENCE=str(out),
               NOW_UPDATE_BASELINE="yes" if update else "no")
    if not env.get("CHROME_PATH"):
        candidates = ["/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
                      "C:/Program Files/Google/Chrome/Application/chrome.exe",
                      shutil.which("google-chrome"), shutil.which("chromium")]
        env["CHROME_PATH"] = next((c for c in candidates if c and Path(c).is_file()), "")
    if not Path(env["CHROME_PATH"]).is_file() or not shutil.which("node") or subprocess.run(
            ["node","-e","require.resolve('playwright-core')"], env=env, cwd=ROOT, capture_output=True).returncode:
        raise ValueError("Chrome과 playwright-core 설치 및 CHROME_PATH, NODE_PATH를 확인하세요")
    return env


def execute(step, out, args):
    # 결과 XML과 브라우저 원본을 읽는 동안에도 다음 실행이 덮어쓰지 못하게 한다.
    with build_lock(ROOT):
        return execute_locked(step, out, args)


def execute_locked(step, out, args):
    if "check" in step:
        mode = step["check"]
        env = tool_env(ROOT, os.environ)
        if mode in ("hr-jar", "hr-load"):
            build = ["./gradlew", "--console=plain", ADMIN + ":minimalBootJar"]
            if args.offline:
                build.append("--offline")
            proc = subprocess.run(native(build), cwd=ROOT, env=env, stdout=subprocess.PIPE)
            jars = list((ROOT / "solutions/admin/build/libs").glob("*-minimal.jar"))
            if proc.returncode or len(jars) != 1:
                return proc.returncode or 2, {}, [mode], ["minimalBootJar"]
            cmd = [sys.executable, "-B", str(HERE.parent / "check-hr-minimal-server.py"), str(jars[0])]
            if mode == "hr-load":
                cmd.append("--measure")
            pattern = rb"^PASS "
        elif mode == "docs":
            cmd = [sys.executable, "-B", str(HERE.parent / "check-docs.py")]
            pattern = rb"^pages=[1-9]\d* .* errors=0$"
        else:
            cmd = [sys.executable, "-B", "-m", "unittest", "discover", "-s", "tools/verification",
                   "-p", "test_check_workflow.py"]
            pattern = rb"^Ran [1-9]\d* tests? in .*\s+OK$"
        result = subprocess.run(cmd, cwd=ROOT, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        found = re.search(pattern, result.stdout, re.M)
        if result.returncode:
            return result.returncode, {mode: "FAIL"}, [], [mode]
        return 0, {mode: "PASS"} if found else {}, [] if found else [mode], []
    if "runtime" in step:
        mode = step["runtime"]
        env = os.environ.copy()
        env.pop("AI_PROOF", None)
        if mode == "ui-browser":
            if not env.get("CHROME_PATH"):
                chrome = Path("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome")
                if chrome.is_file():
                    env["CHROME_PATH"] = str(chrome)
            cmd = ["node", "test/browser.mjs"]
        else:
            cmd = ["node", "node_modules/vitest/vitest.mjs", "run", "--dir", "test", "--reporter=json"]
        result = subprocess.run(cmd, env=env, cwd=ROOT / "ui/runtime", stdout=subprocess.PIPE)
        if result.returncode:
            return result.returncode, {mode: "FAIL"}, [], [mode]
        if mode == "ui-browser":
            seen = re.search(rb"^PASS preview [1-9]\d* screens$", result.stdout, re.M)
            return 0, {mode: "PASS"} if seen else {}, [] if seen else [mode], []
        report = json.loads(result.stdout)
        cases = {mode + "/" + str(i): ("PASS" if test["status"] == "passed" else "SKIP")
                 for i, test in enumerate(t for suite in report["testResults"] for t in suite["assertionResults"])}
        return 0, cases, [] if cases else [mode], []
    options = observe.options_for(args.offline)
    if "browser" in step:
        # 서버 전용 검사와 달리 브라우저는 실제 번들이 필요하다. 증분 판단은 Gradle에 맡긴다.
        bundle = ":now-cm-webui:minifyJS"
        index = options.index(bundle)
        if not index or options[index - 1] != "-x":
            raise ValueError("브라우저 번들 태스크 옵션을 확인하세요")
        del options[index - 1]
    if "quality" in step:
        scope = step["domains"]
        level = step["quality"]
        modules = domains.bindings(scope, level)
        start = time.time_ns()
        result = observe.execute(level, ["quality"+level.title(),domains.parameter(scope)], list(modules), options)
        server_evidence(out, modules, "qualitySample", start)
        cases = result["cases"]
        missing = sorted({c for names in modules.values() for c in names} - {k.split("/")[0] for k in cases})
        if result["status"] == "MISSING" and not missing:
            missing.append("qualitySample")
        return result["exit_code"] or int(result["status"] not in ("PASS","MISSING")), cases, missing, result["failed_tasks"]
    cmd = ["./gradlew", *options]
    env = os.environ.copy()
    mode = step.get("browser")
    if mode:
        if mode == "visual" and not args.update_baseline:
            missing = [f"hr-{width}.png" for width in (1280,390)
                       if not (ROOT/"build/test-baselines"/f"hr-{width}.png").is_file()]
            if missing:
                return 0, {}, missing, []
        env = browser_env(out, mode, args.update_baseline)
        if mode == "a2ui":
            cmd += ["-I","tools/verification/a2ui-domains.gradle"]
        browser_test = {"a2ui": "A2uiBrowserTest", "tenant": "CompanyBrowserTest"}.get(mode, "NowBrowserTest")
        modules = {ADMIN:[CONFIG + browser_test]}
    else:
        modules = step["tests"]
    for module, tests in modules.items():
        cmd += [module+":test","--rerun"]
        for cls in tests:
            cmd += ["--tests",cls]
    start = time.time_ns()
    proc = subprocess.run(native(cmd), env=env, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    server_evidence(out, modules, "test", start)
    cases, missing = {}, []
    for module, tests in modules.items():
        seen = observe.tests(module,"test",start,{})
        missing.extend(sorted(set(tests) - {k.split("/")[0] for k in seen}))
        for key, value in seen.items():
            cases[(mode+"." if mode else "")+key] = value
    failed = re.findall(r"(?m)^> Task (:[\w:-]+) FAILED",proc.stdout.decode(errors="replace"))
    if mode and (mode == "a2ui" or not proc.returncode):
        missing.extend(browser_evidence(out, mode, start))
    return proc.returncode, cases, missing, failed


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action",choices=TASKS)
    parser.add_argument("name", nargs="?")
    parser.add_argument("--base",default="HEAD")
    parser.add_argument("--offline",action="store_true")
    parser.add_argument("--plan",action="store_true")
    parser.add_argument("--generator-tests", action="store_true", help="임시 디렉터리 생성기 시험 실행")
    parser.add_argument("--update-baseline",action="store_true")
    args = parser.parse_args()
    try:
        info = plan(args)
    except (ValueError, subprocess.CalledProcessError) as error:
        print(str(error) if isinstance(error, ValueError) else "Git 기준점 확인 필요", file=sys.stderr)
        return 2
    if args.plan or args.action == "coverage":
        print(json.dumps(info, ensure_ascii=False, indent=2))
        return 0
    if not args.generator_tests and any(":now-cm-gen" in s.get("tests", {}) for s in info["steps"]):
        print("임시 폴더 생성기 시험을 명시한 경우에만 --generator-tests를 사용하세요.", file=sys.stderr)
        return 2
    out = OUT/(time.strftime("%Y%m%d-%H%M%S")+"-"+uuid.uuid4().hex[:8])
    out.mkdir(parents=True)
    print(out, flush=True)
    start = time.monotonic()
    cases, missing, failed, codes = {}, [], [], []
    for idx, step in enumerate(info["steps"]):
        print("실행", step.get("browser",step.get("quality",step.get("runtime", step.get("check", "JUnit")))),flush=True)
        try:
            code, observed, absent, tasks = execute(step,out,args)
            # 같은 클래스가 여러 단계에서 실행되어도 앞 단계 실패를 덮지 않는다.
            cases.update({f"step{idx+1}."+k:v for k,v in observed.items()})
            missing.extend(absent)
            failed.extend(tasks)
            codes.append(code)
        except (OSError, ValueError, ElementTree.ParseError) as exc:
            advice = "Chrome과 playwright-core, CHROME_PATH 확인" if "browser" in step else "Gradle 실행 환경과 결과 파일 확인"
            print(advice, type(exc).__name__, file=sys.stderr)
            codes.append(2)
            missing.append(step.get("browser","결과 파일"))
    state = verdict(any(codes),cases,missing)
    if state == "PASS" and info["unmapped"]:
        state = "PARTIAL"
    report = dict(info, status=state, commit=git("rev-parse","HEAD").strip(), cases=cases,
                  baseline_updated=args.update_baseline and state == "PASS",
                  elapsed_ms=round((time.monotonic()-start)*1000), missing=missing, failed_tasks=failed,
                  passed=list(cases.values()).count("PASS"), failed=list(cases.values()).count("FAIL"),
                  skipped=list(cases.values()).count("SKIP"))
    write_report(out, report)
    print(state, "통과",report["passed"],"실패",report["failed"],"건너뜀",report["skipped"],
          "누락",len(missing),"미연결 조건",len(info["unmapped"]),out/"summary.json")
    return 0 if state == "PASS" else (1 if state == "FAIL" else 2)
