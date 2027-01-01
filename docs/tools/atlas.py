"""실제 코드에서 모듈·데이터·API·화면·검사 색인을 만들고 누락을 검사한다."""
import argparse
import json
from collections import defaultdict
from pathlib import Path
import re
import subprocess
import sys

HERE = Path(__file__).resolve().parent
DOCS = HERE.parent
ROOT = DOCS.parent
OUT = DOCS / "ref"
sys.path.insert(0, str(ROOT / "tools/verification"))
import okf
from docs_contracts import decisions, indirect_consumers, project_references, read_modules

MODULES = read_modules(ROOT)
OWNERS = {folder: name for name, folder in MODULES.items()}
COMMON = MODULES["now-cm-graphql"] + "/src/main/resources/"
DOMAINS = sorted(name.removeprefix("now-").removesuffix("-api")
                 for name, folder in MODULES.items()
                 if folder.startswith("components/") and folder.endswith("/api"))


def read(path):
    return (ROOT / path).read_text(encoding="utf-8-sig")


def link(path, label=None):
    return f"[{label or Path(path).name}](../../{path})"


def first(pattern, text, default="—"):
    found = re.search(pattern, text, re.M)
    return found[1] if found else default


def strip_comments(text):
    return re.sub(r"/\*.*?\*/|^\s*//[^\n]*", "", text, flags=re.S | re.M)


def doc(title, lines):
    return f"# {title}\n\n[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함\n\n" + "\n".join(lines).strip() + "\n"


def module_page(name, folder):
    # 위키의 기존 링크를 유지하면서 실제 디렉터리와 Gradle ID를 함께 제공한다.
    area = folder.split("/")[0]
    if area == "components":
        return "-".join(name.split("-")[:2])
    if folder == "solutions/admin":
        return "now-mvc-server"
    return {"platform": "now-cm", "adapters": "now-inter", "tools": "now-misc", "ui": "ui-components"}.get(area, area)


def page_title(page):
    if page[4:] in DOMAINS:
        return MODULES[page + "-api"].removesuffix("/api")
    if page == "solutions":
        return " · ".join(folder for name, folder in MODULES.items() if module_page(name, folder) == page)
    return {"now-cm": "platform", "now-inter": "adapters", "now-misc": "tools",
            "now-mvc-server": "solutions/admin", "ui-components": "ui/components"}[page]


def decision_rows():
    return [json.loads(line) for line in read("tools/verification/contracts/module-decisions.jsonl").splitlines()]


def requirement_links(ids):
    return " · ".join(f"[REQ-{code}](../requirements/coverage.md#req-{code})" for code in ids.split())


def modules(sources, result):
    choices = decisions(MODULES, decision_rows())
    groups = defaultdict(list)
    reverse = defaultdict(set)
    edges = defaultdict(list)
    for name, folder in MODULES.items():
        groups[module_page(name, folder)].append(name)
        for scope, dependency in project_references(read(f"{folder}/build.gradle")):
            if dependency not in MODULES:
                raise ValueError(f"{name}의 미등록 의존성 {dependency}")
            edges[name].append(f"{scope}→{dependency}")
            reverse[dependency].add(name)
    assigned = set()
    for group, names in groups.items():
        rows = ["직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. "
                "실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다."]
        for name in names:
            folder = MODULES[name]
            action, ids, reason = choices[name]
            indirect = indirect_consumers(name, reverse)
            rows.extend(["", f"## {name}", "", link(folder + "/build.gradle", folder),
                         f"- **{action}** · {reason} {requirement_links(ids)}",
                         "- 사용 " + (", ".join(edges[name]) or "없음"),
                         "- 참조 " + (", ".join(sorted(reverse[name])) or "없음"),
                         "- 간접 소비자 " + (", ".join(sorted(indirect)) or "없음")])
            for label, kind in [("구현", "main"), ("검사", "test")]:
                files = [p for p in sources if p.startswith(f"{folder}/src/{kind}/java/")]
                assigned.update(files)
                if files:
                    rows.append(f"- {label} {len(files)}개 " + " · ".join(link(p, Path(p).stem) for p in files))
        result[group + ".md"] = doc(page_title(group) + " 모듈", rows)
    if assigned != set(sources):
        raise ValueError(f"소속 미확인 {set(sources) - assigned}")
    return groups, sum(map(len, edges.values()))


