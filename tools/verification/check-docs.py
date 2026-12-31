"""문서 유무와 무관하게 빌드 입력과 회귀 계약을 검사하고 새 개발 문서가 있으면 색인까지 검증한다."""
from collections import Counter
import json
import os
import re
from pathlib import Path
import subprocess
import sys
import yaml

import graphql
import jsonschema
from markdown_it import MarkdownIt

import docs_contracts as contracts
import okf

ROOT = Path(__file__).resolve().parents[2]
A2UI = Path("ui/runtime")
GUIDE = Path("docs")


class MetadataLoader(yaml.SafeLoader):
    """중복 키를 허용하지 않는 저장소 메타데이터 로더."""

    # PyYAML의 YAML 1.1 전용 불리언(on/off/yes/no)·날짜 변환을 피한다.
    yaml_implicit_resolvers = {
        char: [(tag, pattern) for tag, pattern in entries
               if tag not in ("tag:yaml.org,2002:bool", "tag:yaml.org,2002:timestamp")]
        for char, entries in yaml.SafeLoader.yaml_implicit_resolvers.items()
    }

    def construct_mapping(self, node, deep=False):
        keys = set()
        for key_node, _ in node.value:
            key = self.construct_object(key_node, deep=deep)
            if not isinstance(key, str) or key in keys:
                raise ValueError(f"중복되거나 문자열이 아닌 YAML 키: {key}")
            keys.add(key)
        return super().construct_mapping(node, deep=deep)


MetadataLoader.add_implicit_resolver(
    "tag:yaml.org,2002:bool", re.compile(r"^(?:true|True|TRUE|false|False|FALSE)$"), list("tTfF")
)


def check_okf(review, pages, okf):
    """OKF 전체 SDK가 아니라 이 문서 묶음의 작성 계약만 검사한다."""
    root_index = GUIDE / "index.md"
    if root_index not in pages:
        review.error(root_index, 1, "OKF 묶음 색인 누락")
    for path in pages:
        try:
            envelope, body = okf.split(okf.read(path))
            reserved = path.name in ("index.md", "log.md")
            if reserved and path != root_index and envelope:
                raise ValueError("하위 index.md와 log.md에는 frontmatter를 쓰지 않음")
            if not reserved or path == root_index:
                if not envelope:
                    raise ValueError("YAML frontmatter 누락")
                source = "".join(envelope.splitlines(keepends=True)[1:-1])
                data = yaml.load(source, Loader=MetadataLoader)
                if not isinstance(data, dict):
                    raise ValueError("YAML frontmatter는 매핑이어야 함")
                fields = ("title", "description") if reserved else ("type", "title", "description")
                for field in fields:
                    if not isinstance(data.get(field), str) or not data[field].strip():
                        raise ValueError(f"비어 있지 않은 문자열 {field} 필요")
                if path == root_index:
                    node = yaml.compose(source, Loader=MetadataLoader)
                    version = next((v for k, v in node.value if k.value == "okf_version"), None)
                    if data.get("okf_version") != "0.3" or version is None or version.style not in ("'", '"'):
                        raise ValueError('okf_version: "0.3" 필요')
                elif not isinstance(data.get("tags"), list) or any(
                    not isinstance(tag, str) or not tag.strip() for tag in data["tags"]
                ):
                    raise ValueError("tags는 비어 있지 않은 문자열의 목록이어야 함")
            if path.name == "index.md" and (
                not re.search(r"(?m)^#{1,6} .+", body) or not re.search(r"\[[^]]+\]\([^)]+\)", body)
            ):
                raise ValueError("index.md에는 제목과 문서 링크 목록이 필요")
            if path.name == "log.md":
                from datetime import date
                for heading in re.findall(r"(?m)^## (.+)$", body):
                    if not re.fullmatch(r"\d{4}-\d{2}-\d{2}", heading):
                        raise ValueError("log.md 날짜 제목은 YYYY-MM-DD")
                    date.fromisoformat(heading)
        except (ValueError, yaml.YAMLError) as exc:
            review.error(path, 1, str(exc))


def read(path):
    return Path(path).read_text(encoding="utf-8-sig")


