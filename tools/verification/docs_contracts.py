"""문서에서 분리한 회귀 기준값과 소스 선언을 비교한다. 서버 실행이나 DB 연결은 하지 않는다."""
from collections import Counter, defaultdict
from fnmatch import fnmatchcase
import json
import re
from pathlib import Path

SERVER = "solutions/admin"
CACHE_CONFIG = SERVER + "/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java"
CONTRACTS = "tools/verification/contracts"
CACHE_DOC = f"{CONTRACTS}/cache.jsonl"
GRAPHQL_DOC = f"{CONTRACTS}/graphql.jsonl"
RUNTIME_DOC = f"{CONTRACTS}/runtime.jsonl"
MODULES = f"{CONTRACTS}/modules.jsonl"
SKILLS = f"{CONTRACTS}/skills.jsonl"
QUERIES = f"{CONTRACTS}/queries.jsonl"
SCOPES = ("실행점", "직접", "간접", "미포함")
# 본문에서 자주 참조하는 프로젝트 타입만 대상으로 한다. 외부 라이브러리는 제외한다.
JAVA_TYPE = re.compile(
    r"^([A-Z]\w+(?:Service|Repository|Controller|Adapter|Worker|Validator|Listener|"
    r"Mapper|Checker|Handler|SolidCache|Provider|Entity|Resolver|Filter|Store))\b"
)
EXTERNAL = {"JpaRepository", "SimpleJpaRepository", "ModelMapper", "HttpSessionMutexListener"}


def read(path):
    return Path(path).read_text(encoding="utf-8-sig")


def read_modules(root=None):
    """Gradle의 평면 프로젝트 ID를 실제 소스 디렉터리에 연결한다."""
    manifest = "gradle/modules.json"
    text = read(root / manifest if root is not None else manifest)

    def unique(pairs):
        entries = dict(pairs)
        if len(pairs) != len(entries):
            raise ValueError("모듈 ID 중복")
        return entries

    modules = json.loads(text, object_pairs_hook=unique)
    if not isinstance(modules, dict) or not modules:
        raise ValueError("모듈 등록 누락")
    for name, path in modules.items():
        if not re.fullmatch(r"[a-z][a-z0-9-]*", name) or not isinstance(path, str) or not re.fullmatch(
                r"(?:platform|components|adapters|ui|solutions|tools)(?:/[a-z0-9-]+)+", path):
            raise ValueError(f"모듈 ID 또는 경로 오류 {name} → {path}")
    if len(set(modules.values())) != len(modules):
        raise ValueError("모듈 디렉터리 중복")
    return modules


def indirect_consumers(name, reverse):
    """순환 경로에서 자신과 직접 호출자를 제외한다."""
    direct = set(reverse.get(name, ()))
    visited = {name} | direct
    pending = list(direct)
    while pending:
        for caller in reverse.get(pending.pop(), ()):
            if caller not in visited:
                visited.add(caller)
                pending.append(caller)
    return visited - direct - {name}


def decisions(modules, rows):
    """모든 현행 모듈은 설계 판단과 요구를 한 번씩 연결한다."""
    result = {}
    for action, ids, patterns, reason in rows:
        if action not in {"유지", "개선", "신규", "폐기"} or not reason.strip() or not patterns.strip():
            raise ValueError("판정과 사유 확인 " + patterns)
        if not re.fullmatch(r"[0-9]{3}( [0-9]{3})*", ids):
            raise ValueError("요구 번호 확인 " + ids)
        if action == "폐기":
            continue
        for pattern in patterns.split():
            matches = {m for m in modules if fnmatchcase(m, pattern)}
            if not matches or matches.intersection(result):
                raise ValueError("중복 또는 미등록 판정 " + pattern)
            for module in matches:
                result[module] = action, ids, reason
    if set(modules) != set(result):
        raise ValueError("판정 누락 " + str(sorted(set(modules) - set(result))))
    return result


