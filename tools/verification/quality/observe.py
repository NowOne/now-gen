"""CI와 로컬에서 같은 관찰을 실행한다. 표준 출력과 원시 예외는 게시하지 않는다."""

import argparse
import hashlib
import os
import re
import json
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import domains
import results
import gate
from collect_am import APPLICATION, ROOT, environment, module_path, native, timestamp

JPA = ":now-am-persistence-jpa"


def trend(first, second):
    if not first or not second:
        return "MISSING"
    if first != second:
        return "UNSTABLE"
    if "FAIL" in first:
        return "FAIL"
    return "SKIPPED" if "SKIP" in first else "PASS"


def tests(module, task, start, failures):
    cases = {}
    folder = ROOT / module_path(module) / "build/test-results" / task
    for xml in sorted(folder.glob("TEST-*.xml")):
        if xml.is_symlink() or xml.stat().st_mtime_ns < start:
            continue
        for case in ET.parse(xml).findall("testcase"):
            key = case.attrib["classname"] + "/" + case.attrib["name"]
            if key in cases:
                raise ValueError("중복 사례")
            problem = case.find("failure")
            if problem is None:
                problem = case.find("error")
            if problem is not None:
                # 원문과 경로를 공개하지 않고 같은 사례의 원인 변경을 구분한다.
                cause = problem.get("type", "") + "\n" + problem.get("message", "")
                failures[key] = hashlib.sha256(cause.encode()).hexdigest()
                cases[key] = "FAIL"
            else:
                cases[key] = "SKIP" if case.find("skipped") is not None else "PASS"
    return cases


def measurement(probe, start):
    folder = ROOT / module_path(probe["module"]) / "build/reports"
    coverage = folder / "jacoco/sampleCoverage/sampleCoverage.xml"
    pit = folder / "pit/mutations.xml"
    if not all(p.is_file() and not p.is_symlink() and p.stat().st_mtime_ns >= start for p in (coverage, pit)):
        return None
    root = ET.parse(coverage)
    names = {c.get("name", "").replace("/", ".") for c in root.findall(".//class")}
    counters = [c.attrib for c in root.findall("counter")]
    mutations = ET.parse(pit).findall("mutation")
    if (names != {probe["target"]} or not mutations or
            not any(c["type"] == "LINE" and int(c["covered"]) > 0 for c in counters)
            or any(m.findtext("mutatedClass") != probe["target"] for m in mutations)):
        return None
    return dict(coverage=counters, mutations=[m.attrib["status"] for m in mutations])


def execute(name, args, modules, options):
    start = time.time_ns()
    command = native(["./gradlew", *args, *options])
    completed = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, cwd=ROOT)
    log = completed.stdout.decode("utf-8", errors="replace")
    code = completed.returncode
    status = (gate.classify(code, log, modules) if modules and name != "probes"
              else ("ERROR" if code else "PASS"))
    result = dict(status=status, exit_code=code, started=timestamp(start),
                  elapsed_ms=(time.time_ns() - start) // 1000000, cases={}, modules={}, failures={},
                  failed_tasks=re.findall(r"(?m)^> Task (\S+) FAILED\s*$", log), command=args + options)
    targets = [(m, "qualitySample") for m in modules] or [(JPA, "test"), (APPLICATION, "accessSample")]
    if name == "architecture":
        targets = [(JPA, "test")]
    if name == "boundaries":
        targets = [(domains.ARCHITECTURE_MODULE, "qualityArchitecture")]
    if name == "probes":
        targets = [(m, "domainProbe") for m in modules]
    for module, task in targets:
        cases = tests(module, task, start, result["failures"])
        if cases.keys() & result["cases"].keys():
            raise ValueError("모듈 간 사례 중복")
        result["modules"].update(dict.fromkeys(cases, module))
        result["cases"].update(cases)
        if not cases:
            result["status"] = "MISSING"
    if name == "architecture" and not any(".AmArchitectureTest/" in key for key in result["cases"]):
        result["status"] = "MISSING"
    if name == "boundaries":
        actual = {case.split("/", 1)[-1] for case in result["cases"]}
        if actual != set(domains.parse(args[1].split("=")[1])):
            result["status"] = "MISSING"
    if name in ("contracts", "probes"):
        selected = ["now-am"] if name == "contracts" else domains.parse(args[1].split("=")[1])
        result["measurements"] = {}
        for domain in selected:
            probe = domains.REGISTRY[domain]["probe"]
            if not any(key.startswith(probe["test"] + "/") for key in result["cases"]):
                result["status"] = "MISSING"
            evidence = measurement(probe, start)
            if not evidence:
                result["status"] = "MISSING"
            else:
                result["measurements"][domain] = evidence
                if name == "contracts":
                    result.update(evidence)
    if name == "contracts":
        required_tests = ["DirectGrantContractTest", "DefaultAmAccessCheckerTest"]
        if JPA + ":test" in args and "com.nowone.am.architecture.AmArchitectureTest" in args:
            required_tests.append("AmArchitectureTest")
        for required in required_tests:
            if not any("." + required + "/" in key for key in result["cases"]):
                result["status"] = "MISSING"
    print(name, result["status"], code, result["elapsed_ms"], flush=True)
    if code:
        print("\n".join(line for line in log.splitlines() if line.startswith("> Task ") and "FAILED" in line))
    return result


