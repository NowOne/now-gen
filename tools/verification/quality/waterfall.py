"""Hyper-Waterfall 단계에서 도메인별 검사를 실행하고 원본과 판정을 함께 보관한다."""
import argparse
import hashlib
import json
import os
import shutil
import impact
import checks
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import dashboard
import domains
import results
from report_paths import combined_report
import gate
import metrics
import observe
from collect_am import ROOT, environment, native, save, timestamp
from verification_report import validate_report

OUTPUT = results.OUTPUT
PILOT = ROOT / "aiworks/report/2026_12/task_m4_267/observation.json"
LEVELS = {"baseline": "full", "quick": "quick", "gate": "gate", "full1": "full", "full2": "full"}
CODES = {"PASS": 0, "KNOWN": 0, "FAIL": 1, "BLOCKED": 2}


def affects_am(path):
    return "now-am" in domains.affected([path])


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf-8").strip()


def changes(base):
    tracked = git("diff", "--no-renames", "--name-only", "-z", base, "--")
    new = git("ls-files", "-z", "--others", "--exclude-standard")
    return {path for paths in (tracked, new) for path in paths.split("\0") if path}


def ui_risk(base, paths, planned=()):
    ui = [p for p in paths if p.startswith("ui/") and p.endswith((".ts", ".tsx", ".js", ".mjs", ".jsx"))]
    if not ui:
        return False
    if any(path in planned for path in ui):
        return True
    if git("ls-files", "--others", "--exclude-standard", "--", "ui/"):
        return True
    patch = git("diff", "--no-ext-diff", "--no-textconv", "-U0", base, "--", "ui/")
    return "Binary files " in patch or impact.ui_risk(ui, patch)


def candidate():
    # 후보는 주관자가 준비한다. 사용자 인덱스나 미추적 파일을 자동 추가하지 않는다.
    if git("diff", "--name-only", "-z") or git("ls-files", "--others", "--exclude-standard", "-z"):
        raise ValueError("인덱스와 작업 파일 불일치 또는 미추적 파일 존재")
    return dict(commit=git("rev-parse", "HEAD"), tree=git("write-tree"))


def level(report, name):
    if name == "baseline" and (report.get("risk") == "MEDIUM" or report.get("gate_baseline")):
        return "gate"
    return LEVELS[name]


def commands(phase, selected, risk, gate_baseline=False):
    if gate_baseline and (risk != "HIGH" or phase != "baseline"):
        raise ValueError("Gate 기준선 선택은 HIGH 전용입니다")
    domain = domains.parameter(selected)
    if phase == "baseline":
        return {"baseline": ["qualityGate" if risk == "MEDIUM" or gate_baseline else "qualityFull", domain]}
    tasks = {"gate": ["qualityGate", domain]}
    if set(selected) - {"now-am"}:
        tasks["boundaries"] = ["qualityArchitecture", domain]
    if "now-am" in selected:
        tasks["architecture"] = [observe.JPA + ":test", "--tests", "com.nowone.am.architecture.AmArchitectureTest"]
    return tasks


def measure(phase, options, report):
    runs = report.setdefault("runs", {})
    risk = report.get("risk", "HIGH")
    if phase == "final":
        if risk != "MEDIUM":
            observe.full_runs(report, options, repeat=risk == "CRITICAL" or report.get("repeat", False), boundaries=False)
        return
    selected = report.get("domains", ["now-am"])
    for name, args in commands(phase, selected, risk, report.get("gate_baseline", False)).items():
        modules = list(domains.bindings(selected, level(report, name))) if name in LEVELS else []
        runs[name] = observe.execute(name, args, modules, options)
        if name == "gate" and risk == "MEDIUM" and report.get("repeat"):
            runs["gate2"] = observe.execute(name, args, modules, options)


def compare(run, baseline, modules, quick=False, excluded=None):
    """비교 대상에 한해 기존과 같은 사례·상태·원인만 별도 분류한다."""
    cases = run["cases"]
    if not cases or run["status"] not in ("PASS", "FAIL") or run["modules"].keys() != cases.keys():
        return "BLOCKED"
    if not set(cases.values()) <= {"PASS", "FAIL", "SKIP"}:
        return "BLOCKED"
    failed = {key for key in cases if cases[key] == "FAIL"}
    if (run["failures"].keys() != failed or run["exit_code"] != int(bool(failed))
            or (run["status"] == "FAIL") != bool(failed)):
        return "BLOCKED"
    expected_tasks = {run["modules"][key] + ":qualitySample" for key in failed}
    if set(run["failed_tasks"]) != expected_tasks:
        return "BLOCKED"
    if baseline:
        for key, module in baseline["modules"].items():
            if excluded and key.split("/")[0].split("$")[0] in excluded.get(module, ()):
                continue
            if module in modules and run["modules"].get(key) != module:
                return "FAIL"
    verdict = "PASS"
    for key, state in cases.items():
        if state == "PASS":
            continue
        if (not baseline or quick or modules == gate.QUICK or baseline["cases"].get(key) != state
                or baseline["failures"].get(key) != run["failures"].get(key)):
            return "FAIL"
        verdict = "KNOWN"
    return verdict