def project_references(body):
    """일반 프로젝트 의존성과 독립 실행 앱의 플랫폼 참조를 같은 ID로 읽는다."""
    return re.findall(
        r"""^\s*(\w+)\s+(?:project|platformModule|project\.parent\.project)\(\s*['"]:?(.*?)['"]\s*\)""",
        re.sub(r"/\*.*?\*/|^\s*//[^\n]*", "", body, flags=re.M | re.S), re.M
    )


def rows(path):
    """검사 항목마다 한 줄을 사용해 실패 위치를 보존한다."""
    for number, line in enumerate(read(path).splitlines(), 1):
        yield number, json.loads(line)


def compare(review, path, expected, entries):
    """중복, 누락, 잘못된 값과 남은 이전 행을 구분한다."""
    seen = set()
    for n, key, value in entries:
        if key in seen:
            review.error(path, n, f"duplicate {key}")
        seen.add(key)
        if key not in expected:
            review.error(path, n, f"unexpected {key}")
        elif value != expected[key]:
            review.error(path, n, f"{key}: expected {expected[key]}, got {value}")
    for key in sorted(expected.keys() - seen):
        review.error(path, 1, f"missing {key}: expected {expected[key]}")


def skill_manual(review):
    """저장소에서 직접 제공하는 스킬과 등록표의 사용 예시를 대조한다."""
    import yaml

    manual = SKILLS
    if manual not in review.files:
        review.error(manual, 1, "missing skill registry")
        return
    expected = {}
    for path in sorted(review.files):
        if not re.fullmatch(r"(?:\.[^/]+/)?skills/(?:[^/]+/)+SKILL\.md", path):
            continue
        header = re.match(r"\A---\n(.*?)\n---(?:\n|$)", read(path), re.S)
        try:
            info = yaml.safe_load(header[1]) if header else None
        except yaml.YAMLError as error:
            review.error(path, 1, f"invalid skill metadata: {error}")
            continue
        name = info.get("name") if isinstance(info, dict) else None
        if not isinstance(name, str) or not name.strip():
            review.error(path, 1, "missing skill name")
            continue
        expected[path] = name

    entries = []
    for n, (source, name, usage, example, result) in rows(manual):
        if not all((name, usage, example, result)) or name not in example:
            review.error(manual, n, f"{name}: 용도, 스킬 이름이 포함된 요청 예시, 결과를 작성하세요")
        entries.append((n, source, name))
    compare(review, manual, expected, entries)
    review.count["skills"] = len(expected)


def historical_lines(body, offset):
    """개요 안의 작성 당시 기록은 링크만 검사하고 인라인 클래스 대조에서 제외한다."""
    for match in re.finditer(r"<details>\s*<summary>작성 당시.*?</details>", body, re.S):
        first = offset + 1 + body.count("\n", 0, match.start())
        yield from range(first, first + match[0].count("\n") + 1)


def java_reference(review, path, n, text):
    match = JAVA_TYPE.match(text)
    if match and match[1] not in EXTERNAL:
        review.count["types"] += 1
        if match[1] + ".java" not in review.java:
            review.error(path, n, f"unknown Java type {match[1]}")


def module_reference(review, path, n, text):
    """현행 문서에서 그룹명을 접두사로 쓰는 하위 프로젝트 이름을 확인한다."""
    match = re.fullmatch(r"(now-[a-z]+)-[a-z][a-z0-9-]*", text)
    if match and match[1] in review.scopes and text not in review.subprojects:
        review.error(path, n, f"unknown subproject {text}")


