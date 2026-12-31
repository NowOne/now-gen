"""검사 영향 분류와 재사용 전제, 시간 집계. 판정은 regression에서 수행한다."""
import hashlib
import json
import os
import re
import subprocess
import tempfile
from contextlib import contextmanager
from pathlib import Path

UI_CHECKS = ("reproduction", "unit", "build", "catalog", "server_contract", "browser")

CATALOG_TOOLS = "ui/runtime/tools/catalog/"
A2UI_FIXTURES = "ui/runtime/test/fixtures/a2ui/"
CATALOG_FILES = (
    "tools/verification/export-a2ui-catalog.mjs",
    "tools/verification/a2ui-graphql-registry.cjs",
    "tools/verification/a2ui-runtime.json",
    "ui/catalog/a2ui-admin.catalog.json",
    "ui/catalog/a2ui-admin.express.catalog.json",
    "ui/catalog/a2ui-admin.express.md",
    "solutions/admin/src/main/resources/a2ui/a2ui-admin.catalog.json",
)


def planned_paths(paths):
    """예정 파일은 Git과 같은 저장소 상대 경로로 한 번만 집계한다."""
    result = set()
    for path in paths:
        name = path.replace("\\", "/").removeprefix("./")
        if (not name.strip() or re.search(r"[:*?\[\]\x00-\x1f]", name)
                or any(part in ("", ".", "..", ".git") for part in name.split("/"))):
            raise ValueError(f"저장소 기준의 예상 파일 경로가 필요합니다. 입력 {path!r}")
        result.add(name)
    return result


def kind(path):
    if path.startswith(("gradle/", "gradlew", ".github/workflows/")) or path.endswith(
            (".gradle", ".gradle.kts", "gradle.properties", "package.json", "pnpm-lock.yaml")):
        return "build"
    if path.startswith("database/") or path.endswith((".sql", ".dbml")):
        return "db"
    if path.startswith(("ui/runtime/src/", "ui/runtime/test/", "ui/catalog/")):
        return "ui"
    if path.endswith((".java", ".kt")):
        return "java"
    return "other"


def ui_only(paths):
    return bool(paths) and all(re.fullmatch(
        r"ui/runtime/src/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+(?:\.test)?\.(?:ts|css)", p) for p in paths)


def ui_risk(paths, patch):
    names = [p for p in paths if p.startswith("ui/") and p.endswith((".ts", ".tsx", ".js", ".mjs", ".jsx"))]
    if not names:
        return False
    pattern = (r"async|await|promise|concurren|abort(controller|signal)?\b|debounce|throttle|"
               r"requestId|responseOrder|out.of.order|stale|race|setTimeout|setInterval|"
               r"fetch\s*\(|\.then\s*\(|비동기|동시성|응답.*순서|순서.*응답|역순")
    return any(re.search(pattern, line, re.I) for line in names + patch.splitlines()
               if line in names or line.startswith(("+", "-", "Binary files")))


def unstable(paths):
    return any(kind(p) == "java" and re.search(
        r"session|auth|token|async|concurren|thread|lock|scheduler|parallel|racecondition", p, re.I)
        for p in paths)


def check_retry(old, current, paths, proof):
    if (not ui_only(paths) or old["status"] != "PASS" or "reused_from" in old
            or current["risk"] not in ("MEDIUM", "HIGH") or not old.get("inputs")
            or any(old.get(k) != current[k] for k in ("base", "baseline", "options", "domains",
                                                       "risk", "inputs", "environment"))
            or proof.get("tree") != current["tree"]
            or any(proof.get("checks", {}).get(k) != "PASS" for k in UI_CHECKS)):
        raise ValueError("UI 교정 범위·실행 원본·필수 검사 불일치")


def confirm_repeat(first, second):
    if (not first["cases"] or first["status"] != "PASS" or first["exit_code"] != 0
            or set(first["cases"].values()) != {"PASS"}
            or any(first[k] != second[k] for k in ("cases", "modules", "command", "status",
                                                    "exit_code", "failures", "failed_tasks"))):
        raise ValueError("반복 검사 실패·누락 또는 결과 불일치")


def validate_known(cases, tracker):
    for case in cases:
        entry = tracker.get(case, {})
        if (entry.get("status") not in ("OPEN", "IN_PROGRESS")
                or not all(isinstance(entry.get(k), str) and entry[k].strip() for k in ("issue", "cause", "impact"))):
            raise ValueError(f"기존 실패 추적 정보 누락 또는 해결된 결함 재발: {case}")


def statistics(records):
    executed = reused = elapsed = cases = blocked = 0
    for record in records:
        blocked += record["status"] == "BLOCKED"
        for run in record["runs"].values():
            if record.get("reused_from"):
                reused += 1
            else:
                executed += 1
                elapsed += run.get("elapsed_ms", 0)
                cases += len(run["cases"])
    return dict(executed=executed, reused=reused, elapsed_ms=elapsed, cases=cases, blocked=blocked,
                reuse_rate=reused / max(1, executed + reused))


def auto_digest(root, home):
    """로컬 오프라인 검사 전용. 원문 환경 변수와 외부 파일 내용은 기록하지 않는다."""
    cache = home / "caches/modules-2/files-2.1"
    jars = sorted(p for p in cache.rglob("*") if p.is_file())
    if not jars:
        raise ValueError("오프라인 의존성 캐시가 없습니다")
    digest = hashlib.sha256()
    env = {k: os.getenv(k) for k in ("JAVA_HOME", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS",
                                     "GRADLE_OPTS", "JAVA_OPTS", "LANG", "TZ", "GRADLE_USER_HOME")}
    digest.update(json.dumps(env, sort_keys=True).encode())
    files = [home / "gradle.properties", home / "init.gradle", home / "init.gradle.kts",
             root / "gradle.properties", root / "settings.gradle", root / "build.gradle",
             *(root / name for name in CATALOG_FILES)]
    for directory in (root / "gradle", home / "init.d", root / CATALOG_TOOLS, root / A2UI_FIXTURES):
        files.extend(sorted(directory.rglob("*")))
    for p in jars + files:
        if p.is_file():
            label = p.relative_to(root) if p.is_relative_to(root) else p.relative_to(home)
            digest.update(label.as_posix().encode() + b"\0")
            with p.open("rb") as stream:
                digest.update(hashlib.file_digest(stream, "sha256").digest())
    return digest.hexdigest()


@contextmanager
def isolated(root, commit):
    env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
    with tempfile.TemporaryDirectory(prefix="regression-") as directory:
        checkout = Path(directory) / "now-msa"
        subprocess.run(["git", "clone", "--quiet", "--shared", "--no-checkout", str(root), str(checkout)],
                       check=True, env=env)
        subprocess.run(["git", "checkout", "--quiet", "--detach", commit], cwd=checkout, check=True, env=env)
        yield checkout