def data(sources, result):
    tables = defaultdict(list)
    bases = {Path(p).stem: p for p, text in sources.items()
             if "/src/main/" in p and "@MappedSuperclass" in text}
    for p, text in sources.items():
        if "/src/main/java/" not in p or not re.search(r"@Entity\b", text):
            continue
        table = first(r'@Table\s*\(\s*name\s*=\s*"([^"]+)"', text)
        if table == "—":
            raise ValueError(f"테이블명 확인 필요 {p}")
        tables[table].append((p, text))
    for domain in DOMAINS:
        rows = ["`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. "
                "실제 제약과 정밀도는 원본과 DB에서 대조한다."]
        for table, items in sorted(tables.items()):
            if not OWNERS[items[0][0].partition("/src/")[0]].startswith(f"now-{domain}-"):
                continue
            rows.extend(["", "## " + table, ""])
            for path, text in items:
                fields = []
                parents = []
                parent = first(r"\bextends\s+(\w+)", text)
                while parent in bases and parent not in parents:
                    parents.append(parent)
                    inherited = sources[bases[parent]]
                    text += "\n" + inherited
                    parent = first(r"\bextends\s+(\w+)", inherited)
                for match in re.finditer(r'@Column\s*\(([^)]*)\)', text):
                    args = match[1]
                    col = first(r'name\s*=\s*"([^"]+)"', args)
                    before = text[:match.start()].rsplit(";", 1)[-1]
                    size = first(r'length\s*=\s*(\d+)', args, "")
                    kind = first(r'(?:private|protected|public)\s+([a-zA-Z0-9_.<>\[\]]+)\s+\w+\s*[;=]', text[match.end():])
                    fields.append(("#" if re.search(r"@Id\b", before) else "") + col
                                  + ("!" if re.search(r"nullable\s*=\s*false", args) else "")
                                  + ":" + kind + (f"({size})" if size else ""))
                schema = first(r'@Table\s*\([^)]*?schema\s*=\s*"([^"]+)"', text, "미지정")
                rows.append("- " + link(path, OWNERS[path.partition("/src/")[0]] + "/" + Path(path).stem)
                            + " · 스키마 " + schema + " · " + " ".join(fields))
                if parents:
                    rows.append("  - 상속 " + " → ".join(link(bases[name], name) for name in parents))
                for kind, args in re.findall(r"@(Index|UniqueConstraint|JoinColumn)\s*\(([^)]*)\)", text):
                    rows.append("  - `" + kind + " " + " ".join(args.split()) + "`")
        result[f"db-{domain}.md"] = doc(domain + " 저장 구조", rows)
    return tables


def features(paths, sources, tables, result):
    schemas = defaultdict(list)
    extra = []
    owners = defaultdict(list)
    for path in paths:
        if not path.endswith(".graphqls"):
            continue
        if "/src/main/resources/graphqlall/" not in path:
            extra.append(link(path))
            continue
        owners[OWNERS[path.partition("/src/")[0]]].append(link(path))
        body = re.sub(r"#[^\n]*", "", read(path))
        for kind, group in re.findall(r"(?:extend\s+)?type\s+(Query|Mutation)\s*\{([^}]*)}", body):
            for key, arguments, target in re.findall(r"^\s*(\w+)\s*(\([^)]*\))?\s*:\s*(\w+)", group, re.M):
                if arguments and key == "authenticate":
                    schemas["LoginAuthenticate"].append((kind, key, path, group.strip()))
                    continue
                if target == "Boolean":
                    continue
                fields = first(r"\btype\s+" + target + r"\s*\{([^}]*)}", body, "")
                if not fields or not target.endswith(kind):
                    raise ValueError(f"필드 선언 확인 필요 {target}")
                schemas[target.removesuffix(kind)].append((kind, key, path, " ".join(fields.split())))
    result["schema.md"] = doc("GraphQL 파일 구분", [
        "서버 기본 진입점 " + link(COMMON + "graphqlall/root.schema.graphqls") + " · " +
        link(COMMON + "graphqlall/common.graphqls"),
        "루트의 Query.isAlive와 Mutation.alive 외 업무 필드는 도메인 기능표에서 찾는다.",
        "", "## 배포 모듈별 스키마", "",
        *[f"- {name} · {len(files)}개 · " + " · ".join(files) for name, files in sorted(owners.items())],
        *(["", "## 기본 경로 밖의 스키마", "", *["- " + item for item in extra]] if extra else [])])
    models = {Path(items[0][0]).stem.removesuffix("Entity"): t for t, items in tables.items()}
    names = sorted(set(models) | set(schemas))
    for domain in DOMAINS:
        rows = ["같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다."]
        for name in names:
            if name != domain.capitalize() and not (name.startswith(domain.capitalize()) and name[len(domain):len(domain)+1].isupper()):
                continue
            rows.extend(["", "## " + name, ""])
            if name in models:
                t = models[name]
                rows.append(f"- 저장 [{t}](db-{domain}.md#{t})")
            for kind, key, path, fields in schemas[name]:
                rows.append(f"- {link(path, kind + '.' + key)} `{fields}`")
            classes = {name, name + "Service", "Default" + name + "Service", name + "Repository",
                       name + "JPAdapterRepository", name + "JPARepository", name + "EventListener",
                       name + "Validator", name + "QueryGqlController", name + "MutationGqlController",
                       name + "MutationController", name + "GqlService", "Default" + name + "GqlService"}
            files = [p for p in sources if Path(p).stem in classes and "/src/main/" in p]
            files.extend(p for p, text in sources.items()
                         if p.endswith("CrudConfiguration.java") and f"default{name}GqlService(" in text)
            tests = [p for p in sources if name in Path(p).stem and "/src/test/" in p]
            if files:
                rows.append("- 구현 " + " · ".join(link(p, Path(p).stem) for p in files))
            for p in files:
                if Path(p).stem == "Default" + name + "Service":
                    methods = re.findall(r"^    public [\w.,<>? \[\]]+ (\w+)\(", sources[p], re.M)
                    if methods:
                        rows.append("- ★ " + ", ".join(dict.fromkeys(methods)))
            if tests:
                rows.append("- 이름이 겹치는 검사 " + " · ".join(link(p, Path(p).stem) for p in tests))
        result[domain + ".md"] = doc(domain + " 기능별 진입점", rows)
    for name in names:
        if not any(f"\n## {name}\n" in result[d + ".md"] for d in DOMAINS):
            raise ValueError(f"미분류 {name}")
    return len(names), sum(map(len, schemas.values()))


