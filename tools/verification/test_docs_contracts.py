"""문서 계약 검사의 정상·오류 사례. 실제 문서나 소스 파일은 수정하지 않는다."""
from collections import Counter
from types import SimpleNamespace
import json
import unittest
from unittest.mock import patch

import graphql

import docs_contracts as checks


class ContractTests(unittest.TestCase):
    def setUp(self):
        self.errors = []
        self.files = {}
        self.review = SimpleNamespace(count=Counter(), files=self.files, modules={}, java=set(),
                                      error=lambda path, line, msg: self.errors.append(msg))
        mock = patch.object(checks, "read", side_effect=self.files.__getitem__)
        mock.start()
        self.addCleanup(mock.stop)

    def test_new_skills_require_usage_and_result_in_manual(self):
        """새 스킬을 도구별로 발견해 등록 누락과 비어 있는 사용 예시를 검출한다."""
        manual = checks.SKILLS
        source = ".agents/skills/check-price/SKILL.md"
        tool = ".opencode/skills/list-orders/SKILL.md"
        self.files[source] = "---\nname: check-price\n---\n"
        self.files[tool] = "---\nname: list-orders\n---\n"
        self.files[manual] = json.dumps([source, "check-price", "가격 검사", "", "검토 목록"])
        checks.skill_manual(self.review)
        self.assertEqual(len(self.errors), 2)
        self.assertIn("check-price", self.errors[0])
        self.assertIn("list-orders", self.errors[1])
        self.errors.clear()
        self.files[manual] = "\n".join([
            json.dumps([source, "check-price", "가격 검사", "$check-price now-hr", "검토 목록"]),
            json.dumps([tool, "list-orders", "주문 조회", "list-orders로 오늘 주문 조회", "조회 결과"]),
        ])
        checks.skill_manual(self.review)
        self.assertEqual(self.errors, [])

    def test_skill_manual_rejects_stale_names_and_duplicate_entries(self):
        """원본 이름 변경, 중복 등록과 삭제된 스킬이 남은 표를 구분한다."""
        source = ".agents/skills/price/SKILL.md"
        self.files[source] = "---\nname: price\n---\n"
        row = json.dumps([source, "old", "가격 점검", "$old", "결과"]) + "\n"
        self.files[checks.SKILLS] = row * 2 + row.replace(source, ".agents/skills/gone/SKILL.md")
        checks.skill_manual(self.review)
        for word in ("expected price", "duplicate", "unexpected"):
            self.assertTrue(any(word in error for error in self.errors), self.errors)

    def test_table_rejects_duplicate_missing_and_changed_rows(self):
        """같은 키의 중복, 누락과 값 변경을 모두 보고한다."""
        checks.compare(self.review, "doc", {"a": 1, "b": 2}, [(5, "a", 0), (6, "a", 1)])
        self.assertEqual(self.errors, ["a: expected 1, got 0", "duplicate a", "missing b: expected 2"])

    def test_registry_rejects_aliases_and_duplicate_ids(self):
        """같은 ID 또는 같은 디렉터리를 중복 등록해도 모듈을 하나로 취급하지 않는다."""
        for text in ['{"api":"components/a/api","api":"components/b/api"}',
                     '{"first":"platform/core","second":"platform/core"}',
                     '{"outside":"../outside"}', '{}']:
            self.files["gradle/modules.json"] = text
            with self.assertRaises(ValueError):
                checks.read_modules()

    def test_flat_ids_resolve_to_nested_directories(self):
        """실제 프로젝트 ID로 구현을 찾고 테스트 전용 경로를 운영 범위에서 제외한다."""
        self.review.modules = {
            "now-admin-mvc-server": checks.SERVER, "now-hr-starter": "components/organization/starter",
            "now-hr-application": "components/organization/application", "test-support": "tools/verification/http",
        }
        for path in self.review.modules.values():
            self.files[path + "/build.gradle"] = ""
        self.files[checks.SERVER + "/build.gradle"] = (
            "sharedRuntimeOnly project(':now-hr-starter')\ntestImplementation project(':test-support')")
        self.files["components/organization/starter/build.gradle"] = (
            'runtimeOnly project(":now-hr-application")')
        self.files[checks.MODULES] = "\n".join(json.dumps([path + "/build.gradle", label])
            for path, label in zip(self.review.modules.values(), checks.SCOPES))
        self.files[checks.RUNTIME_DOC] = "\n".join(
            json.dumps(row) for row in [
                ["components", "2", "0", "1", "1", "0"], ["solutions", "1", "1", "0", "0", "0"],
                ["tools", "1", "0", "0", "0", "1"], ["합계", "4", "1", "1", "1", "1"]])
        expected = set(self.review.modules.values()) - {"tools/verification/http"}
        self.assertEqual(checks.runtime(self.review), expected)
        self.assertFalse(self.errors)
        self.files[checks.SERVER + "/build.gradle"] += "\nimplementation project(':unregistered')"
        checks.runtime(self.review)
        self.assertIn("unknown project unregistered", self.errors)

    def test_optional_starter_checks_only_its_own_runtime_mapping(self):
        """독립 스타터가 참조하는 저장소는 DBML과 대조하되 관리자 조립과 무관한 모듈은 포함하지 않는다."""
        starter = "components/chat/starter"
        storage = "components/chat/persistence-jpa"
        other = "components/other/persistence-jpa"
        graph = {checks.SERVER: {"base"}, starter: {storage, other}, storage: set(), other: set()}
        scopes = checks.project_scopes(set(graph) | {"base"}, graph)
        self.assertEqual(scopes[storage], "미포함")
        self.assertEqual(checks.dbml_projects(scopes, graph), {checks.SERVER, "base", storage})
        graph[starter].remove(storage)
        self.assertNotIn(storage, checks.dbml_projects(scopes, graph))

    def test_runtime_counts_transitive_project_once(self):
        """순환 의존성이 있어도 직접 참조를 우선하고 프로젝트마다 한 번만 집계한다."""
        graph = {checks.SERVER: {"a", "b"}, "a": {"b", "c"}, "b": {"c"}, "c": {"a"}}
        result = checks.project_scopes(set(graph) | {"tool"}, graph)
        self.assertEqual(result, {checks.SERVER: "실행점", "a": "직접", "b": "직접",
                                  "c": "간접", "tool": "미포함"})

    def test_java_class_and_method(self):
        """프로젝트 타입과 메서드 표기에서 제거된 클래스명을 검출한다."""
        self.review.java.add("DefaultEventHistoryService.java")
        for name in ("DefaultEventHistoryService.add", "ShareEventHistoryService.add", "HrUser"):
            checks.java_reference(self.review, "test.md", 1, name)
        self.assertEqual(self.errors, ["unknown Java type ShareEventHistoryService"])

    def test_module_name_distinguishes_real_and_proposed_projects(self):
        """등록된 모듈과 분리되지 않은 엔티티 모듈을 구분한다."""
        self.review.scopes = {"now-cms"}
        self.review.subprojects = {"now-cms-persistence-jpa"}
        for name in ("now-cms-persistence-jpa", "now-cms-persistence-jpa-entity", "now-cms"):
            checks.module_reference(self.review, "doc.md", 1, name)
        self.assertEqual(self.errors, ["unknown subproject now-cms-persistence-jpa-entity"])

    def test_history_does_not_exempt_live_text(self):
        """과거 기록 블록 바깥의 현행 설명은 검사 대상으로 남긴다."""
        text = "before\n<details>\n<summary>작성 당시 배경</summary>\nold\n</details>\nafter"
        self.assertEqual(list(checks.historical_lines(text, 4)), [6, 7, 8, 9])

    def test_cache_key_and_default_are_literal(self):
        """설정 키의 특수 문자나 기본값이 바뀐 경우를 검출한다."""
        self.files[checks.CACHE_CONFIG] = (
            '@Bean("sampleCache")\n    Cache factory() {\n'
            '        int maxSize = env.getProperty("{cache.limit", Integer.class, 60);\n    }'
        )
        self.files[checks.CACHE_DOC] = json.dumps(["sampleCache", "maxSize", "cache.limit", "1000"])
        checks.cache_settings(self.review)
        self.assertIn("expected ('{cache.limit', '60')", self.errors[0])
        self.errors.clear()
        self.files[checks.CACHE_DOC] = json.dumps(["sampleCache", "maxSize", "{cache.limit", "60"])
        checks.cache_settings(self.review)
        self.assertFalse(self.errors)

    def test_shared_cache_policy_checks_each_bean_and_default(self):
        """공통 설정의 한 필드가 바뀌면 이를 사용하는 각 빈의 키와 기본값을 확인한다."""
        self.files[checks.CACHE_CONFIG] = (
            '@ConfigurationProperties("solid")\n'
            '    public record SolidProperties(Map<String, Long> cache) {}\n'
            '    @Bean("userCache")\n    Cache userCache() {\n'
            '        return solid("hr.user", HrUserSolidCache::new);\n    }\n'
            '    @Bean("roleCache")\n    Cache roleCache() {\n'
            '        return solid("am.role", GROUP);\n    }\n'
            '    int maxSize = Math.toIntExact(setting(name, "max.size", 60));'
        )
        self.files[checks.CACHE_DOC] = json.dumps(["userCache", "maxSize", "solid.cache.hr.user.max.size", "90"])
        checks.cache_settings(self.review)
        self.assertIn("expected ('solid.cache.hr.user.max.size', '60')", self.errors[0])
        self.assertIn("missing ('roleCache', 'maxSize')", self.errors[1])

    def test_graphql_checks_root_and_controller(self):
        """스키마에 없는 필드와 잘못 연결한 컨트롤러를 검출한다."""
        project = "now-am-graphql"
        self.review.modules[project] = "components/authorization/graphql"
        java = self.review.modules[project] + "/src/main/java/Query.java"
        self.files[java] = '@QueryMapping(name = "amRole")'
        source = graphql.Source("type Query { amRole: String }", "schema/am/role.graphqls")
        schema = graphql.build_schema(source)
        doc = json.dumps(["amRole", "now-am", "schema/am/role.graphqls", java, "—"])
        self.files[checks.GRAPHQL_DOC] = doc
        checks.graphql_table(self.review, schema)
        self.assertFalse(self.errors)
        self.files[checks.GRAPHQL_DOC] = doc.replace("amRole", "getAmRole")
        checks.graphql_table(self.review, schema)
        self.assertIn("unexpected getAmRole", self.errors)
        self.errors.clear()
        self.files[checks.GRAPHQL_DOC] = doc.replace("Query.java", "Mutation.java")
        checks.graphql_table(self.review, schema)
        self.assertIn("Query.java", self.errors[0])

    def test_dbml_covers_optional_module(self):
        """업무별 선택 설치 모듈에 있는 변경안도 컬럼 길이를 검사한다."""
        project = "components/organization/approval"
        self.review.modules["now-hr-persistence-jpa"] = "components/organization/persistence-jpa"
        self.review.modules["now-hr-approval"] = project
        self.files[f"{project}/src/main/java/ProposalEntity.java"] = (
            '@Table(name = "proposal")\n@Column(name = "alias", length = 200)'
        )
        self.files["database/dbml/hr.dbml"] = "Table proposal {\n  alias VARCHAR(10)\n}"
        checks.dbml(self.review, {project})
        self.assertEqual(1, self.review.count["tables"])
        self.assertIn("length expected 200", self.errors[0])

    def test_dbml_matches_entity_and_length(self):
        """엔티티와 DBML의 컬럼 길이 차이와 누락을 검출한다."""
        module = "now-hr-persistence-jpa"
        project = "components/organization/persistence-jpa"
        self.review.modules[module] = project
        self.files[f"{project}/src/main/java/UserEntity.java"] = (
            '@Table(name = "users")\n@Column(name = "id", length = 50)\n@Column(name = "name")'
        )
        self.files["database/dbml/hr.dbml"] = "Table users {\n  id VARCHAR(10)\n}"
        checks.dbml(self.review, {project})
        self.assertIn("length expected 50", self.errors[0])
        self.assertIn("missing users.name", self.errors[1])


class ModuleTraceTests(unittest.TestCase):
    """소비자 경로의 순환과 선언 누락을 검사한다."""

    def test_transitive_consumers(self):
        graph = {"core": {"ui", "app"}, "ui": {"app", "plug"}, "app": {"core"}, "plug": {"other"}}
        self.assertEqual({"plug", "other"}, checks.indirect_consumers("core", graph))
        self.assertEqual(set(), checks.indirect_consumers("unknown", graph))

    def test_decisions_are_total_and_unique(self):
        names = {"auth-api", "auth-core", "app"}
        rows = [["유지", "001", "auth-*", "계약"], ["신규", "002", "app", "새 솔루션"]]
        self.assertEqual(names, set(checks.decisions(names, rows)))
        for invalid in (rows[:1], rows + rows, rows + [["개선", "003", "unknown", "누락"]]):
            with self.assertRaises(ValueError):
                checks.decisions(names, invalid)


if __name__ == "__main__":
    unittest.main()
