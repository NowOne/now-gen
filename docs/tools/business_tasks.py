"""도메인별 선언을 읽어 업무 위치와 실행할 시험을 찾는다."""
from collections import defaultdict
from dataclasses import dataclass
from functools import cached_property, lru_cache
import json
import os
from pathlib import Path
import re
import subprocess
import time

ROOT = Path(__file__).resolve().parents[2]
REGISTRY = Path(__file__).with_name("tasks")


def fold(text):
    # 화면 경로와 클래스명처럼 구분자가 의미를 갖는 경우를 보존한다.
    if text.isascii():
        return text.casefold().strip()
    return re.sub(r"[\s_-]", "", text.casefold())


def local_file(relative):
    path = (ROOT / relative).resolve()
    if not path.is_relative_to(ROOT) or not path.is_file():
        raise ValueError(f"저장소 파일을 찾을 수 없습니다. {relative}")
    return path


@lru_cache(maxsize=512)
def read(path):
    return path.read_text("utf-8-sig")


def java_index(modules, kind):
    index = defaultdict(list)
    for name, folder in modules.items():
        for path in (ROOT / folder / "src" / kind / "java").rglob("*.java"):
            index[path.stem].append((name, path))
    return index


def resolve(index, name):
    module, _, stem = name.rpartition(":")
    paths = [(m, p) for m, p in index.get(stem, []) if not module or m == module]
    if len(paths) != 1:
        raise ValueError(f"{name} 파일 후보 {len(paths)}개. 모듈명:클래스명으로 확인하세요.")
    return paths[0]


@dataclass
class Plan:
    java: dict
    node: tuple


def component_owners(modules):
    domains = json.loads(read(ROOT / "gradle/quality-domains.json"))
    roots = [(name.removeprefix("now-"), Path(root)) for name, config in domains.items()
             for root in config["roots"] if root.startswith("components/")]
    owners = {}
    for name, folder in modules.items():
        if Path(folder).is_relative_to("components"):
            matches = [owner for owner, root in roots if Path(folder).is_relative_to(root)]
            if len(matches) != 1:
                raise ValueError(f"업무 모듈 소유자 확인 필요 {name}")
            owners[name] = matches[0]
    return owners


class Domain:
    def __init__(self, spec, modules):
        self.spec = spec
        self.name = spec["domain"]
        self.tasks = spec["tasks"]
        self.modules = {key: modules[key] for key in spec["modules"] + spec.get("consumers", [])}
        owners = component_owners(modules)
        owned = {key for key, owner in owners.items() if owner == self.name}
        consumers = set(spec.get("consumers", []))
        conflict = (consumers & (owners.keys() | set(spec["modules"])))
        if owned or set(spec["modules"]) & owners.keys():
            conflict |= owned ^ set(spec["modules"])
        if conflict:
            raise ValueError(f"{self.name} 업무 모듈 경계 위반 {sorted(conflict)}")
        self.folders = [Path(folder) for folder in self.modules.values()]
        self.aliases = {}
        for task in self.tasks:
            for label in [task["name"], *task.get("aliases", [])]:
                key = fold(label)
                if not key or self.aliases.setdefault(key, task) is not task:
                    raise ValueError(f"{self.name} 업무명 중복 또는 공백 {label}")

    # 다른 도메인의 코드는 해당 도메인 업무를 조회할 때만 탐색한다.
    @cached_property
    def sources(self):
        return java_index(self.modules, "main")

    @cached_property
    def tests(self):
        return java_index(self.modules, "test")

    def lookup(self, key):
        return self.aliases.get(fold(key))

    def file(self, file):
        path = local_file(file)
        relative = path.relative_to(ROOT)
        if not (relative.is_relative_to("ui/runtime") or relative.is_relative_to("tools/verification")
                or any(relative.is_relative_to(folder) for folder in self.folders)):
            raise ValueError(f"{self.name} 파일 경계 위반 {file}")
        return path

    def locations(self, task):
        for ref in task["locations"]:
            name, method = ref.split(".")
            _, path = resolve(self.sources, name)
            # 선언의 행 번호는 저장하지 않는다. 오버로드는 모두 안내한다.
            pattern = re.compile(rf"^    \w[\w.<>?,\[\] ]* {re.escape(method)}\(")
            lines = [str(i) for i, text in enumerate(read(path).splitlines(), 1)
                     if pattern.match(text) and not text.lstrip().startswith("return ")]
            if not lines:
                raise ValueError(f"{ref} 선언을 찾지 못했습니다.")
            yield f"{path.relative_to(ROOT).as_posix()}#{','.join(lines)}  {method}"
        for file in task.get("files", []):
            self.file(file)
            yield file

    @lru_cache(maxsize=512)
    def test(self, ref):
        name, _, method = ref.partition(".")
        module, path = resolve(self.tests, name)
        package = re.search(r"^package\s+([\w.]+);", read(path), re.M)
        if not package or not re.search(r"^\s*(?:public |final )*class\s+" + re.escape(path.stem) + r"\b", read(path), re.M):
            raise ValueError(f"시험 클래스 확인 필요 {ref}")
        if method and not re.search(rf"\bvoid\s+{re.escape(method)}\s*\(", read(path)):
            raise ValueError(f"시험 메서드 누락 {ref}")
        return (module, package[1] + "." + path.stem), method

    def plan(self, tasks, quick):
        selected = {}
        node = set()
        for task in tasks:
            group = self.spec["groups"][task["group"]]
            refs = task["quick"] if quick else group["tests"]
            if not refs:
                raise ValueError(f"{task['name']} 검사 없음")
            for ref in refs:
                key, method = self.test(ref)
                # 같은 클래스의 전체 실행이 특정 메서드 선택보다 우선한다.
                if not method:
                    selected[key] = set()
                elif key not in selected or selected[key]:
                    selected.setdefault(key, set()).add(method)
            if not quick:
                for file in group.get("node", []):
                    path = self.file(file)
                    if not path.name.endswith((".test.mjs", ".test.cjs", ".test.js")):
                        raise ValueError(f"Node 시험 파일 확인 필요 {file}")
                    node.add(file)
        return Plan(selected, tuple(sorted(node)))

    def check(self):
        prefix = self.spec.get("screenPrefix")
        if prefix:
            screens = json.loads(read(ROOT / "ui/runtime/src/data/screens.json"))
            routes = {row["route"] for row in screens if row["route"].startswith(prefix)}
            registered = {key for key in self.aliases if key.startswith(prefix)}
            if not routes or routes != registered:
                raise ValueError(f"{self.name} 화면 경로 등록 확인 필요 {sorted(routes ^ registered)}")
        for task in self.tasks:
            if not task["locations"] or not task["req"]:
                raise ValueError(f"{task['name']} 위치 또는 요구 누락")
            list(self.locations(task))
            group = self.spec["groups"][task["group"]]
            if not set(task["quick"]) <= set(group["tests"]):
                raise ValueError(f"{task['name']} 빠른 검사가 회귀 범위를 벗어났습니다.")
            self.plan([task], True)
        unused = self.spec["groups"].keys() - {t["group"] for t in self.tasks}
        if unused:
            raise ValueError(f"업무가 없는 검사 그룹 {sorted(unused)}")
        full = self.plan(self.tasks, False)
        missing = [p.stem for name, entries in self.tests.items() if name.endswith("Test")
                   for m, p in entries if m in self.spec["modules"]
                   and not any(mod == m and cls.endswith("." + name) and not methods
                               for (mod, cls), methods in full.java.items())]
        if missing:
            raise ValueError(f"{self.name} 미등록 회귀 검사 {sorted(missing)}")