def screens(paths, result):
    registry = "ui/runtime/src/data/screens.json"
    layouts = "ui/runtime/src/data/surfaces.json"
    pages = json.loads(read(registry))
    messages = json.loads(read(layouts))
    rows = [link(registry, "화면 선언") + " · " + link(layouts, "A2UI 메시지")]
    seen = set()
    for page in pages:
        route, view = page["route"], page["view"]
        if route in seen or messages[route]["createSurface"]["surfaceId"] != route:
            raise ValueError(route)
        seen.add(route)
        widgets = ", ".join(w["id"] for w in page["widgets"])
        rows.extend(["", f"## {route}", "", f"- {view} · {page['title']} · {page['flow']}",
                     f"- 작업 {page['operation']} · 위젯 {widgets}"])
    if seen != set(messages) or len({p["view"] for p in pages}) != len(seen):
        raise ValueError("화면 등록 불일치")
    result["ui.md"] = doc("관리자 화면", rows)
    return len(seen)


def web(paths, sources, result):
    routes = ["클래스와 메서드에 나타나는 Spring MVC 매핑을 선언 순서대로 모았다. 상위 클래스, 설정값, "
              "보안 필터와 동적으로 연결되는 경로는 실제 요청으로 확인한다."]
    for path, source in sources.items():
        if "/src/main/" not in path:
            continue
        matches = re.findall(r"@((?:Request|Get|Post|Put|Delete|Patch)Mapping)\b(?:\s*\(([^)]*)\))?", source)
        if matches:
            routes.extend(["", "## " + Path(path).stem, "", link(path)])
            routes.extend("- `" + name + " " + " ".join(args.split()).replace("`", "") + "`"
                          for name, args in matches)
    result["http.md"] = doc("HTTP 진입점", routes)
    files = defaultdict(list)
    for p in paths:
        if p.startswith(("ui/runtime/", "ui/catalog/")) and p.endswith((".js", ".ts", ".tsx", ".json", ".cjs", ".mjs", ".css", ".expr")):
            files[p.rsplit("/", 1)[0]].append(link(p))
    rows = ["ui/runtime과 ui/catalog 아래 경로로 찾는다. 등록 화면과 실제 URL은 [화면표](ui.md)를 사용한다."]
    for folder, items in sorted(files.items()):
        rows.extend(["", "## " + folder, "", " · ".join(items)])
    result["client.md"] = doc("프런트엔드 구현과 테스트", rows)


def source_files():
    paths = subprocess.check_output(
        ["git", "ls-files", "-z", "-co", "--exclude-standard", "--deduplicate", "--",
         "platform", "components", "adapters", "ui", "solutions", "tools"],
        cwd=ROOT, encoding="utf-8"
    ).strip("\0").split("\0")
    # 외부 소비자 컴파일 예제는 자체 settings.gradle을 가진 독립 빌드다.
    return sorted(p for p in paths if (ROOT / p).is_file()
                  and not p.startswith("tools/verification/consumer-compile-check/"))


