"""변경 경로에 맞춰 저장소의 Python 도구와 문서를 검사한다."""
import argparse
import os
from pathlib import Path
import re
import subprocess
import sys

from worktree import tool_env

ROOT = Path(__file__).resolve().parents[2]
DISCOVER = ("-m", "unittest", "discover", "-s")
CHECKS = {
    "selector": (*DISCOVER, "tools/verification", "-p", "test_check_workflow.py"),
    "runner": (*DISCOVER, "tools/verification/test", "-p", "test_*.py"),
    "instructions": ("tools/verification/test_instructions.py",),
    "contracts": (*DISCOVER, "tools/verification", "-p", "test_docs_contracts.py"),
    "docs": ("tools/verification/check-docs.py",),
    "quality": (*DISCOVER, "tools/verification/quality"),
    "reports": (*DISCOVER, "tools/verification", "-p", "test_report*.py"),
}


def changes(base):
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf-8")

    commit = git("rev-parse", "--verify", "--end-of-options", base + "^{commit}").strip()
    # 인덱스의 삭제·이동과 작업 폴더의 되돌린 파일·미추적 파일까지 합친다.
    staged = git("diff", "--cached", "--no-renames", "--name-only", "-z", commit, "--")
    local = git("ls-files", "--modified", "--others", "--exclude-standard", "-z")
    return {p for p in (staged + local).split("\0") if p}


POLICY_PATHS = (".agents/", ".opencode/", "aiworks/agents/", "aiworks/manual/", "aiworks/coding-agent/",
                "aiworks/prompt/")


def select(paths):
    checks = set()
    for path in paths:
        if re.fullmatch(r"tools/verification/(?:test_)?report[^/]*\.py", path):
            checks.add("reports")
        elif path in ("gradle/modules.json", "settings.gradle"):
            # 모듈 선언은 품질 표본, 테스트 XML 경로, 문서 계약과 보고서가 공유한다.
            checks.update(("runner", "contracts", "docs", "quality", "reports"))
        elif path.startswith(("database/", "ui/catalog/", "ui/runtime/test/fixtures/a2ui/")):
            checks.update(("contracts", "docs", "quality", "runner"))
        elif path.startswith("tools/verification/quality/") or path == "gradle/quality-domains.json":
            # 보고서가 품질 실행기의 판정 함수와 도메인 목록을 사용한다.
            checks.update(("quality", "reports"))
        elif path.startswith("tools/verification/contracts/") or path in ("tools/verification/check-docs.py", "tools/verification/docs_contracts.py", "tools/verification/test_docs_contracts.py"):
            checks.update(("contracts", "docs"))
        elif path in ("tools/verification/test_instructions.py", "tools/verification/docs-requirements.txt"):
            checks.update(("instructions", "contracts", "docs"))
        elif path in ("project-test", "tools/verification/test/conditions.json", "tools/verification/test/requirements.json", "tools/verification/test/project_test.py", "tools/verification/test/test_runner.py",
                       "tools/verification/test/test_worktree.py", ".gitattributes"):
            checks.add("runner")
        elif path.startswith("tools/verification/"):
            checks.update(CHECKS)
        elif Path(path).name == "AGENTS.md" or path.startswith(POLICY_PATHS):
            checks.update(("instructions", "docs"))
        elif path.startswith("docs/") or path == "README.md":
            checks.add("docs")
    return [name for name in CHECKS if name in checks]


def run(name):
    env = tool_env(ROOT, dict(os.environ, PYTHONIOENCODING="utf-8"))
    if name != "docs":
        for key in ("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE", "GIT_COMMON_DIR"):
            env.pop(key, None)
    result = subprocess.run([sys.executable, "-B", *CHECKS[name]], cwd=ROOT, env=env,
                            capture_output=True, encoding="utf-8", errors="replace")
    print(result.stdout, end="", flush=True)
    print(result.stderr, end="", flush=True)
    if result.returncode:
        return False
    if name == "docs":
        return bool(re.search(r"(?m)^pages=\d+ modules=[1-9]\d* graphql=[1-9]\d* .* errors=0$", result.stdout))
    if not re.search(r"(?m)^Ran [1-9]\d* tests? in .*\n\s*OK\s*\Z", result.stderr):
        print("검사 누락 또는 건너뜀을 확인하세요.", file=sys.stderr)
        return False
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--base", help="작업을 시작한 커밋")
    source.add_argument("--all", action="store_true", help="등록된 로컬 도구 검사 전체")
    parser.add_argument("--list", action="store_true", help="실행할 명령만 표시")
    parser.add_argument("--planned", action="append", default=[], metavar="PATH",
                        help="예상 변경 파일을 실제 변경과 함께 조회합니다. 파일마다 반복합니다.")
    args = parser.parse_args()
    if args.planned and (not args.list or args.all):
        parser.error("--planned는 --base와 --list 전용입니다")
    try:
        paths = changes(args.base) if args.base else set()
        if args.planned:
            from quality.impact import planned_paths
            paths.update(planned_paths(args.planned))
        selected = list(CHECKS) if args.all else select(paths)
        if not selected:
            print("NOT_APPLICABLE · 해당 로컬 도구 검사 없음. 도메인·UI 등 필수 검사를 별도로 확인하세요.")
            return 0
        failed = []
        for name in selected:
            print(f"[{name}] python -B " + " ".join(CHECKS[name]), flush=True)
            if not args.list and not run(name):
                failed.append(name)
        if failed:
            print("검사 실패 · " + ", ".join(failed), file=sys.stderr)
            return 1
        return 0
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(f"검사 대상을 확인할 수 없습니다. {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