class Catalog:
    def __init__(self, modules):
        self.required = set(component_owners(modules).values())
        self.domains = {}
        for path in sorted(REGISTRY.glob("*.json")):
            spec = json.loads(read(path))
            if path.stem != spec["domain"] or not spec["tasks"]:
                raise ValueError(f"도메인 이름과 업무 등록 확인 필요 {path}")
            self.domains[path.stem] = Domain(spec, modules)

    def check(self):
        if not self.domains:
            raise ValueError("등록한 업무 도메인이 없습니다.")
        missing = self.required - self.domains.keys()
        if missing:
            raise ValueError(f"업무 도메인 누락 {sorted(missing)}")
        for item in self.domains.values():
            item.check()
        if self.required:
            for row in json.loads(read(ROOT / "ui/runtime/src/data/screens.json")):
                hit = self.lookup(row["route"])
                if not hit or hit[0].lookup(row["title"]) is not hit[1]:
                    raise ValueError(f"화면 경로와 제목의 담당 업무 확인 필요 {row['route']}")

    def plan(self, quick):
        combined = {}
        files = set()
        for domain in self.domains.values():
            plan = domain.plan(domain.tasks, quick)
            files.update(plan.node)
            for key, methods in plan.java.items():
                if key not in combined or not methods:
                    combined[key] = methods
                elif combined[key]:
                    combined[key].update(methods)
        return Plan(combined, tuple(sorted(files)))

    def lookup(self, key, domain=None):
        candidates = [self.domains[domain]] if domain else self.domains.values()
        hits = []
        for item in candidates:
            task = item.lookup(key)
            if not task and fold(key).startswith(fold(item.name)):
                task = item.lookup(fold(key)[len(fold(item.name)):])
            if task:
                hits.append((item, task))
        if len(hits) > 1:
            raise ValueError(f"업무명 중복. --domain 지정 필요 {[item.name for item, _ in hits]}")
        return hits[0] if hits else None


def command(plan, offline):
    wrapper = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    args = [str(wrapper), "--parallel", "--max-workers=3", "--no-build-cache", "--continue", "--console=plain"]
    if offline:
        args.append("--offline")
    by_module = defaultdict(list)
    for (module, name), methods in plan.java.items():
        by_module[module].extend([name + "." + m for m in sorted(methods)] or [name])
    for module, selectors in by_module.items():
        args.extend([f":{module}:test", "--rerun"])
        for selector in selectors:
            args.extend(["--tests", selector])
    return args