def generate():
    paths = source_files()
    sources = {p: strip_comments(read(p)) for p in paths if re.search(r"/src/(main|test)/java/.+\.java$", p)}
    result = {}
    groups, edges = modules(sources, result)
    tables = data(sources, result)
    features_count, roots = features(paths, sources, tables, result)
    pages = screens(paths, result)
    web(paths, sources, result)
    summary = (f"모듈 {sum(map(len, groups.values()))} · 직접 의존 선언 {edges} · Java 파일 {len(sources)} · "
               f"저장 테이블명 {len(tables)} · 기능 {features_count} · GraphQL 업무 루트 필드 {roots} · 화면 {pages}")
    rows = [summary, "", "## 업무별 조회", "", "| 모듈 | 기능·API | 저장 구조 |", "|---|---|---|"]
    for domain in DOMAINS:
        rows.append(f"| [{page_title('now-' + domain)}](now-{domain}.md) | [{domain}]({domain}.md) | [매핑](db-{domain}.md) |")
    rows.extend(["", "## 나머지 구성", "", "[화면](ui.md) · [프런트](client.md) · [HTTP](http.md) · [스키마](schema.md) · " +
                 " · ".join(f"[{page_title(g)}]({g}.md)" for g in sorted(groups) if g[4:] not in DOMAINS)])
    rows += ["", "## 설계 판단과 회귀 확인", "",
             "모듈별 요구 링크에서 검증한 조건과 시험을 찾는다. 간접 소비자는 선언된 의존성을 거꾸로 추적한 영향 후보이다. "
             "조건에 연결되지 않은 실행 경로와 배포 구성은 미확인이다.", ""]
    for action, ids, target, reason in decision_rows():
        if action == "폐기":
            rows.append(f"- **{action}** · {target} · {reason} {requirement_links(ids)}")
    result["index.md"] = "# 현재 코드 색인\n\n[시작](../guide/README.md) · atlas.py가 생성함\n\n" + "\n".join(rows) + "\n"
    return result, summary


def generated_text(path, text):
    """기존 메타데이터를 유지하고 새 참조 문서에만 기본 메타데이터를 만든다."""
    if path.exists() or path.name == "index.md":
        return okf.preserve(path, text)
    title = text.splitlines()[0].removeprefix("# ")
    return ("---\ntype: Reference\n"
            f"title: {json.dumps(title, ensure_ascii=False)}\n"
            f"description: {json.dumps(title + '의 현재 코드 색인.', ensure_ascii=False)}\n"
            "tags: [code-index]\n---\n\n" + text)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("key", nargs="?", help="업무명, 기능명, 테이블명, 모듈명 또는 화면 경로")
    scope = parser.add_mutually_exclusive_group()
    scope.add_argument("--all", action="store_true", help="등록된 전체 업무 도메인 선택")
    scope.add_argument("--domain", type=str.casefold, help="업무 도메인 선택")
    actions = parser.add_mutually_exclusive_group()
    actions.add_argument("--write", action="store_true", help="ref 안의 생성 문서만 갱신")
    actions.add_argument("--list", action="store_true", help="등록 업무와 별칭 조회")
    actions.add_argument("--quick", action="store_true", help="업무별 빠른 검사")
    actions.add_argument("--verify", action="store_true", help="업무별 회귀 검사")
    parser.add_argument("--offline", action="store_true", help="Gradle 로컬 의존성만 사용")
    options = parser.parse_args()
    if options.write and (options.key or options.domain or options.all):
        parser.error("색인 갱신과 업무 조회는 별도로 실행하세요.")
    import business_tasks
    try:
        status = business_tasks.dispatch(options, MODULES)
    except (ValueError, KeyError, OSError) as error:
        parser.error(str(error))
    # 기존 화면 경로로 조회하면 업무 정보와 원래 화면 색인을 함께 제공한다.
    if status is not None and not (
        options.key and options.key.isascii() and not (options.domain or options.quick or options.verify or options.list)
    ):
        return status
    if options.key:
        count = 0
        for path in sorted(OUT.glob("*.md")):
            for part in read(path).split("\n## ")[1:]:
                heading = part.splitlines()[0]
                if options.key.casefold() in (heading.casefold(), MODULES.get(heading, "").casefold()):
                    print(path.name, re.sub(r"\[([^]]+)]\([^)]+\)", r"\1", part.strip()))
                    count += 1
        return 0 if count or status == 0 else 1
    result, summary = generate()
    print(summary)
    if options.write:
        OUT.mkdir(exist_ok=True)
        for name, text in result.items():
            path = OUT / name
            path.write_text(generated_text(path, text), encoding="utf-8", newline="")
    changed = {name for name, text in result.items()
               if not (OUT / name).exists() or okf.body(read(OUT / name)) != text}
    changed.update(p.name for p in OUT.glob("*.md") if p.name not in result)
    if changed:
        raise SystemExit("색인 불일치 " + ", ".join(sorted(changed)))


if __name__ == "__main__":
    raise SystemExit(main())
