"""같은 저장소의 기존 개발 도구를 찾고 Worktree별 빌드 출력을 보호한다."""
from contextlib import contextmanager
import argparse
import errno
import json
import os
from pathlib import Path
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[2]


def main_root(root):
    if not (root / ".git").is_file():
        return root
    result = subprocess.run(["git", "worktree", "list", "--porcelain", "-z"], cwd=root,
                            capture_output=True, encoding="utf-8")
    if result.returncode or not result.stdout.startswith("worktree "):
        return root
    return Path(result.stdout.split("\0", 1)[0].removeprefix("worktree "))


def tool_env(root, environ):
    """자식 프로세스에서만 사용자 지정 → 현재 트리 → 원본 트리 순으로 찾는다."""
    env = environ.copy()
    main = main_root(root)
    for key, relative in (("NODE_PATH", "build/a2ui-tools/node_modules"), ("PYTHONPATH", "build/docs-tools")):
        paths = list(filter(None, env.get(key, "").split(os.pathsep)))
        for folder in (root / relative, main / relative):
            if folder.is_dir() and str(folder) not in paths:
                paths.append(str(folder))
        if paths:
            env[key] = os.pathsep.join(paths)
    return env


def try_lock(handle):
    if os.name == "nt":
        import msvcrt
        handle.seek(0)
        msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
    else:
        import fcntl
        fcntl.flock(handle, fcntl.LOCK_EX | fcntl.LOCK_NB)


@contextmanager
def build_lock(root):
    """Gradle clean의 삭제 대상 밖에 둔다. 파일의 존재가 아닌 OS 잠금으로 소유권을 구분한다."""
    path = root / ".gradle" / "now-msa-output.lock"
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("a+b") as handle:
        notified = False
        while True:
            try:
                try_lock(handle)
                break
            except OSError as exc:
                if exc.errno not in (errno.EACCES, errno.EAGAIN, errno.EDEADLK):
                    raise
                if not notified:
                    print("같은 Worktree의 Gradle 실행과 결과 수집이 끝날 때까지 대기합니다.",
                          file=sys.stderr, flush=True)
                    notified = True
                time.sleep(0.25)
        yield


def ui_tasks(folder):
    """관리자 A2UI의 검사와 빌드 명령을 확인한다."""
    scripts = json.loads((folder / "package.json").read_text(encoding="utf-8"))["scripts"]
    # 관리자 A2UI 빌드는 저장소의 카탈로그와 타입을 직접 검사한다.
    if (scripts.get("test") == "vitest run --dir test"
            and scripts.get("test:templates") == "node --test ../../tools/verification/test/nowjs-templates.test.mjs"
            and scripts.get("catalog:check") == "node tools/verify.mjs"
            and scripts.get("build") == "pnpm run catalog:check && tsc --noEmit && vite build"):
        return ["test", "test:templates", "build"]
    raise ValueError("now-js 검사 및 빌드 구성 변경. package.json의 실행 범위를 확인하세요")


def ui(args):
    parser = argparse.ArgumentParser(prog="worktree.py ui")
    parser.add_argument("--plan", action="store_true", help="검사 목록만 표시")
    parser.add_argument("--install", action="store_true", help="오프라인 고정 의존성 설치 포함")
    options = parser.parse_args(args)
    folder = ROOT / "ui/runtime"
    tasks = ui_tasks(folder)
    commands = [["run", task] for task in tasks]
    if options.install:
        commands.insert(0, ["install", "--offline", "--frozen-lockfile", "--ignore-scripts"])
    if options.plan:
        for command in commands:
            print("pnpm", *command)
        return 0

    pnpm = ["cmd.exe", "/d", "/c", "pnpm"] if os.name == "nt" else ["pnpm"]
    env = tool_env(ROOT, os.environ)
    env["npm_config_offline"] = "true"
    for tool in (["node"], pnpm):
        version = subprocess.check_output([*tool, "--version"], cwd=folder, env=env, text=True).strip()
        if not version:
            raise ValueError(f"{tool[-1]} 버전을 확인할 수 없습니다. PATH를 확인하세요")
        print(f"{tool[-1]} {version}", flush=True)
    if not options.install and not (folder / "node_modules").is_dir():
        raise ValueError("패키지 준비가 필요합니다. 오프라인 캐시가 있으면 ui --install을 사용하세요")
    # 소비자 시험의 임시 패키지가 다른 드라이브의 pnpm 저장소를 선택하지 않도록 한다.
    tmp = ROOT / "build" / "worktree-tmp"
    tmp.mkdir(parents=True, exist_ok=True)
    env.update(TEMP=str(tmp), TMP=str(tmp), TMPDIR=str(tmp))
    with build_lock(ROOT):
        for command in commands:
            print("pnpm", *command, flush=True)
            status = subprocess.run([*pnpm, *command], cwd=folder, env=env).returncode
            if status:
                return status
    return 0


def main(args):
    if args and args[0] == "ui":
        return ui(args[1:])
    tools = {"gradle": [str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))],
             "regression": [sys.executable, "-B", "tools/verification/quality/regression.py"],
             "checks": [sys.executable, "-B", "tools/verification/quality/checks.py"]}
    if not args or args[0] not in tools:
        print("사용법 · python -B tools/verification/worktree.py gradle|regression|checks|ui <인자>", file=sys.stderr)
        return 2
    command = [*tools[args[0]], *args[1:]]
    env = tool_env(ROOT, os.environ)
    # 외부 프로세스는 자체 잠금을 가질 수 있다. Gradle을 직접 호출하는 JAR 검사만 여기서 보호한다.
    if args[0] == "checks" and (len(args) < 3 or args[2] != "jar"):
        raise ValueError("checks는 <결과 폴더> jar 인자와 함께 사용하세요")
    with build_lock(ROOT):
        return subprocess.run(command, cwd=ROOT, env=env).returncode


if __name__ == "__main__":
    try:
        sys.exit(main(sys.argv[1:]))
    except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as exc:
        print(f"작업 환경 또는 명령을 확인하세요. {exc}", file=sys.stderr)
        sys.exit(2)