def batches(plan, offline):
    # gradlew.bat 명령 길이를 제한하되 한 모듈의 JUnit 보고서는 한 번만 생성한다.
    modules = defaultdict(dict)
    for key, methods in plan.java.items():
        modules[key[0]][key] = methods
    current = {}
    for module, entries in modules.items():
        candidate = Plan(current | entries, ())
        if len(subprocess.list2cmdline(command(candidate, offline))) >= 7500:
            if len(subprocess.list2cmdline(command(Plan(entries, ()), offline))) >= 7500:
                raise ValueError(f"{module} 시험 선택자가 명령 길이 제한을 초과했습니다.")
            yield Plan(current, ())
            current = {}
        current.update(entries)
    if current:
        yield Plan(current, ())


def run_node(files):
    result = subprocess.run(["node", "--test", "--test-reporter=tap", *files],
                            cwd=ROOT, stdout=subprocess.PIPE, encoding="utf8")
    print(result.stdout, end="")
    if result.returncode:
        return result.returncode
    counts = dict(re.findall(r"^# (tests|pass) (\d+)$", result.stdout, re.M))
    if int(counts.get("tests", 0)) == 0 or counts["tests"] != counts.get("pass"):
        raise ValueError("Node 시험 누락 또는 건너뜀")
    return 0


def run(plan, offline):
    from prove import verify
    from atlas import MODULES
    total = 0
    for part in batches(plan, offline):
        start = time.time_ns()
        result = subprocess.run(command(part, offline), cwd=ROOT)
        if result.returncode:
            return result.returncode
        for (module, name), methods in part.java.items():
            path = ROOT / MODULES[module] / "build/test-results/test" / f"TEST-{name}.xml"
            source = ROOT / MODULES[module] / "src/test/java" / (name.replace(".", "/") + ".java")
            # JUnit의 클래스 표시명만 허용하고 각 testcase의 실제 클래스는 별도로 대조한다.
            title = re.search(r'^@DisplayName\("([^"]+)"\)\s+(?:public |final )*class '
                              + re.escape(source.stem) + r'\b', read(source), re.M) if source.exists() else None
            total += verify(path, name, methods, start, title[1] if title else None)
    print(f"JUnit {total}건 통과 · {len(plan.java)}개 클래스", flush=True)
    if plan.node:
        return run_node(plan.node)
    return 0


def describe(domain, tasks):
    for task in tasks:
        print(f"{domain.name} · {task['name']} · {task['req']}")
        for line in domain.locations(task):
            path = Path(line.split("#")[0])
            consumer = next((m for m in domain.spec.get("consumers", [])
                             if path.is_relative_to(domain.modules[m])), None)
            print(f"[소비자 {consumer}] {line}" if consumer else line)
        group = domain.spec["groups"][task["group"]]
        print("빠른 검사 ·", ", ".join(task["quick"]))
        print("회귀 검사 ·", ", ".join(group["tests"] + group.get("node", [])))
        for option in ("--quick", "--verify"):
            print(f'python -B docs/tools/atlas.py --domain {domain.name} "{task["name"]}" {option}', flush=True)


def dispatch(options, modules):
    """등록한 업무만 처리한다. 기존 색인 검색은 None으로 돌려보낸다."""
    catalog = Catalog(modules)
    domain = options.domain
    execute = options.quick or options.verify
    if domain and domain not in catalog.domains:
        raise ValueError(f"미등록 도메인 {domain}")
    if options.offline and not execute:
        raise ValueError("--offline은 검사 옵션과 함께 사용하세요.")
    if options.all and options.key:
        raise ValueError("--all과 개별 업무명은 함께 쓸 수 없습니다.")
    if options.list:
        count = 0
        for item in catalog.domains.values():
            if not domain or item.name == domain:
                for task in item.tasks:
                    labels = [task["name"], task["req"], *task.get("aliases", [])]
                    if not options.key or any(fold(options.key) in fold(text) for text in labels):
                        print(item.name, task["name"], task["req"], "·", ", ".join(labels[2:]))
                        count += 1
        return 0 if count else 1
    if options.all:
        catalog.check()
        count = sum(len(item.tasks) for item in catalog.domains.values())
        print(f"도메인 {len(catalog.domains)}개 · 업무 {count}개", flush=True)
        return run(catalog.plan(options.quick), options.offline) if execute else 0
    if options.key:
        hit = catalog.lookup(options.key, domain)
        if not hit:
            if domain or execute:
                raise ValueError("미등록 업무입니다. --list로 확인하세요.")
            return None
        item, task = hit
        describe(item, [task])
        tasks = [task]
    elif domain:
        item = catalog.domains[domain]
        item.check()
        tasks = item.tasks
        print(f"{domain} 업무 {len(tasks)}개 · --list로 목록 조회", flush=True)
    elif execute:
        raise ValueError("업무명 또는 --domain을 지정하세요.")
    else:
        catalog.check()
        return None
    if execute:
        return run(item.plan(tasks, options.quick), options.offline)
    return 0