def options_for(offline):
    options = ["--console=plain", "--continue", "--max-workers=4", "--no-build-cache",
               "-x", ":now-cm-webui:minifyJS"]
    return options + (["--offline"] if offline else [])


def python_tests():
    # 테스트용 임시 저장소는 검증 중인 후보의 인덱스를 상속하지 않는다.
    env = os.environ.copy()
    env.pop("GIT_INDEX_FILE", None)
    return subprocess.call([sys.executable, "-B", "-m", "unittest", "discover", "-s", "tools/verification/quality"],
                           cwd=ROOT, env=env)


def full_runs(report, options, *, repeat=True, boundaries=True):
    runs = report["runs"]
    report["python"] = python_tests()
    selected = report.get("domains", ["now-am"])
    names = ("full1", "full2") if repeat else ("full1",)
    for name in names:
        runs[name] = execute(name, ["qualityFull", domains.parameter(selected)],
                             list(domains.bindings(selected, "full")), options)
    report["totals"] = domains.totals(selected, runs[names[-1]])
    if repeat:
        a, b = (runs[n]["cases"] for n in names)
        keys = sorted(set(a) | set(b))
        report["trend"] = trend([a.get(k) for k in keys], [b.get(k) for k in keys])
    else:
        report["trend"] = "SINGLE"
    if "now-am" in selected:
        extra = [JPA + ":test"]
        if boundaries:
            extra.extend(["--tests", "com.nowone.am.architecture.AmArchitectureTest"])
        extra.extend(["--tests", "com.nowone.am.persistence.jpa.DirectGrantContractTest", JPA + ":spotlessCheck",
                      APPLICATION + ":sampleCoverage", "--rerun", APPLICATION + ":sampleMutation"])
        runs["contracts"] = execute("contracts", extra, [], options)
    others = [d for d in selected if d != "now-am"]
    if others:
        if boundaries:
            runs["boundaries"] = execute("boundaries", ["qualityArchitecture", domains.parameter(selected)], [], options)
        modules = [domains.REGISTRY[d]["probe"]["module"] for d in others]
        runs["probes"] = execute("probes", ["qualityMeasurements", domains.parameter(others)], modules, options)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--domain", default="now-am", type=domains.parse)
    args = parser.parse_args()
    options = options_for(args.offline)
    directory = results.run_folder("observation", args.domain)
    report = dict(commit=subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip(),
                  domains=args.domain, runs={}, trend="MISSING", status="HOLD")
    runs = report["runs"]
    try:
        report["environment"] = environment(subprocess.check_output(native(["./gradlew", "--version"]),
                                                                   text=True, errors="replace"))
        report["before"] = gate.sources()
        full_runs(report, options)
        report["after"] = gate.sources()
        ok = (not report["python"] and report["before"] == report["after"] and report["trend"] == "PASS"
              and all(r["status"] == "PASS" and set(r["cases"].values()) == {"PASS"} for r in runs.values()))
        report["status"] = "PASS" if ok else "FAIL"
        return 0 if ok else 1
    finally:
        (directory / "evidence.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
        lines = [f"## {', '.join(args.domain)} 판정 {report['status']} · 반복 결과 {report['trend']}", report["commit"], "",
                 "|검사|판정|실행 ms|성공|실패|생략|", "|---|---|---:|---:|---:|---:|"]
        for name in runs:
            r = runs.get(name, {})
            values = list(r.get("cases", {}).values())
            lines.append(f"|{name}|{r.get('status','MISSING')}|{r.get('elapsed_ms','-')}|"
                         f"{values.count('PASS')}|{values.count('FAIL')}|{values.count('SKIP')}|")
        lines.extend(["", "공유 테스트는 해당 도메인마다 표시하며 전체 실행은 한 번만 집계합니다.", "",
                      "|도메인|성공|실패|생략|", "|---|---:|---:|---:|"])
        for domain, counts in report.get("totals", {}).items():
            lines.append(f"|{domain}|{counts['PASS']}|{counts['FAIL']}|{counts['SKIP']}|")
        summary = "\n".join(lines) + "\n"
        (directory / "summary.md").write_text(summary, encoding="utf-8")
        print(directory / "summary.md")
        print("\n".join(lines))


if __name__ == "__main__":
    raise SystemExit(main())
