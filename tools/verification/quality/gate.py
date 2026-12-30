"""로컬/CI에서 같은 Gradle 검증을 실행하고 매 시도의 근거를 분리한다."""

import argparse
import hashlib
import json
import os
import re
import subprocess
import time
from pathlib import Path

import domains
import results
from collect_am import MODULES, ADMIN, APPLICATION, ROOT, native, timestamp

SCOPES = {"quality" + level.title(): list(domains.bindings(["now-am"], level)) for level in domains.LEVELS}
QUICK, GATE = SCOPES["qualityQuick"], SCOPES["qualityGate"]


def classify(code, log, modules):
    if "MISSING:" in log or "No tests found for given includes" in log:
        return "MISSING"
    if code:
        return "FAIL" if re.search(r"\d+ tests? completed, [1-9]\d* failed|spotlessJavaCheck FAILED", log) else "ERROR"
    lines = set(log.splitlines())
    if not all(f"> Task {module}:qualitySample" in lines for module in modules):
        return "MISSING"
    return "PASS"


def sources(*, exclude_js=False):
    digest = hashlib.sha256()
    paths = [path for folder in MODULES.values() for path in (ROOT / folder / "src").rglob("*")]
    paths.extend((ROOT / folder / "build.gradle") for folder in MODULES.values())
    paths.extend(ROOT.glob("*.gradle"))
    paths.extend((ROOT / "tools/verification/quality").glob("*.py"))
    paths.extend((ROOT / "gradle/wrapper").glob("*"))
    paths.extend(ROOT / name for name in ("gradle.properties", "gradlew", "gradlew.bat"))
    paths.extend((ROOT / "gradle").rglob("*.gradle"))
    paths.extend((ROOT / "gradle").glob("*.json"))
    if not exclude_js:
        for folder in ("ui/runtime/src", "ui/runtime/test", "ui/catalog"):
            paths.extend((ROOT / folder).rglob("*"))
    for path in sorted(paths):
        if path.is_file():
            digest.update(path.relative_to(ROOT).as_posix().encode() + b"\0")
            digest.update(hashlib.sha256(path.read_bytes()).digest())
    return digest.hexdigest()


def compare_runs(local, ci):
    """같은 커밋에서도 변경한 입력·필수 검사·선택 사유를 구분한다."""
    for run, origin in ((local,"local"),(ci,"ci")):
        if (run.get("origin") != origin or run.get("status") != "PASS" or run.get("exit_code") != 0
                or not re.fullmatch(r"[a-f0-9]{40,64}",run.get("commit",""))
                or not re.fullmatch(r"[a-f0-9]{64}",run.get("before",""))
                or run["before"] != run.get("after") or not run.get("modules")
                or not run.get("domains") or not run.get("command") or not run.get("optional")
                or not all(isinstance(reason,str) and reason.strip() for reason in run["optional"].values())):
            raise ValueError(origin + " 실행 근거 또는 선택 검사 사유 확인 필요")
    for field in ("commit","before","command","domains","modules"):
        if local[field] != ci[field]:
            raise ValueError("로컬과 CI가 다른 항목 " + field)
    if set(local["optional"]) != set(ci["optional"]):
        raise ValueError("선택 검사 대상 불일치")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("scope", choices=SCOPES)
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--domain", default="now-am", type=domains.parse)
    parser.add_argument("--output", type=Path, help="실행별 하위 폴더를 만들 결과 디렉터리")
    parser.add_argument("--compare-with", type=Path, help="반대 실행 환경의 summary.json과 같은 폴더의 gradle.log")
    args = parser.parse_args()
    command = ["./gradlew", args.scope, domains.parameter(args.domain), "--console=plain", "--continue",
               "--max-workers=4", "-x", ":now-cm-webui:minifyJS"]
    if args.offline:
        command.append("--offline")
    folder = results.run_folder("gate", args.domain, "_" + args.scope, output=args.output)
    print(folder.relative_to(ROOT) if folder.is_relative_to(ROOT) else folder, flush=True)
    before = sources()
    start = time.time_ns()
    with (folder / "gradle.log").open("wb") as stream:
        try:
            code = subprocess.run(native(command), cwd=ROOT, stdout=stream, stderr=subprocess.STDOUT).returncode
        except OSError as exc:
            stream.write(str(exc).encode())
            code = -1
    end = time.time_ns()
    log = (folder / "gradle.log").read_text(encoding="utf-8", errors="replace")
    after = sources()
    modules = list(domains.bindings(args.domain, args.scope[7:].lower()))
    status = classify(code, log, modules) if before == after else "SOURCE_CHANGED"
    origin = "ci" if os.environ.get("CI","").lower() in ("1","true") else "local"
    optional = {
        "browser": "브라우저와 독립 JAR은 별도 환경에서 실행하며 도메인 표본에 포함되지 않음",
        "native": "관리자 Native Image는 1.0 이후 검증",
    }
    result = dict(
        origin=origin, optional=optional,
        log_sha256=hashlib.sha256((folder / "gradle.log").read_bytes()).hexdigest(),
        command=command, domains=args.domain, modules=modules, status=status, exit_code=code,
        commit=subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip(),
        started=timestamp(start), elapsed_ms=(end - start) // 1000000, before=before, after=after,
    )
    (folder / "summary.json").write_text(json.dumps(result, indent=2), encoding="utf-8")
    print(status, code, result["elapsed_ms"], "ms")
    if args.compare_with and status == "PASS":
        try:
            other = json.loads(args.compare_with.read_text(encoding="utf-8"))
            evidence = args.compare_with.with_name("gradle.log").read_bytes()
            if (hashlib.sha256(evidence).hexdigest() != other.get("log_sha256")
                    or classify(other["exit_code"], evidence.decode("utf-8",errors="replace"), modules) != "PASS"):
                raise ValueError("비교 실행 로그와 필수 검사 확인 필요")
            if origin == "local":
                compare_runs(result, other)
            else:
                compare_runs(other, result)
            print("동일 후보 검사 일치", result["commit"], len(modules))
        except (OSError, KeyError, TypeError, ValueError) as exc:
            print("비교 실패", exc)
            return 5
    return {"PASS": 0, "FAIL": 1, "ERROR": 2, "MISSING": 3, "SOURCE_CHANGED": 4}[status]


if __name__ == "__main__":
    raise SystemExit(main())