def stage_verdict(report, baseline, stage):
    # 마지막 단계의 Gate·경계 원본을 다시 판정한다. 새 실행으로 복제하지 않는다.
    if not stage or stage["phase"] != "stage" or stage.get("risk", "HIGH") != report.get("risk", "HIGH"):
        return "BLOCKED"
    for key in ("domains", "base", "baseline", "environment", "options", "before"):
        if key not in report or stage.get(key) != report[key]:
            return "BLOCKED"
    if stage.get("inputs") != report.get("inputs"):
        return "BLOCKED"
    if stage.get("repeat", False) != report.get("repeat", False):
        return "BLOCKED"
    if stage["after"] != report["before"]:
        return "BLOCKED"
    for name, args in commands("stage", report["domains"], report.get("risk", "HIGH")).items():
        if stage["runs"].get(name, {}).get("command") != args + report["options"]:
            return "BLOCKED"
    prior = assess(stage, baseline)
    if prior not in ("PASS", "KNOWN") or prior != stage["status"]:
        return "BLOCKED"
    return prior


def assess(report, baseline, stage=None):
    runs = report["runs"]
    selected = report.get("domains", ["now-am"])
    pilot = metrics.read_run(PILOT)["runs"] if "now-am" in selected else None
    risk = report.get("risk", "HIGH")
    prior = "PASS"
    if report["phase"] == "final":
        prior = stage_verdict(report, baseline, stage)
        if prior == "BLOCKED":
            return prior
        if risk == "MEDIUM":
            return prior if not runs else "BLOCKED"
    required = {"stage": {"gate"}, "baseline": {"baseline"}, "final": {"full1"}}
    if report.get("repeat") and risk == "MEDIUM" and report["phase"] == "stage":
        if not {"gate", "gate2"} <= runs.keys():
            return "BLOCKED"
        impact.confirm_repeat(runs["gate"], runs["gate2"])
        required["stage"].add("gate2")
    if risk == "CRITICAL" or (risk == "HIGH" and report.get("repeat")):
        required["final"].add("full2")
    if pilot:
        required["stage"].add("architecture")
        required["final"].add("contracts")
    if set(selected) - {"now-am"}:
        required["stage"].add("boundaries")
        required["final"].add("probes")
    if runs.keys() != required[report["phase"]]:
        return "BLOCKED"
    if report["phase"] == "baseline":
        # 시범 결과는 비교 허용 후보의 상한이다. 새 실패를 기준선으로 등록하지 않는다.
        baseline = runs["baseline"]
        history = pilot["full1"]["cases"] if pilot else {}
        if level(report, "baseline") == "gate" and history:
            classes = set().union(*domains.bindings(selected, "gate").values())
            history = {k: v for k, v in history.items() if k.split("/")[0].split("$")[0] in classes}
        for key, state in history.items():
            if key not in baseline["cases"] or baseline["cases"][key] not in ("PASS", state):
                return "FAIL"
        if any(state != "PASS" and key not in history
               for key, state in baseline["cases"].items()):
            return "FAIL"
    if report["phase"] == "final":
        if report["python"] or report["trend"] in ("MISSING", "UNSTABLE"):
            return "BLOCKED"
        if (risk == "CRITICAL" or report.get("repeat")) and (
                report["trend"] == "SINGLE" or any(runs["full1"].get(k) != runs["full2"].get(k)
                                                   for k in ("cases", "modules", "command", "failures"))):
            return "BLOCKED"
    for name, item in runs.items():
        scope = domains.bindings(selected, level(report, name)) if name in LEVELS else {}
        if scope:
            actual = item.get("modules", {})
            if set(actual.values()) != set(scope):
                return "BLOCKED"
            for module, expected in scope.items():
                seen = {case.split("/")[0].split("$")[0] for case, label in actual.items() if label == module}
                if not expected <= seen:
                    return "BLOCKED"
        # Gate에 포함된 Quick 필수 사례는 기존 실패 허용 대상이 아니다.
        if name in ("gate", "full1", "full2"):
            quick = domains.bindings(selected, "quick")
            for case, state in item["cases"].items():
                cls = case.split("/")[0].split("$")[0]
                if cls in quick.get(actual.get(case), ()) and state != "PASS":
                    return "FAIL"
        if name == "boundaries":
            expected = {"quality.DomainArchitectureTest/" + d: domains.ARCHITECTURE_MODULE for d in selected}
            if item["modules"] != expected:
                return "BLOCKED"
        if name in ("contracts", "probes"):
            expected = {"now-am"} if name == "contracts" else set(selected) - {"now-am"}
            if set(item.get("measurements", {})) != expected:
                return "BLOCKED"
            for domain in expected:
                probe = domains.REGISTRY[domain]["probe"]
                if not any(case.startswith(probe["test"] + "/") and module == probe["module"]
                           for case, module in item["modules"].items()):
                    return "BLOCKED"
        # Full 기준선과 Gate가 같은 application 모듈을 사용해도 Full 전용 클래스는 비교하지 않는다.
        excluded = {}
        if scope and level(report, name) != "full":
            excluded = {module: tests - scope.get(module, set())
                        for module, tests in domains.bindings(selected, "full").items()}
        item["comparison"] = compare(item, baseline if scope else None, list(scope), name == "quick", excluded)
        if name in ("architecture", "contracts"):
            expected = {k for k in pilot["contracts"]["cases"]
                        if (name == "architecture") == (".AmArchitectureTest/" in k)}
            if not expected <= item["cases"].keys():
                return "FAIL"
    return max([prior] + [item["comparison"] for item in runs.values()],
               key=("PASS", "KNOWN", "FAIL", "BLOCKED").index)