def cache_settings(review):
    """로컬 캐시의 개별 키와 공통 캐시 팩토리에서 조합한 표준 키를 대조한다."""
    source = read(CACHE_CONFIG)
    prefix = re.search(
        r'@ConfigurationProperties\("([^"]+)"\)\s+public record SolidProperties\(Map<String, Long> (\w+)\)',
        source
    )
    settings = re.findall(
        r'(\w+)\s*=\s*(?:Math\.toIntExact\()?setting\(name,\s*"([^"]+)",\s*(\d+)L?\)', source
    )
    expected = {}
    for bean, body in re.findall(r'@Bean\("(\w+)"\)(.*?)(?=\n    \})', source, re.S):
        for arg, key, default in re.findall(
            r'(\w+)\s*=\s*env(?:ironment)?\.getProperty\("([^"]+)",\s*\w+\.class,\s*(\d+)L?\)', body
        ):
            expected[bean, arg] = key, default
        factory = re.search(r'return solid\("([^"]+)",', body)
        if factory and prefix:
            for arg, key, default in settings:
                expected[bean, arg] = f"{prefix[1]}.{prefix[2]}.{factory[1]}.{key}", default
    if not expected:
        review.error(CACHE_CONFIG, 1, "no cache settings found")
    compare(review, CACHE_DOC, expected, (
        (n, (bean, arg), (key, default)) for n, (bean, arg, key, default) in rows(CACHE_DOC)
    ))
    review.count["settings"] = len(expected)


def project_scopes(projects, dependencies):
    """기본 서버에서 도달 가능한 프로젝트를 계산한다. 중복 경로는 한 번만 센다."""
    reached = set()
    pending = [SERVER]
    while pending:
        p = pending.pop()
        if p not in reached:
            reached.add(p)
            pending.extend(dependencies.get(p, ()))
    direct = dependencies.get(SERVER, set())
    return {p: ("실행점" if p == SERVER else "직접" if p in direct
                else "간접" if p in reached else "미포함") for p in projects}


def runtime(review):
    # 루트 빌드를 실행하지 않고 저장소가 사용하는 명시적 프로젝트 의존성만 읽는다.
    projects = set(review.modules.values())
    dependencies = {}
    if SERVER not in projects:
        review.error("gradle/modules.json", 1, f"missing {SERVER}")
    for p in sorted(projects):
        build = p + "/build.gradle"
        if build not in review.files:
            review.error("gradle/modules.json", 1, f"missing {build}")
            continue
        dependencies[p] = set()
        for scope, name in project_references(read(build)):
            if name not in review.modules:
                review.error(build, 1, f"unknown project {name}")
            elif scope in {"api", "implementation", "runtimeOnly", "sharedRuntimeOnly"}:
                dependencies[p].add(review.modules[name])
    scopes = project_scopes(projects, dependencies)
    groups = defaultdict(dict)
    for p, scope in scopes.items():
        groups[p.split("/")[0]][p + "/build.gradle"] = scope
    compare(review, MODULES, {p + "/build.gradle": scope for p, scope in scopes.items()},
            ((n, path, scope) for n, (path, scope) in rows(MODULES)))
    totals = {}
    for group, builds in sorted(groups.items()):
        counts = Counter(builds.values())
        totals[group] = [str(len(builds))] + [str(counts[s]) for s in SCOPES]
    counts = Counter(scopes.values())
    totals["합계"] = [str(len(scopes))] + [str(counts[s]) for s in SCOPES]
    compare(review, RUNTIME_DOC, totals, (
        (n, c[0], c[1:]) for n, c in rows(RUNTIME_DOC)
    ))
    review.count["runtime"] = len(scopes) - counts["미포함"]
    return dbml_projects(scopes, dependencies)


def dbml_projects(scopes, dependencies):
    """관리자 조립 집계는 유지하고 별도 스타터가 직접 조립하는 자기 업무 저장소도 검증한다."""
    included = {p for p, scope in scopes.items() if scope != "미포함"}
    for starter, targets in dependencies.items():
        if starter.startswith("components/") and starter.endswith("/starter"):
            storage = starter.removesuffix("/starter") + "/persistence-jpa"
            if storage in targets:
                included.add(storage)
    return included


