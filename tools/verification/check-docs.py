"""문서 유무와 무관하게 빌드 입력과 회귀 계약을 검사하고 새 개발 문서가 있으면 색인까지 검증한다."""
from collections import Counter
import json
import os
import re
from pathlib import Path
import subprocess
import sys

import graphql
import jsonschema
from markdown_it import MarkdownIt

import docs_contracts as contracts

ROOT = Path(__file__).resolve().parents[2]
A2UI = Path("ui/runtime")
GUIDE = Path("docs/now-gen")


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
        if not GUIDE.exists() and not Path("docs/manual/now-gen.html").exists():
            return 0
        subprocess.run([sys.executable, "-B", "-X", "utf8", str(GUIDE / "audit.py")], check=True)
        subprocess.run([sys.executable, "-B", "tools/verification/acceptance.py"], check=True)
        self.java = {Path(p).name for p in self.files if p.endswith(".java")}
        self.subprojects = set(self.modules)
        self.scopes = {"-".join(name.split("-")[:2]) for name in self.modules if name.startswith("now-")}
        # 관리자 최소판처럼 별도 프로젝트 없이 발행하는 구성도 실제 선언으로 확인한다.
        self.subprojects.update(re.findall(
            r"""(?m)^\s*artifactId\s*=\s*['"]([\w-]+)['"]""", read(contracts.SERVER + "/build.gradle")
        ))
        markdown = MarkdownIt().enable("table")
        pages = list(GUIDE.rglob("*.md"))
        for path in pages:
            body = read(path)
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