def metric(report, name, item, folder):
    """기존 metrics v1 입력으로 변환한다. 누락된 실행은 0건으로 기록한다."""
    run_id = folder.name + "-" + name
    identity = dict(run_id=run_id, commit=report["commit"], tree=report["tree"])
    directory = folder / run_id
    directory.mkdir()
    modules = set(item["modules"].values())
    selected = report.get("domains", ["now-am"])
    if name in LEVELS and "domains" in report:
        modules.update(domains.bindings(selected, level(report, name)))
    if name == "probes":
        modules.update(domains.REGISTRY[d]["probe"]["module"] for d in selected if d != "now-am")
    required, checks = {}, []
    for module in sorted(modules or {":" + selected[0]}):
        key = name + module.replace(":", ".")
        required[key] = module
        cases = {case: state for case, state in item["cases"].items() if item["modules"].get(case) == module}
        values = list(cases.values())
        if not values or item["status"] == "MISSING":
            checks.append(dict(id=key, status="NOT_RUN"))
            continue
        counts = dict(total=len(values), passed=values.count("PASS"), failed=values.count("FAIL"),
                      skipped=values.count("SKIP"), errors=0)
        failed = any(task.startswith(module + ":") for task in item["failed_tasks"])
        code = item["exit_code"] if failed or "FAIL" in values or not item["failed_tasks"] else 0
        file = key + ".json"
        failures = {case: cause for case, cause in item["failures"].items() if case in cases}
        save(directory / file, dict(identity, module=module, cases=cases, failures=failures,
                                    started=item["started"], exit_code=code, command=item.get("command", [])))
        checks.append(dict(id=key, status="EXECUTED", counts=counts, exit_code=code,
                           evidence=dict(identity, path=run_id + "/" + file)))
    kind = {"quick": "quick", "full1": "full", "full2": "full", "baseline": "full"}.get(name, "standard")
    if name == "baseline" and level(report, name) == "gate":
        kind = "standard"
    data = dict(identity, version=1, kind=kind, environment=report["environment"],
                started_at=item["started"], finished_at=timestamp(time.time_ns()),
                required=required, checks=checks)
    metrics.validate(data)
    save(folder / (name + ".json"), data)


def refresh(root, folder, report, verify=()):
    paths = [p for p in root.glob("*/*.json") if p.name != "evidence.json"]
    title = f"Hyper-Waterfall · {report.get('risk', 'HIGH')} · {report['phase']} · {report['status']} · {report['tree'][:12]}"
    if report.get("reused_from"):
        title += " · 기존 검사 원본 재사용"
    if report.get("stage"):
        title += " · 단계 근거 " + report["stage"]
    if report["status"] == "KNOWN":
        title += " · 기존 실패 또는 생략 유지"
    if not report.get("totals"):
        title += " · " + ", ".join(report.get("domains", ["now-am"]))
    dashboard.render(root / "index.html", paths, verifications=verify,
                     workflow=(title, folder / "evidence.json"))