class Review:
    def __init__(self):
        names = subprocess.check_output(
            ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard"]
        ).decode().strip("\0").split("\0")
        self.files = {p for p in names if p and Path(p).is_file()}
        self.modules = contracts.read_modules()
        self.count = Counter()
        self.errors = []
        self.samples = [(contracts.QUERIES, line, query) for line, query in contracts.rows(contracts.QUERIES)]

    def error(self, path, line, message):
        self.errors.append(f"{path}:{line}: {message}")

    def guide(self):
        if not (GUIDE / "guide/README.md").is_file() and not (GUIDE / "manual/now-gen.html").is_file():
            return 0
        pages = [p for p in GUIDE.rglob("*.md")
                 if okf.visible(p, GUIDE) and p.resolve().is_relative_to(GUIDE.resolve())]
        check_okf(self, pages, okf)
        subprocess.run([sys.executable, "-B", "-X", "utf8", str(GUIDE / "tools/audit.py")], check=True)
        subprocess.run([sys.executable, "-B", "tools/verification/acceptance.py"], check=True)
        self.java = {Path(p).name for p in self.files if p.endswith(".java")}
        self.subprojects = set(self.modules)
        self.scopes = {"-".join(name.split("-")[:2]) for name in self.modules if name.startswith("now-")}
        # 관리자 최소판처럼 별도 프로젝트 없이 발행하는 구성도 실제 선언으로 확인한다.
        self.subprojects.update(re.findall(
            r"""(?m)^\s*artifactId\s*=\s*['"]([\w-]+)['"]""", read(contracts.SERVER + "/build.gradle")
        ))
        markdown = MarkdownIt().enable("table")
        for path in pages:
            original = read(path)
            try:
                envelope, body = okf.split(original)
            except ValueError:
                continue
            # 본문만 파싱하되 기존 계약 오류의 원본 행 번호는 유지한다.
            body = "\n" * envelope.count("\n") + body
            history = set(contracts.historical_lines(body, 0))
            for token in markdown.parse(body):
                if token.type != "inline":
                    continue
                line = token.map[0] + 1
                for item in token.children:
                    if item.type == "code_inline" and line not in history:
                        contracts.java_reference(self, path, line, item.content)
                        contracts.module_reference(self, path, line, item.content)
        return len(pages)

    def graphql_examples(self):
        roots = [Path(folder, "src/main/resources") for folder in self.modules.values()]
        schemas = sorted(p for root in roots for name in ("graphqlall", "graphqlcstm")
                         for p in (root / name).rglob("*.graphqls"))
        documents = [graphql.parse(graphql.Source(read(p), p.as_posix())) for p in schemas]
        schema = graphql.build_ast_schema(graphql.concat_ast(documents))
        for err in graphql.validate_schema(schema):
            source = err.source.name if err.source else contracts.GRAPHQL_DOC
            self.error(source, err.locations[0].line if err.locations else 1, err.message)
        contracts.graphql_table(self, schema)
        if not self.samples:
            self.error(contracts.QUERIES, 1, "no GraphQL examples found")
        for path, line, query in self.samples:
            try:
                for err in graphql.validate(schema, graphql.parse(query)):
                    self.error(path, line, err.message)
            except graphql.GraphQLError as err:
                self.error(path, line, err.message)
        self.count["schemas"] = len(schemas)

    def a2ui(self):
        subprocess.run(["node", "--no-warnings", "tools/verification/export-a2ui-catalog.mjs", "--check"],
                       check=True)
        catalog = json.loads(read(A2UI.parent / "catalog" / "a2ui-admin.catalog.json"))
        fixtures = A2UI / "test/fixtures/a2ui"
        examples = sorted(fixtures.glob("*.page.json"))
        for missing in {"hr-dept-user.page.json", "independent.page.json", "workspace.page.json"} - {p.name for p in examples}:
            self.error(fixtures / missing, 1, "missing A2UI example")
        for p in examples:
            data = json.loads(read(p))
            schema = catalog["pageSchema" if "format" in data else "templateSchema"]
            validator = jsonschema.Draft202012Validator(schema)
            for err in validator.iter_errors(data):
                self.error(p, 1, f"{err.json_path}: {err.message[:180]}")
            for widget in data.get("widgets", []):
                if widget.get("component") not in catalog["components"]:
                    self.error(p, 1, f"unknown component {widget.get('component')}")
                if "dataSource" in widget and widget["dataSource"] not in catalog["dataSources"]:
                    self.error(p, 1, f"unknown data source {widget['dataSource']}")
        self.count["examples"] = len(examples)
        self.count["screens"] = len(catalog["pages"])

    def run(self):
        pages = self.guide()
        contracts.skill_manual(self)
        contracts.dbml(self, contracts.runtime(self))
        contracts.cache_settings(self)
        self.graphql_examples()
        self.a2ui()
        for error in self.errors:
            print(error, file=sys.stderr)
        print(f"pages={pages} modules={len(self.modules)} graphql={len(self.samples)} "
              f"{dict(self.count)} errors={len(self.errors)}")
        return int(bool(self.errors))


if __name__ == "__main__":
    os.chdir(ROOT)
    sys.exit(Review().run())
