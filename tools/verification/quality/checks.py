"""도메인 외 검사 원본, 시간 및 제한된 로컬 재사용."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import time
import sys
import xml.etree.ElementTree as ET

import impact
import metrics
from collect_am import ROOT, native, save

ADMIN = ":now-admin-mvc-server"
KINDS = (*impact.UI_CHECKS, "jar", "vitest")


def digest(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def validate(kind, text):
    text = re.sub(r"\x1b\[[0-9;?]*[A-Za-z]", "", text)
    # 성공한 사례명과 pnpm의 의존성 해석 생략은 테스트 실패가 아니다.
    verdict = "\n".join(line for line in text.splitlines() if not (
        re.match(r"^\s*✓ src/.* > .+ \d+(?:\.\d+)?ms\s*$", line)
        or line.strip() == "Lockfile is up to date, resolution step is skipped"))
    if re.search(r"(?im)^\s*(?:[×✗❯]|fail(?:ed|ure)?\b|error\b|assertionerror|build failed)|"
                 r"\b(?:fail|failed|failures?|skip(?:ped)?|aborted|pending|todo|timeout|exceptions?)\b|"
                 r"(?<![\w.])0[ \t]+(?:tests?|cases?|passed|executed|checks?|scenarios?)\b|\b[1-9]\d* errors?\b|\bnot ok\b|\b(?:status|success)\W+false\b", verdict):
        raise ValueError("검사 실패 또는 생략")
    if kind in ("vitest", "unit"):
        matches = re.findall(r"(?m)^\s*Tests\s+([1-9]\d*) passed \((\d+)\)\s*$", text)
        if (len(matches) == 1 and matches[0][0] == matches[0][1]
                and re.search(r"(?m)^\s*RUN\s+v\d+", text)
                and re.search(r"(?m)^\s*Duration\s+[\d.]+m?s\b", text)):
            return int(matches[0][0])
    elif kind == "jar":
        if (re.search(r"(?m)^BUILD SUCCESSFUL in ", text) and
                re.search(rf"(?m)^> Task {ADMIN}:test\s*$", text) and
                re.search(rf"(?m)^> Task {ADMIN}:bootJar(?: UP-TO-DATE)?\s*$", text)):
            return 1
    elif kind == "build":
        if (re.search(r"(?m)^✓ built in ", text) and re.search(r"✓ [1-9][\d,]* modules? transformed", text)):
            return 1
        if (re.search(r"(?m)^BUILD SUCCESSFUL in ", text)
                and re.search(r"(?m)^> Task (?:[:\w.-]+:|:)(?:bootJar|jar|buildNowJs\w+)\s*$", text)
                and re.search(r"\b[1-9]\d* executed\b", text)):
            return 1
    elif kind in impact.UI_CHECKS and text.strip().splitlines()[-1:] == ["PASS"]:
        counts = re.findall(r"(?m)^\s*([1-9]\d*) passed\s*$", text)
        if len(counts) == 1:
            return int(counts[0])
        if kind == "browser":
            widgets = re.findall(r"\{ created: ([1-9]\d*), disposed: (\d+) \}", text)
            if len(widgets) == 1 and widgets[0][0] == widgets[0][1]:
                return int(widgets[0][0])
    raise ValueError(f"{kind} 성공 근거 누락")


def verify(path, kind, tree):
    record = metrics.read_run(path)
    log = path.with_suffix(".log")
    if path.name != "run.json" or latest(path.parent.parent, kind) != path:
        raise ValueError("최신 실행 원본이 아닙니다")
    if (record["kind"] != kind or record["tree"] != tree or record["status"] != "PASS"
            or not isinstance(record["command"], list) or record["exit_code"] != 0 or not record["command"] or record.get("origin")
            or record["sha256"] != digest(log)
            or validate(kind, log.read_text(encoding="utf8")) != record["count"]):
        raise ValueError(f"{kind} 실행 근거 불일치")
    return record


def jar_command(method, variant, reuse):
    if method != "packagedViteSampleUsesExistingDepartmentQueries":
        raise ValueError("JAR 테스트 메서드 확인 필요")
    command = ["./gradlew", "--offline", "--console=plain", "--no-configuration-cache",
               "-I", "tools/verification/quality/jar-check.gradle", ADMIN + ":bootJar"]
    if not reuse:
        command.append("--rerun")
    command.extend([ADMIN + ":test", "--tests", "*NowJsViteJarTest." + method, "--rerun"])
    if variant == "sample":
        command.append("-PnowJsVite=true")
    elif variant not in ("admin", "files", "base"):
        raise ValueError("지원하지 않는 JAR 검사 구성")
    return native(command)


def jar_result(jar, method):
    folder = ROOT / "solutions/admin/build/test-results/test"
    files = list(folder.glob("TEST-*NowJsViteJarTest.xml"))
    if len(files) != 1 or not jar.is_file():
        raise ValueError("JAR 또는 XML 결과 누락")
    tests = ET.parse(files[0]).findall("testcase")
    if (len(tests) != 1 or tests[0].get("name") not in (method+"(Path)", method+"()", method+"(java.nio.file.Path)")
            or any(tests[0].find(tag) is not None for tag in ("failure", "error", "skipped"))):
        raise ValueError("JAR 필수 검사 누락")
    return digest(jar)


def summarize(folder):
    rows = [metrics.read_run(p) for p in sorted(folder.glob("*/run.json"))]
    totals = {}
    for row in rows:
        item = totals.setdefault(row["kind"], dict(executed=0, reused=0, elapsed_ms=0, failed=0, jar_hits=0))
        item["reused" if row.get("origin") else "executed"] += 1
        item["elapsed_ms"] += row["elapsed_ms"]
        item["failed"] += row["status"] != "PASS"
        item["jar_hits"] += row.get("jar_hit", False)
    (folder / "statistics.json").write_text(json.dumps(totals, indent=2), encoding="utf8")
    return rows


def latest(folder, kind):
    dirs = sorted(folder.glob(f"*-{kind}"))
    return dirs[-1] / "run.json" if dirs else None


def proof(folder, tree):
    logs = {}
    for kind in impact.UI_CHECKS:
        path = latest(folder, kind)
        if not path:
            raise ValueError(f"{kind} 검사 누락")
        verify(path, kind, tree)
        logs[kind] = path.relative_to(folder).as_posix()
    result = folder / "proof.json"
    result.write_text(json.dumps(dict(tree=tree, checks=dict.fromkeys(logs, "PASS"), logs=logs)), encoding="utf8")
    print(result)


def main():
    import regression
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("folder", type=Path)
    parser.add_argument("kind", choices=(*KINDS, "proof"))
    parser.add_argument("--inputs", type=Path)
    parser.add_argument("--risk", choices=("MEDIUM", "HIGH"))
    parser.add_argument("--reuse", action="store_true")
    parser.add_argument("--cwd", type=Path, default=ROOT)
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--variant", choices=("admin", "files", "base", "sample"), default="admin")
    parser.add_argument("--method", default="packagedViteSampleUsesExistingDepartmentQueries")
    parser.add_argument("--base")
    argv = sys.argv[1:]
    cut = argv.index("--") if "--" in argv else len(argv)
    args = parser.parse_args(argv[:cut])
    command = argv[cut+1:]
    kind, folder = args.kind, args.folder.resolve()
    cwd = args.cwd.resolve()
    if not cwd.is_relative_to(ROOT) or (kind == "jar" and cwd != ROOT):
        parser.error("검사 작업 폴더를 확인하세요")
    candidate = regression.candidate()
    if kind == "proof":
        return proof(folder, candidate["tree"])
    if args.reuse and (kind not in ("vitest", "jar") or not args.inputs or not args.base
                       or not args.risk or os.getenv("CI")):
        parser.error("재사용에는 로컬 자체 vitest 또는 jar, 위험도, 명시 입력 목록과 기준 커밋이 필요합니다")
    if args.inputs == Path("auto"):
        parser.error("외부 입력은 명시 목록으로 지정하세요")
    env = os.environ.copy()
    jar = args.jar.resolve() if args.jar else None
    if kind == "jar":
        if not jar or command:
            parser.error("jar는 --jar와 선택 사항인 --variant로 실행하세요")
        env["NOWJS_TEST_JAR"] = str(jar)
        env["NOWJS_TEST_VARIANT"] = args.variant
        command = jar_command(args.method, args.variant, False)
    elif not command or jar:
        parser.error("-- 뒤에 실행할 명령을 지정하세요")
    inputs = regression.input_digest(args.inputs) if args.inputs else None
    identity = dict(**candidate, kind=kind, cwd=str(cwd), command=command, inputs=inputs,
                    environment=hashlib.sha256(json.dumps(dict(sorted(env.items()))).encode()).hexdigest())
    source = latest(folder, kind)
    reuse = False
    if args.reuse:
        base = regression.git("rev-parse", "--verify", "--end-of-options", args.base + "^{commit}")
        identity.update(base=base, risk=args.risk)
        paths = regression.changes(base)
        if regression.git("merge-base", base, "HEAD") != base:
            raise ValueError("기준 커밋 불일치")
        if source and not impact.unstable(paths) and not regression.ui_risk(base, paths):
            try:
                prior = verify(source, kind, candidate["tree"])
                reuse = (prior["identity"] == identity and prior["inputs"] == inputs
                         and (prior["command"] == command if not jar else prior["artifact"] == digest(jar)))
            except (OSError, KeyError, TypeError, ValueError):
                pass
    run = folder / f"{time.time_ns()}-{kind}"
    run.mkdir(parents=True)
    path = run / "run.json"
    record = dict(identity=identity, **identity, status="BLOCKED", elapsed_ms=0)
    if reuse and not jar and regression.candidate() == candidate and regression.input_digest(args.inputs) == inputs:
        save(path, dict(record, status="PASS", origin=str(source), count=prior["count"]))
        summarize(folder)
        print("PASS · 재사용", source)
        return
    if jar:
        env["NOWJS_TEST_EVIDENCE"] = str(run)
        record["command"] = command = jar_command(args.method, args.variant, reuse)
    start = time.monotonic_ns()
    try:
        log = path.with_suffix(".log")
        with log.open("xb") as output:
            record["exit_code"] = subprocess.run(command, cwd=cwd, env=env, stdout=output,
                                                  stderr=subprocess.STDOUT).returncode
        record["sha256"] = digest(log)
        if record["exit_code"]:
            raise ValueError(f"검사 실패 {log}")
        text = log.read_text(encoding="utf8")
        record["count"] = validate(kind, text)
        if jar:
            record["artifact"] = jar_result(jar, args.method)
            record["jar_hit"] = ADMIN + ":bootJar UP-TO-DATE" in text
            if record["jar_hit"] and (not reuse or prior["artifact"] != record["artifact"]):
                raise ValueError("JAR 원본 불일치")
        if regression.candidate() != candidate or (args.inputs and inputs != regression.input_digest(args.inputs)):
            raise ValueError("검사 도중 입력 변경")
        record["status"] = "PASS"
    finally:
        record["elapsed_ms"] = (time.monotonic_ns() - start) // 1000000
        save(path, record)
        summarize(folder)
        print(record["status"], path)


if __name__ == "__main__":
    main()