def publish(root, report):
    folder = results.phase_folder(root, report["phase"])
    save(folder / "evidence.json", report)
    if "reused_from" not in report:
        for name, item in report["runs"].items():
            metric(report, name, item, folder)
    refresh(root, folder, report)
    records = [metrics.read_run(p) for p in sorted(root.glob("*/evidence.json"))]
    summary = impact.statistics(records)
    previous = root / "statistics.json"
    if previous.exists():
        summary["stage_reused"] = metrics.read_run(previous).get("stage_reused", 0)
        summary["reused"] += summary["stage_reused"]
        summary["reuse_rate"] = summary["reused"] / max(1, summary["executed"] + summary["reused"])
    summary["known"] = sorted(known_cases(report))
    summary["history"] = [
        dict(phase=r["phase"], tree=r.get("tree"), status=r["status"], known=sorted(known_cases(r)),
             origin=r.get("reused_from"), **impact.statistics([r])) for r in records
    ]
    (root / "statistics.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    return folder


def latest(root, phase):
    key = (root / (phase + ".txt")).read_text(encoding="ascii")
    if not re.fullmatch(rf"{results.DATE}_{results.TIME}_{phase}(?:_[0-9]+)?|[0-9a-f]{{32}}", key):
        raise ValueError(f"{phase} 실행 근거가 없거나 갱신 중입니다")
    record = metrics.read_run(root / key / "evidence.json")
    if record["phase"] != phase:
        raise ValueError("단계와 실행 근거 불일치")
    return key, record


def check_stage(root, base, baseline, tree):
    key, stage = latest(root, "stage")
    if (stage["status"] not in ("KNOWN", "PASS") or stage["base"] != base
            or stage["baseline"] != baseline):
        raise ValueError("같은 기준의 단계 검사가 필요합니다")
    delta = git("diff", "--no-renames", "--name-only", "-z", stage["tree"], tree, "--")
    for path in delta.rstrip("\0").split("\0"):
        if path and not re.fullmatch(r"aiworks/(working/\d{4}_\d{2}/task_m\d+_\d+_(stage\d+|verify)"
                                     r"|todos/\d{4}_\d{2}/todo_\d{8})\.md", path):
            raise ValueError("단계 검사 이후 후보가 변경되었습니다")
    return key


def validate_verification(path, final):
    validate_report(path.read_text(encoding="utf-8"), None, final["commit"], final["tree"])


def task_tier(risk, tier=None):
    if risk not in ("MEDIUM", "HIGH", "CRITICAL"):
        raise ValueError("검사 위험도 확인 필요")
    if tier is None:
        return "STANDARD" if risk == "MEDIUM" else "FULL"
    if ((risk == "MEDIUM" and tier in ("STANDARD", "LIGHT"))
            or (risk in ("HIGH", "CRITICAL") and tier == "FULL")):
        return tier
    raise ValueError("위험도와 작업 규모 불일치")


def check_report(root, base, baseline, verify):
    key, final = latest(root, "final")
    expected = combined_report(git, base, final["tree"])
    tier = task_tier(final.get("risk", "HIGH"), final.get("tier"))
    if expected and tier == "LIGHT":
        raise ValueError("통합계획을 Light로 처리할 수 없습니다")
    required = tier != "LIGHT" or final.get("require_verify") or (root / "require-verify").exists()
    if len(verify) > 1 or (required and not verify):
        raise ValueError("통합 최종 결과보고서 한 건이 필요합니다")
    allowed = set()
    for path in verify:
        relative = path.resolve().relative_to(ROOT).as_posix()
        if expected:
            if relative != expected:
                raise ValueError("통합 시작 문서와 최종 결과보고서 불일치")
        elif tier == "LIGHT":
            if not re.fullmatch(r"aiworks/report/\d{4}_\d{2}/task_m\d+_\d+_report\.md", relative):
                raise ValueError("Light 결과보고서 경로 확인 필요")
        elif not re.fullmatch(r"aiworks/working/\d{4}_\d{2}/task_m\d+_\d+_verify\.md", relative):
            raise ValueError("독립 검증 보고서 경로 확인 필요")
        validate_verification(path, final)
        allowed.add(relative)
    if (final["commit"] != git("rev-parse", "HEAD") or final["base"] != base
            or final["baseline"] != baseline or changes(final["tree"]) - allowed):
        raise ValueError("최종 검사 대상이 변경되었습니다")
    return root / key, final


def workflow_folder(base, selected, start, risk="HIGH"):
    # 자정이 지나도 같은 기준선에 연결하고 중단된 재시도에서 과거 PASS로 돌아가지 않는다.
    identity = dict(base=base, domains=selected)
    if risk != "HIGH":
        identity["risk"] = risk
    if start:
        root = results.run_folder("hyper-waterfall", selected, output=OUTPUT)
        save(root / "session.json", identity)
        return root
    for path in sorted(OUTPUT.glob("*/hyper-waterfall/*/session.json"), reverse=True):
        if path.resolve() == path and metrics.read_run(path) == identity:
            return path.parent
    raise ValueError("같은 기준 커밋과 검사 범위로 수집한 기준선이 없습니다")


def checked_baseline(first, report):
    runs = first["runs"]
    expected = commands("baseline", report["domains"], report["risk"], first.get("gate_baseline", False))["baseline"]
    if (first["commit"] != report["base"] or first["phase"] != "baseline"
            or any(first[k] != report[k] for k in ("base", "environment", "domains"))
            or first.get("risk", "HIGH") != report["risk"] or first["before"] != first["after"]
            or first["status"] not in ("KNOWN", "PASS") or assess(first, None) != first["status"]
            or runs["baseline"]["command"] != expected + report["options"]):
        raise ValueError("기준선 대상·환경·명령·판정 불일치")
    return runs["baseline"]


def file_digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def input_digest(path):
    if path == Path("auto"):
        home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
        return impact.auto_digest(ROOT, home)
    files = metrics.read_run(path)
    if not isinstance(files, dict) or files.keys() != {"dependencies", "data", "environment", "artifacts"}:
        raise ValueError("외부 입력 목록 누락")
    digest = hashlib.sha256()
    for category, names in sorted(files.items()):
        if not isinstance(names, list) or not names or not all(isinstance(n, str) and n for n in names):
            raise ValueError("검사 입력 파일 누락")
        for name in sorted(names):
            source = path.parent / name
            if not source.is_file():
                raise ValueError("검사 입력 파일 확인 필요")
            digest.update(f"{category}\0{name}\0{file_digest(source)}".encode())
    return digest.hexdigest()


def seal_baseline(root, path):
    save(root / "baseline-source.json", {"key": path.parent.name, "digest": file_digest(path)})


def integration_sources(root):
    sources = {}
    for phase in ("baseline", "stage", "final"):
        key, record = latest(root, phase)
        sources[phase] = [key, file_digest(root / key / "evidence.json")]
    return sources


def seal_integration(root, report):
    path = root / "integration-source.json"
    receipt = {"report": report, "sources": integration_sources(root)}
    if path.exists() and metrics.read_run(path) == receipt:
        return
    temporary = root / "integration-source.tmp"
    if temporary.exists():
        raise ValueError("통합 원본 기록 중단 확인 필요")
    save(temporary, receipt)
    temporary.replace(path)


def integrated_gate(root, current):
    # report에서 독립 판정과 실행 원본을 대조한 뒤에만 만드는 기록이다.
    receipt = metrics.read_run(root / "integration-source.json")
    if receipt["sources"] != integration_sources(root):
        raise ValueError("검증 후 원본 변경")
    _, final = latest(root, "final")
    key, stage = latest(root, "stage")
    if (current["risk"] != "MEDIUM" or not current.get("inputs") or final["stage"] != key
            or final["baseline"] != receipt["sources"]["baseline"][0]
            or not (final["status"] == stage["status"] == "PASS")
            or stage["tree"] != final["tree"] or current["before"] != stage["after"]
            or any(stage.get(k) != current[k] for k in ("risk", "domains", "environment", "inputs", "before", "options"))):
        raise ValueError("통합 Gate의 입력 또는 판정 불일치")
    report = receipt["report"]
    if (not re.fullmatch(r"aiworks/(report/\d{4}_\d{2}/task_m\d+_\d+_report"
                         r"|working/\d{4}_\d{2}/task_m\d+_\d+_verify)\.md", report)
            or git("merge-base", final["commit"], current["base"]) != final["commit"]
            or git("diff", "--no-renames", "--name-only", "-z", final["tree"], current["tree"], "--").rstrip("\0") != report):
        raise ValueError("검증한 결과 기록 외의 통합 변경")
    validate_verification(ROOT / report, final)
    return stage["runs"]["gate"]


def reuse_baseline(root, current):
    if (root / "integration-source.json").is_file():
        return integrated_gate(root, current)
    key, first = latest(root, "baseline")
    seal = metrics.read_run(root / "baseline-source.json")
    if seal != {"key": key, "digest": file_digest(root / key / "evidence.json")}:
        raise ValueError("원본 기준선 변경")
    if (current["risk"] == "CRITICAL" or not current.get("inputs") or first["status"] != "PASS"
            or "reused_from" in first or first.get("gate_baseline", False) != current.get("gate_baseline", False)
            or any(first.get(k) != current[k] for k in ("inputs", "before", "tree", "commit", "options"))):
        raise ValueError("기준선 입력 또는 실행 이력 불일치")
    return checked_baseline(first, current)


def known_cases(report):
    return {case for run in report["runs"].values() if run.get("comparison") == "KNOWN"
            for case, status in run["cases"].items() if status != "PASS"}


def isolated_baseline(base):
    # 실행기 버전도 기준 커밋으로 고정한다. 원본 작업 트리에는 결과만 복사한다.
    with impact.isolated(ROOT, base) as checkout:
        args = [a for a in sys.argv[1:] if a != "--isolated"]
        for i, arg in enumerate(args):
            if arg == "--base":
                args[i + 1] = base
            elif arg.startswith("--base="):
                args[i] = "--base=" + base
        env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        result = subprocess.run([sys.executable, "-B", "tools/verification/quality/waterfall.py", *args],
                                cwd=checkout, env=env)
        output = checkout / "aiworks/quiality"
        sessions = list(output.glob("*/hyper-waterfall/*/session.json"))
        if len(sessions) != 1:
            raise ValueError("격리 기준선 세션 확인 필요")
        source = sessions[0].parent
        target = OUTPUT / source.relative_to(output)
        shutil.copytree(source, target)
        print("격리 기준선", target)
        return result.returncode


def retry_origin(root, previous, current, baseline, proof_path):
    receipt = metrics.read_run(root / "retry-source.json")
    if receipt != previous["receipt"]:
        raise ValueError("이전 회차 실행 원본 변경")
    stage_key, old = previous["stage"]
    final_key, final = previous["final"]
    if (not old.get("java_sources") or old["java_sources"] != current.get("java_sources")
            or final.get("inputs") != current.get("inputs") or not final.get("inputs")
            or final["stage"] != stage_key or final["tree"] != old["tree"] or final["status"] != "PASS"
            or old.get("repeat") or current.get("repeat") or old.get("ui_repeat")
            or current.get("ui_repeat") or "reused_from" in final
            or git("merge-base", final["commit"], current["commit"]) != final["commit"]
            or assess(final, baseline, old) != "PASS"):
        raise ValueError("이전 누적 판정 또는 반복 위험 확인 필요")
    delta = git("diff", "--no-renames", "--name-only", "-z", old["tree"], current["tree"], "--")
    proof = metrics.read_run(proof_path)
    impact.check_retry(old, current, set(delta.rstrip("\0").split("\0")), proof)
    current.update(runs=old["runs"], reused_from=stage_key, retry_final=final_key,
                   retry_digest=file_digest(root / final_key / "evidence.json"))


def ui_logs(proof_path, tree):
    proof = metrics.read_run(proof_path)
    if (proof["tree"] != tree or any(proof["checks"][k] != "PASS" for k in impact.UI_CHECKS)
            or any(v != "PASS" for v in proof["checks"].values())):
        raise ValueError("UI 교정 대상 또는 필수 검사 실패")
    logs = {}
    for check in impact.UI_CHECKS:
        path = proof_path.parent / proof["logs"][check]
        if not path.is_file() or path.suffix != ".json":
            raise ValueError("UI 재검사 실행 원본 누락")
        checks.verify(path, check, tree)
        logs[check] = file_digest(path)
    return logs


def reuse_final(root, stage, report):
    key = stage["retry_final"]
    if not re.fullmatch(rf"{results.DATE}_{results.TIME}_final(?:_[0-9]+)?|[0-9a-f]{{32}}", key):
        raise ValueError("이전 FINAL 경로 오류")
    path = root / key / "evidence.json"
    if file_digest(path) != stage["retry_digest"]:
        raise ValueError("이전 FINAL 원본 변경")
    old = metrics.read_run(path)
    for field in ("runs", "trend", "totals", "python"):
        if field in old:
            report[field] = old[field]
    report["reused_from"] = key


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("phase", choices=("scope", "baseline", "stage", "final", "report"))
    parser.add_argument("--base", required=True, help="작업 분기 시 고정한 기준 커밋")
    scope = parser.add_mutually_exclusive_group()
    scope.add_argument("--domain", help="도메인 이름, 쉼표로 연결한 목록 또는 all")
    scope.add_argument("--am", action="store_true", help="계획 또는 호출자 영향으로 AM 검사 지정")
    parser.add_argument("--require-verify", action="store_true", help="Light 독립 검증 요청을 baseline 또는 report에서 등록")
    parser.add_argument("--tier", choices=("LIGHT", "STANDARD", "FULL"), help="기준선 수집 시 작업 규모 고정")
    parser.add_argument("--inputs", type=Path, help="재사용용 의존성·환경·데이터·산출물 파일 목록")
    parser.add_argument("--reuse-baseline", type=Path, help="다른 작업의 검사 세션 폴더")
    parser.add_argument("--reuse-stage", action="store_true", help="동일 후보의 최신 단계 PASS 원본 대조")
    parser.add_argument("--risk", choices=("LOW", "MEDIUM", "HIGH", "CRITICAL"), required=True)
    parser.add_argument("--since", help="scope에서 직전 검증 커밋 이후의 영향도만 조회")
    parser.add_argument("--gate-baseline", action="store_true", help="HIGH 기준선을 Gate로 제한")
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--verify", type=Path, action="append", default=[])
    parser.add_argument("--isolated", action="store_true", help="기준 커밋 전용 임시 복제본에서 측정")
    parser.add_argument("--retry-ui", type=Path, help="UI 교정 후 실제 재검사 근거 JSON")
    parser.add_argument("--repeat", action="store_true", help="불안정 위험이 있는 단계 검사")
    parser.add_argument("--known-issues", type=Path, help="기존 실패 관리 JSON")
    parser.add_argument("--impact", action="store_true", help="scope에서 변경 유형과 반복 위험 출력")
    parser.add_argument("--planned", action="append", default=[], metavar="PATH",
                        help="예상 변경 파일을 실제 변경과 함께 조회합니다. 파일마다 반복합니다.")
    args = parser.parse_args()
    if args.risk == "LOW" and args.phase != "scope":
        parser.error("LOW는 scope로 영향만 조회하고 변경 대상을 직접 검사합니다")
    if args.planned and args.phase != "scope":
        parser.error("--planned는 scope 전용입니다")
    if args.isolated and args.phase != "baseline":
        parser.error("--isolated는 baseline 전용입니다")
    if args.impact and args.phase != "scope":
        parser.error("--impact는 scope 전용입니다")
    if (args.retry_ui or args.repeat) and (args.phase != "stage" or args.reuse_stage):
        parser.error("--retry-ui와 --repeat는 새 stage 전용입니다")
    if args.inputs == Path("auto") and not args.offline:
        parser.error("자동 입력은 --offline 검사 전용입니다")
    if args.require_verify and not (args.phase == "report" or
                                    (args.phase == "baseline" and args.tier == "LIGHT")):
        parser.error("--require-verify는 LIGHT baseline 또는 report 전용입니다")
    if args.tier and args.phase != "baseline":
        parser.error("--tier는 baseline에서 고정합니다")
    if args.reuse_baseline and (args.phase != "baseline" or not args.inputs or args.risk == "CRITICAL"):
        parser.error("기준선 재사용에는 MEDIUM/HIGH baseline과 --inputs가 필요합니다")
    if args.inputs and args.phase not in ("baseline", "stage", "final"):
        parser.error("--inputs는 baseline, stage, final 전용입니다")
    if args.reuse_stage and args.phase != "stage":
        parser.error("--reuse-stage는 stage에서만 사용합니다")
    if args.verify and args.phase != "report":
        parser.error("--verify는 report에서만 사용합니다")
    base = git("rev-parse", "--verify", "--end-of-options", args.base + "^{commit}")
    if args.isolated:
        if not (args.domain or args.am) or args.inputs not in (None, Path("auto")) or args.reuse_baseline:
            parser.error("격리 수집은 범위를 지정하고 외부 원본 없이 실행하세요")
        return isolated_baseline(base)
    if args.gate_baseline and (args.risk != "HIGH" or args.phase != "baseline"):
        parser.error("--gate-baseline은 HIGH baseline에서만 사용합니다")
    start = base
    if args.since:
        if args.phase != "scope":
            parser.error("--since는 중간 영향 조회에만 사용합니다")
        start = git("rev-parse", "--verify", "--end-of-options", args.since + "^{commit}")
        if git("merge-base", base, start) != base or git("merge-base", start, "HEAD") != start:
            raise ValueError("직전 검사 커밋이 작업 이력에 없습니다")
    changed = changes(start)
    planned = impact.planned_paths(args.planned)
    if planned:
        unplanned = changed - planned
        changed.update(planned)
    related = domains.affected(changed)
    selected = domains.select("now-am" if args.am else args.domain, related)
    if args.impact:
        summary = dict(types=sorted({impact.kind(p) for p in changed}), domains=selected,
                       repeat=impact.unstable(changed), ui_repeat=ui_risk(start, changed, planned),
                       ui_only=impact.ui_only(changed))
        if planned:
            summary.update(planned=sorted(planned), unplanned=sorted(unplanned))
        print(json.dumps(summary))
        return 0
    if not selected:
        if args.phase == "report":
            raise ValueError("도메인 없는 report는 판정할 수 없습니다. 해당 기술의 필수 검증을 확인하세요")
        print("NOT_APPLICABLE · 도메인 범위 밖. 해당 작업의 필수 검사를 별도 수행하세요.")
        return 0
    if args.phase == "scope":
        print(",".join(selected))
        return 0
    if args.phase == "report":
        root = workflow_folder(base, selected, False, args.risk)
        baseline, first = latest(root, "baseline")
        if args.require_verify:
            if task_tier(args.risk, first.get("tier")) != "LIGHT":
                raise ValueError("--require-verify는 LIGHT 기준선에서만 추가할 수 있습니다")
            # 보고가 보류되거나 다시 실행돼도 이 세션에서 추가한 요청을 유지한다.
            (root / "require-verify").touch()
        path, final = check_report(root, base, baseline, args.verify)
        if (task_tier(args.risk, final.get("tier")) != task_tier(args.risk, first.get("tier"))
                or final.get("require_verify", False) != first.get("require_verify", False)):
            raise ValueError("기준선과 최종 작업 규모 불일치")
        if final.get("domains") != selected or final.get("risk", "HIGH") != args.risk:
            raise ValueError("최종 검사 도메인 불일치")
        key, stage = latest(root, "stage")
        if (key != final["stage"] or check_stage(root, base, baseline, final["tree"]) != key
                or final["status"] not in ("PASS", "KNOWN")
                or assess(final, checked_baseline(first, final), stage) != final["status"]):
            raise ValueError("검사 원본 누락 또는 판정 불일치")
        if stage.get("retry_final") and final.get("reused_from") != stage["retry_final"]:
            raise ValueError("교정 검사 원본 불일치")
        if stage.get("ui_proof") and ui_logs(Path(stage["ui_proof"]), final["tree"]) != stage["ui_logs"]:
            raise ValueError("UI 교정 근거 변경")
        unresolved = known_cases(stage) | known_cases(final)
        if unresolved or args.known_issues:
            tracker = metrics.read_run(args.known_issues) if args.known_issues else {}
            impact.validate_known(unresolved, tracker)
            (root / "known-issues.json").write_text(json.dumps(tracker, ensure_ascii=False, indent=2), encoding="utf-8")
        refresh(root, path, final, args.verify)
        if (args.risk == "MEDIUM" and args.verify and stage.get("inputs") and "reused_from" not in stage
                and final["status"] == stage["status"] == first["status"] == "PASS"):
            seal_integration(root, args.verify[0].resolve().relative_to(ROOT).as_posix())
        print(root / "index.html")
        return CODES[final["status"]]

    current = candidate()
    if args.phase == "baseline":
        if current["commit"] != base or (args.reuse_baseline and changed) or related or any(
                p.startswith(("platform/", "components/", "adapters/", "solutions/", "tools/", "ui/", "gradle/")) or p.endswith(".gradle") for p in changed):
            raise ValueError("도메인 변경 전 최초 기준 커밋에서 기준선을 수집하세요")
    root = workflow_folder(base, selected, args.phase == "baseline", args.risk)
    if args.phase != "baseline" and (not (root / "baseline.txt").is_file() or git("merge-base", base, "HEAD") != base):
        raise ValueError("최초 기준선이 없거나 현재 작업과 일치하지 않습니다")
    # 재시도 중단 시 과거의 성공을 현재 결과로 재사용하지 않는다.
    root.mkdir(parents=True, exist_ok=True)
    previous = {}
    if args.retry_ui:
        try:
            previous = {phase: latest(root, phase) for phase in ("stage", "final")}
            previous["receipt"] = integration_sources(root)
        except (OSError, ValueError, KeyError, TypeError):
            previous = {}
            print("이전 실행 원본 없음, 누적 검사 실행")
    phases = ("baseline", "stage", "final")
    for name in phases[phases.index(args.phase):]:
        if args.reuse_stage and name == "stage":
            continue
        (root / (name + ".txt")).write_text("PENDING", encoding="ascii")
    report = dict(current, domains=selected, risk=args.risk, options=observe.options_for(args.offline),
                  base=base, phase=args.phase, status="BLOCKED", runs={})
    report["tier"] = task_tier(args.risk, args.tier)
    report["require_verify"] = args.require_verify
    if args.gate_baseline:
        report["gate_baseline"] = True
    report["environment"] = environment(subprocess.check_output(native(["./gradlew", "--version"]),
                                                               cwd=ROOT, text=True, errors="replace"))
    baseline = stage = None
    if args.phase != "baseline":
        report["baseline"], first = latest(root, "baseline")
        report["tier"] = task_tier(args.risk, first.get("tier"))
        report["require_verify"] = first.get("require_verify", False)
        baseline = checked_baseline(first, report)
        if args.phase == "final" or args.reuse_stage:
            report["stage"] = check_stage(root, base, report["baseline"], current["tree"])
            key, stage = latest(root, "stage")
            if key != report["stage"]:
                raise ValueError("단계 근거 변경")
    if args.phase == "stage":
        report["ui_repeat"] = ui_risk(base, changed)
        report["repeat"] = args.repeat or impact.unstable(changed)
    elif args.phase == "final":
        report["repeat"] = stage.get("repeat", False)
    report["before"] = gate.sources()
    if args.phase == "final" and stage.get("auto_inputs"):
        if not args.offline:
            raise ValueError("자동 입력의 최종 대조도 --offline이 필요합니다")
        args.inputs = Path("auto")
    if args.inputs:
        report["inputs"] = input_digest(args.inputs)
        report["auto_inputs"] = args.inputs == Path("auto")
        if args.phase == "stage":
            report["java_sources"] = gate.sources(exclude_js=True)
    if args.reuse_stage:
        if stage.get("inputs") != report.get("inputs"):
            raise ValueError("단계 입력 증거 불일치")
        if stage_verdict(report, baseline, stage) != "PASS" or candidate() != current:
            raise ValueError("단계 원본 재사용 불가. stage를 새로 실행하세요")
        summary = root / "statistics.json"
        if summary.exists():
            stats = metrics.read_run(summary)
            stats["reused"] += len(stage["runs"])
            stats["reuse_rate"] = stats["reused"] / (stats["executed"] + stats["reused"])
            stats["stage_reused"] = stats.get("stage_reused", 0) + len(stage["runs"])
            summary.write_text(json.dumps(stats, indent=2), encoding="utf-8")
        print("PASS · 재사용", root / key / "evidence.json")
        return 0
    try:
        if args.retry_ui:
            report["ui_proof"] = str(args.retry_ui.resolve())
            report["ui_logs"] = ui_logs(args.retry_ui, current["tree"])
        if args.retry_ui and previous:
            try:
                retry_origin(root, previous, report, baseline, args.retry_ui)
            except (OSError, ValueError, KeyError, TypeError, subprocess.CalledProcessError) as error:
                print("UI 교정 근거 부족, 누적 검사 실행", error)
        if args.phase == "final" and stage.get("ui_proof"):
            if ui_logs(Path(stage["ui_proof"]), current["tree"]) != stage["ui_logs"]:
                raise ValueError("UI 근거 변경")
        if args.phase == "final" and stage.get("retry_final"):
            if stage["inputs"] != report.get("inputs"):
                raise ValueError("교정 검사의 외부 입력 불일치")
            reuse_final(root, stage, report)
        if args.reuse_baseline:
            try:
                report["runs"]["baseline"] = reuse_baseline(args.reuse_baseline, report)
            except (OSError, ValueError, KeyError, TypeError, subprocess.CalledProcessError) as error:
                print("기준선 재사용 불가, 새로 실행합니다.", error)
            else:
                report["reused_from"] = str(args.reuse_baseline.resolve())
                print("기준선 원본 재사용", report["reused_from"])
        if "reused_from" not in report:
            measure(args.phase, report["options"], report)
        if args.inputs and report["inputs"] != input_digest(args.inputs):
            raise ValueError("검사 중 외부 입력 변경")
        report["after"] = gate.sources()
        if current != candidate() or report["before"] != report["after"]:
            raise ValueError("검사 도중 후보가 변경되었습니다")
        report["status"] = assess(report, baseline, stage)
    finally:
        folder = publish(root, report)
        print(report["status"], folder / "evidence.json", root / "index.html", sep="\n")
    if args.phase == "baseline" and report["status"] == "PASS" and args.inputs and "reused_from" not in report:
        seal_baseline(root, folder / "evidence.json")
    (root / (args.phase + ".txt")).write_text(folder.name, encoding="ascii")
    if args.phase == "final" and report["status"] == "PASS" and report.get("inputs") and not report.get("reused_from"):
        (root / "retry-source.json").write_text(json.dumps(integration_sources(root)), encoding="utf-8")
    return CODES[report["status"]]


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, KeyError, TypeError, subprocess.CalledProcessError, ET.ParseError) as error:
        print("BLOCKED", error, file=sys.stderr)
        sys.exit(2)
