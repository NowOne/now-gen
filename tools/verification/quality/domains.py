"""Gradle과 함께 쓰는 도메인별 표본과 변경 경로 선택 규칙."""
import re

import impact
import metrics
from collect_am import ROOT

REGISTRY = metrics.read_run(ROOT / "gradle/quality-domains.json")
MODELS = {f"database/dbml/{d.removeprefix('now-')}.dbml": d for d in REGISTRY if d.startswith("now-")}
LEVELS = ("quick", "gate", "full")
ALIASES = {entry["roots"][0].split("/")[-1]: name for name, entry in REGISTRY.items()}
ALIASES.update({name.removeprefix("now-"): name for name in REGISTRY})
FOLDERS = {folder + "/": name for name, entry in REGISTRY.items() for folder in entry["roots"]}
ARCHITECTURE_MODULE = ":now-quality"


def parse(raw):
    names = list(REGISTRY) if raw == "all" else [ALIASES.get(item, item) for item in raw.split(",")]
    if len(set(names)) != len(names) or not set(names) <= REGISTRY.keys():
        raise ValueError(f"지원하지 않거나 중복된 도메인 {raw!r}")
    return [domain for domain in REGISTRY if domain in names]


def select(request, affected_domains):
    selected = parse(request) if request is not None else [d for d in REGISTRY if d in affected_domains]
    missing = affected_domains - set(selected)
    if missing:
        raise ValueError("영향 도메인 누락 " + ", ".join(sorted(missing)))
    return selected


def affected(paths):
    result = set()
    for path in paths:
        if path in {"tools/verification/quality/report_paths.py", "tools/verification/quality/dashboard.py"} or re.fullmatch(
                r"tools/verification/quality/test_[a-z0-9_]+\.py", path):
            continue
        if (path.startswith(("gradle/", "tools/verification/quality/", "gradlew", "tools/architecture/")) or
                path in {"build.gradle", "settings.gradle", "gradle.properties", ".github/workflows/am-quality.yml"}):
            return set(REGISTRY)
        if path in impact.CATALOG_FILES or path.startswith((impact.CATALOG_TOOLS, impact.A2UI_FIXTURES)):
            result.add("now-mvc-server")
        if path.startswith("tools/ai/"):
            continue
        domain = next((name for folder, name in FOLDERS.items() if path.startswith(folder)), None)
        if not domain and path not in MODELS and (
                path.startswith(("platform/", "adapters/", "components/"))
                or path.endswith((".gradle", ".gradle.kts", ".sql", ".dbml"))):
            return set(REGISTRY)
        if domain == "now-cm":
            return set(REGISTRY)
        if domain:
            result.add(domain)
        if domain == "now-mvc-server":
            name = path.split("/")[-1]
            for domain in MODELS.values():
                short = domain.removeprefix("now-")
                if (f"/graphqlall/{short}/" in path or f"/graphqlcstm/{short}/" in path
                        or re.match(re.escape(short.title()) + "[A-Z]", name)):
                    result.add(domain)
        if path in MODELS:
            result.add(MODELS[path])
        # 콘텐츠 앱은 공유 API를, 두 채팅 앱은 연동 어댑터와 별도 UI 번들을 사용한다.
        if path.startswith(("components/reference/api/", "adapters/integration/chat-web/", "ui/runtime/chat/")):
            result.add("solutions")
    if result.intersection({"now-cms", "now-flm"}):
        result.add("solutions")
    return result


def bindings(selected, level):
    modules = {}
    for tier in LEVELS[:LEVELS.index(level) + 1]:
        for domain in selected:
            for module, tests in REGISTRY[domain][tier].items():
                modules.setdefault(module, set()).update(tests)
    return modules


def parameter(selected):
    return "-Pdomain=" + ("all" if set(selected) == set(REGISTRY) else ",".join(selected))


def totals(selected, run):
    result = {}
    for domain in selected:
        classes = {test for group in bindings([domain], "full").values() for test in group}
        values = [state for case, state in run["cases"].items() if case.split("/")[0].split("$")[0] in classes]
        result[domain] = {status: values.count(status) for status in ("PASS", "FAIL", "SKIP")}
    return result
