"""측정과 독립적으로 승인·검증 후보를 대조한다. 기존 R4 연결도 지원한다."""
import hashlib
import json
from pathlib import Path
import re
import subprocess

import report_evaluation
from quality.verification_report import validate_report


def git(*args):
    return subprocess.check_output(["git", *args], encoding="utf-8").strip()


def main_root():
    first = git("worktree", "list", "--porcelain", "-z").split("\0", 1)[0]
    return Path(first.removeprefix("worktree "))


def stored(folder, issues):
    legacy = main_root() / "aiworks/.scratch/r4-evidence.json"
    prior = json.loads(legacy.read_text(encoding="utf-8-sig")) if legacy.exists() else {}
    if not isinstance(prior, dict):
        raise ValueError("기존 품질 근거 JSON의 이슈 키를 확인하세요")
    result = {}
    for issue in issues:
        key = hashlib.sha256(issue.encode()).hexdigest()
        path = folder / (key + ".evidence.json")
        if issue in prior:
            result[issue] = prior[issue]
        if path.exists():
            proof = json.loads(path.read_text(encoding="utf-8"))
            if proof["issue"] != issue or (issue in prior and prior[issue] != proof["review"]):
                raise ValueError(f"{issue} 품질 근거 충돌. 원본을 대조하세요")
            result[issue] = proof["review"]
    return result


def approved_state(issue, observation):
    try:
        import yaml
    except ImportError as error:
        raise ValueError("문서 검사 환경의 PyYAML이 필요합니다") from error
    provider, project = issue.split(":", 1)
    project, number = project.rsplit("#", 1)
    name = f"aiworks/.scratch/workflow/state/task_{provider}_{number}.md"
    path = Path(git("rev-parse", "--show-toplevel")) / name
    if not path.exists():
        path = main_root() / name
    parts = path.read_text(encoding="utf-8-sig").split("---\n", 2)
    if len(parts) != 3 or parts[0]:
        raise ValueError("상태 파일 머리말을 확인하세요")
    try:
        state = yaml.safe_load(parts[1])
    except yaml.YAMLError as error:
        raise ValueError("상태 YAML을 확인하세요") from error
    if not isinstance(state, dict) or not all(isinstance(state.get(k), dict)
                                              for k in ("workflow", "approvals", "verification")):
        raise ValueError("승인·검증 상태가 없습니다")
    flow = state["workflow"]
    if (state["provider"], state["project"], str(state["issue"])) != (provider, project, number):
        raise ValueError("이슈와 승인 대상이 다릅니다")
    if observation is not None:
        if (state["risk"], flow["mode"]) != (observation["risk"], observation["mode"]):
            raise ValueError("측정과 승인 대상이 다릅니다")
    elif state["risk"] not in ("MEDIUM", "HIGH", "CRITICAL") or flow["mode"] not in ("INTERACTIVE", "BATCH"):
        raise ValueError("독립 검증 대상과 실행 모드를 확인하세요")
    if (flow["state"] not in ("FINAL_APPROVED", "MERGED", "ISSUE_CLOSED") or flow["hold"] != "NONE"
            or any(state["approvals"][k] != "APPROVED" for k in ("initial", "final_report"))):
        raise ValueError("최종 승인 완료 후 연결하세요")
    # 승인 뒤 통합·종료 기록으로 보고서가 다시 커밋되어도 승인 대상을 바꾸지 않는다.
    entries = re.findall(r"(?m)\bFINAL_APPROVED\b(.*)$", parts[2])
    target = re.match(r"[ \t]+([0-9a-f]{7,40})(?=[ \t,|]|$)", entries[-1]) if entries else None
    if not target:
        raise ValueError("상태 본문의 마지막 FINAL_APPROVED 뒤에 승인한 커밋 SHA가 필요합니다")
    return state, name, git("rev-parse", "--verify", target[1] + "^{commit}")


def verify_approval(issue, observation=None, approved=None):
    """품질 위반 유무를 추정하거나 측정 기록을 쓰지 않는다."""
    state, name, recorded = approved_state(issue, observation)
    if approved is not None and (not isinstance(approved, str) or not re.fullmatch("[0-9a-f]{7,40}", approved)
                                 or git("rev-parse", "--verify", approved + "^{commit}") != recorded):
        raise ValueError("상태 이력의 최종 승인 커밋과 다릅니다")
    approved = recorded
    v = state["verification"]
    head, tree, attempt = v["head_commit"], v["candidate_tree"], v["attempt"]
    if (v["result"] != "PASS" or v["scope"] != "FINAL" or not str(v["verifier"] or "").strip()
            or type(attempt) is not int or attempt < 1 or v["verified_commit"] != head
            or not isinstance(head, str) or not re.fullmatch("[0-9a-f]{40}", head)
            or git("rev-parse", head + "^{tree}") != tree):
        raise ValueError("검증한 커밋·트리와 독립 PASS를 확인하세요")
    path = v["report"]
    expected = f'task_{state["milestone"]}_{state["issue"]}_report.md'
    if (not re.fullmatch(r"aiworks/report/\d{4}_\d{2}/task_m\d+_\d+_report\.md", str(path))
            or Path(path).name != expected):
        raise ValueError("이슈 보고서와 승인 대상 커밋을 확인하세요")
    git("merge-base", "--is-ancestor", head, approved)
    git("merge-base", "--is-ancestor", approved, "HEAD")
    if git("diff", "--name-only", head, approved) != path:
        raise ValueError("검증 후 승인 대상까지 보고서 외 변경이 있습니다")
    if git("status", "--porcelain", "--", path):
        raise ValueError("커밋되지 않은 보고서 변경을 확인하세요")
    for commit in (approved, "HEAD"):
        validate_report(git("show", f"{commit}:{path}"), attempt, head, tree)
    return dict(approval=f"{name} · {path} @ {approved}", kind="independent",
                verification=f"{path} {attempt}회차 FINAL {head} · {tree}", approved_commit=approved)


def review(row, approved, problems):
    result = verify_approval(row["issue"], row, approved)
    result["problems"] = problems or []
    if report_evaluation.quality(row, result) == "근거 대기":
        raise ValueError("자체 검사는 수동 근거를 연결하세요")
    return result


def check(row, proof):
    verdict = report_evaluation.quality(row, proof)
    if verdict != "확인":
        raise ValueError(f'{row["issue"]} 품질 {verdict}')
    if "approved_commit" in proof and review(row, proof["approved_commit"], []) != proof:
        raise ValueError("연결 후 근거가 변경되었습니다")
    return proof