def graphql_table(review, schema):
    """업무 SDL의 루트와 명시적인 Spring 메서드 매핑을 표의 각 열과 비교한다."""
    controllers = {path: name.removesuffix("-graphql") for name, path in review.modules.items()
                   if path.startswith("components/") and path.endswith("/graphql")}
    domains = set(controllers.values())
    mappings = defaultdict(set)
    for path in sorted(review.files):
        project, sep, _ = path.partition("/src/main/java/")
        if sep and project in controllers and path.endswith(".java"):
            for kind, name in re.findall(
                r'(?m)^\s*@(Query|Mutation)Mapping\s*\(\s*(?:(?:name|value)\s*=\s*)?"(\w+)"',
                read(path)
            ):
                mappings[controllers[project], kind, name].add(path)

    expected = {}
    for index, root in enumerate([schema.query_type, schema.mutation_type], 1):
        if not root:
            continue
        for name, field in root.fields.items():
            source = field.ast_node.loc.source.name
            group = "now-" + Path(source).parent.name
            if group not in domains:
                continue
            row = expected.setdefault(name, [group, source, "—", "—"])
            if row[:2] != [group, source]:
                review.error(source, 1, f"{name} spans multiple schema files")
            matches = mappings[group, root.name, name]
            if len(matches) > 1:
                review.error(source, 1, f"multiple mappings for {root.name}.{name}")
            row[index + 1] = next(iter(matches), "명시 매핑 미확인")
            review.count["rootFields"] += 1

    compare(review, GRAPHQL_DOC, expected, (
        (n, name, fields) for n, (name, *fields) in rows(GRAPHQL_DOC)
    ))


def dbml(review, included):
    """기본 업무 모듈의 명시적 테이블, 직접 선언한 컬럼과 문자열 길이를 대조한다."""
    groups = {name.removesuffix("-persistence-jpa") for name, path in review.modules.items()
              if path.startswith("components/") and path.endswith("/persistence-jpa")}
    # 선택 연동 모듈의 엔티티도 같은 업무 DBML과 대조한다.
    owners = {path: group for group in groups for name, path in review.modules.items()
              if path.startswith("components/") and name.startswith(group + "-")}
    # 업무 호스트의 선택 결재 초안도 채팅 DBML과 동일하게 테이블과 모든 명시 컬럼을 검사한다.
    host = review.modules.get("now-chat-host")
    if host and "now-chat" in groups:
        owners[host] = "now-chat"
        included = included | {host}
    models = {g: f"database/dbml/{g[4:]}.dbml" for g in groups}
    tables = {}
    for g, path in sorted(models.items()):
        if path not in review.files:
            review.error(path, 1, "missing domain DBML")
            continue
        for table, body in re.findall(r'(?ms)^Table\s+["`]?(\w+)["`]?\s*\{(.*?)^\s*\}', read(path)):
            if (g, table) in tables:
                review.error(path, 1, f"duplicate table {table}")
            columns = re.findall(r"(?mi)^\s*(\w+)\s+([a-z]+)(?:\((\d+)\))?", body)
            tables[g, table] = {key: size for key, _, size in columns}
    seen = set()
    for path in sorted(review.files):
        project, sep, _ = path.partition("/src/main/java/")
        group = owners.get(project)
        if not sep or project not in included or group not in groups or not path.endswith("Entity.java"):
            continue
        code = read(path)
        match = re.search(r'@Table\s*\(\s*name\s*=\s*"(\w+)"', code)
        if not match:
            continue
        table = match[1]
        seen.add((group, table))
        if (group, table) not in tables:
            review.error(models[group], 1, f"missing table {table} from {path}")
            continue
        cols = tables[group, table]
        for name, options in re.findall(r'@Column\s*\(\s*name\s*=\s*"(\w+)"([^)]*)', code):
            size = re.search(r'\blength\s*=\s*(\d+)', options)
            review.count["columns"] += 1
            if name not in cols:
                review.error(models[group], 1, f"missing {table}.{name} from {path}")
            elif size and cols[name] and size[1] != cols[name]:
                review.error(models[group], 1, f"{table}.{name} length expected {size[1]}, got {cols[name]}")
    for group, table in sorted(tables.keys() - seen):
        review.error(models[group], 1, f"no matching runtime entity for {table}")
    review.count["tables"] = len(seen)
