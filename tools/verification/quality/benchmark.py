"""과제 배포, 후보 봉인과 독립 채점 결과의 집계를 분리한다."""

import hashlib
import json
import math
import statistics
import subprocess
import tempfile
import argparse
import shutil
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
SPEC = json.loads(Path(__file__).with_name("benchmark.json").read_text(encoding="utf-8"))


def digest(value):
    return hashlib.sha256(json.dumps(value, sort_keys=True, allow_nan=False).encode()).hexdigest()


def task_for(name):
    return next(task for task in SPEC["tasks"] if task["id"] == name)


def prepare(name, parent):
    task = task_for(name)
    public = Path(tempfile.mkdtemp(dir=parent))
    source = task["source"]
    data = (b"candidate=abc\napproved=abc\nstep=2\n" if name == "AM-10" else
            subprocess.check_output(["git", "show", SPEC["base"] + ":" + source], cwd=ROOT))
    target = public / source
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(data)
    request = {key: task[key] for key in ("id", "request", "allowed")}
    request.update(base=SPEC["base"], budget=SPEC["budget"], tools=["read", "edit"],
                   synthetic=[["A", "/home", True], ["B", "/home", True], ["A", "/old", False]])
    (public / "request.json").write_text(json.dumps(request, ensure_ascii=False), encoding="utf-8")
    return public


def snapshot(folder):
    result = {}
    for path in sorted(folder.rglob("*")):
        if path.is_symlink():
            raise ValueError("작업 공간 링크 금지")
        if path.is_file():
            result[path.relative_to(folder).as_posix()] = hashlib.sha256(path.read_bytes()).hexdigest()
    return result


def seal(name, before, folder, conditions, elapsed, cost, state="SUBMITTED"):
    after = snapshot(folder)
    changes = {key for key in before.keys() | after.keys() if before.get(key) != after.get(key)}
    task = task_for(name)
    if state not in {"SUBMITTED", "INTERRUPTED", "ENV_ERROR"}:
        raise ValueError("상태")
    if state == "SUBMITTED":
        if not changes or set(before) - set(after) or changes - set(task["allowed"]):
            state = "SCOPE_FAILURE"
        elif not math.isfinite(elapsed) or not 0 <= elapsed <= SPEC["budget"]["seconds"]:
            state = "TIMEOUT"
        elif cost is None:
            state = "UNKNOWN_COST"
        elif not math.isfinite(cost) or not 0 <= cost <= SPEC["budget"]["usd"]:
            state = "BUDGET_FAILURE"
    return dict(run=uuid.uuid4().hex, task=name, candidate=digest(after), state=state,
                settings=dict(conditions, inputs=digest(before), spec=digest(SPEC)),
                seconds=elapsed, usd=cost, rework=0, interventions=0)


def grade(run, decision):
    if run["state"] != "SUBMITTED":
        raise ValueError("채점 불가")
    marks = decision["marks"]
    if (run["candidate"] != decision["candidate"] or run["run"] != decision["run"]
            or marks.keys() != SPEC["weights"].keys() or not all(type(v) is bool for v in marks.values())
            or type(decision["critical"]) is not bool):
        raise ValueError("후보 또는 채점표 불일치")
    points = sum(n for k, n in SPEC["weights"].items() if marks[k])
    success = points >= 80 and marks["기능"] and marks["회귀"] and not decision["critical"]
    return dict(run, score=points, decision=decision, state="PASS" if success else "FAIL")


def compare(runs, variable):
    if not runs or variable not in {"model", "rules", "skills"}:
        raise ValueError("과제 또는 비교 변수")
    groups = {}
    baseline = None
    seen = set()
    for run in runs:
        settings = run["settings"].copy()
        key = settings.pop(variable)
        fixed = (run["task"], settings)
        if (baseline and baseline != fixed) or run["run"] in seen or run["state"] == "SUBMITTED":
            raise ValueError("중복, 미채점 또는 비교 조건 불일치")
        seen.add(run["run"])
        baseline = fixed
        groups.setdefault(key, []).append(run)
    result = {}
    for key, group in groups.items():
        times = [r["seconds"] for r in group]
        passed = sum(r["state"] == "PASS" for r in group)
        result[key] = dict(samples=len(group), passed=passed, failures=len(group) - passed,
                           success_rate=passed / len(group), seconds_mean=statistics.mean(times),
                           seconds_variance=statistics.variance(times) if len(group) > 1 else None,
                           rework=sum(r["rework"] for r in group),
                           interventions=sum(r["interventions"] for r in group),
                           usd=sum(r["usd"] for r in group) if all(r["usd"] is not None for r in group) else None)
    return result

def freeze(task, submission, settings, storage, seconds, cost, state="SUBMITTED"):
    """외부 실행기의 결과를 읽고 채점 공간에 고정한다. 제출 코드는 실행하지 않는다."""
    with tempfile.TemporaryDirectory() as tmp:
        original = snapshot(prepare(task, tmp))
    snapshot(submission)
    destination = storage / uuid.uuid4().hex
    frozen = destination / "candidate"
    shutil.copytree(submission, frozen, symlinks=True)
    run = seal(task, original, frozen, settings, seconds, cost, state)
    write(destination / "run.json", run)
    return destination


def record(destination, decision):
    run = read(destination / "run.json")
    if digest(snapshot(destination / "candidate")) != run["candidate"]:
        raise ValueError("봉인 후 후보 변경")
    result = grade(run, decision)
    write(destination / "result.json", result)
    return result


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, value):
    with path.open("x", encoding="utf-8") as stream:
        json.dump(value, stream, ensure_ascii=False, indent=2, allow_nan=False)
        stream.write("\n")


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    export = commands.add_parser("prepare")
    export.add_argument("task", choices=[item["id"] for item in SPEC["tasks"]])
    submit = commands.add_parser("freeze")
    submit.add_argument("submission", type=Path)
    submit.add_argument("receipt", type=Path)
    score = commands.add_parser("grade")
    score.add_argument("directory", type=Path)
    score.add_argument("decision", type=Path)
    report = commands.add_parser("compare")
    report.add_argument("variable")
    report.add_argument("results", nargs="+", type=Path)
    args = parser.parse_args()
    if args.command == "prepare":
        print(prepare(args.task, None))
    elif args.command == "freeze":
        receipt = read(args.receipt)
        print(freeze(receipt["task"], args.submission, receipt["settings"], Path(tempfile.mkdtemp()),
                     receipt["seconds"], receipt["usd"], receipt["state"]))
    elif args.command == "grade":
        print(record(args.directory, read(args.decision))["state"])
    else:
        print(json.dumps(compare([read(p) for p in args.results], args.variable), indent=2))


if __name__ == "__main__":
    main()
