"""직접 부여의 소스 계약을 기준 DBML부터 관리자 Mutation까지 대조한다."""

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
AM = ROOT / "components/authorization"
FILES = {
    "db": ROOT / "database/dbml/am.dbml",
    "entity": AM / "persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermSubjectEntity.java",
    "dto": AM / "api/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java",
    "sdl": ROOT / "components/authorization/graphql/src/main/resources/graphqlall/am/am.permsubject.graphqls",
    "resolver": AM / ("graphql/src/main/java/com/nowone/am/graphql/controller/"
                      "AmPermSubjectMutationGqlController.java"),
}


def block(source, token):
    return source.split(token, 1)[1].split("}", 1)[0]


def check(db, entity, dto, sdl, resolver):
    table = block(db, "Table now_am_perm_subject {")
    inputs = block(sdl, "input AmPermSubjectInput")
    output = block(sdl, "type AmPermSubject{")
    errors = []
    for name, column, java, sql, gql in (
        ("startTime", "start_time", "Long", "BIGINT", "Long"),
        ("endTime", "end_time", "Long", "BIGINT", "Long"),
        ("permOid", "perm_oid", "String", "VARCHAR", "String"),
        ("subjectOid", "subject_oid", "String", "VARCHAR", "String"),
        ("subjectType", "subject_type", "String", "VARCHAR", "String"),
        ("effectType", "effect_type", "String", "VARCHAR", "String"),
        ("subjectName", "subject_name", "String", "VARCHAR", "String"),
        ("cascadeYn", "cascade_yn", "String", "VARCHAR", "String"),
        ("condCount", "cond_count", "Integer", "INTEGER", "Int"),
    ):
        checks = {
            "DBML": re.search(rf"(?m)^\s*{column}\s+{sql}\b", table),
            "Entity": re.search(rf'@Column\(name = "{column}"[^)]*\)\s+private {java} {name};', entity),
            "DTO": f"private {java} {name};" in block(dto, "class DTO extends"),
            "Input": f"private {java} {name};" in block(dto, "class Input extends"),
            "변환": f".{name}({name})" in block(dto, "public DTO toDTO()"),
            "SDL 출력": re.search(rf"(?m)^\s*{name}:\s*{gql}\s*$", output),
            "SDL 입력": re.search(rf"(?m)^\s*{name}:\s*{gql}\s*$", inputs),
        }
        errors.extend(f"{layer}/{name}" for layer, valid in checks.items() if not valid)
    for field in ("deleteTime", "deleteUser"):
        if field in inputs or field in output:
            errors.append("비공개/" + field)
    for op in ("add", "edit"):
        if f"{op}(input: AmPermSubjectInput): AmPermSubject" not in block(sdl, "type AmPermSubjectMutation"):
            errors.append(op)
    if not all(fragment in resolver for fragment in (
            '@SchemaMapping(typeName = "AmPermSubjectMutation")', '@MutationMapping(name = "amPermSubject")',
            'AbstractBaseMutationGqlController<AmPermSubject.DTO, AmPermSubject.Input, String>',
            'return input.toDTO();')) or "amPermSubject: AmPermSubjectMutation" not in sdl:
        errors.append("Resolver")
    return errors


class GrantContractTest(unittest.TestCase):
    def setUp(self):
        self.sources = {k: p.read_text(encoding="utf-8") for k, p in FILES.items()}

    def test_public_grant_and_exceptions(self):
        self.assertEqual(check(**self.sources), [])
        self.assertIn("deleteUser", self.sources["dto"])
        self.assertIn("condCount: Int", self.sources["sdl"])

    def test_missing_and_mismatched_fields(self):
        for key, old, new, error in (
            ("db", "start_time BIGINT", "start_time INTEGER", "DBML/startTime"),
            ("sdl", "endTime: Long", "", "SDL 입력/endTime"),
            ("dto", ".startTime(startTime)", "", "변환/startTime"),
            ("entity", "Long startTime;", "String startTime;", "Entity/startTime"),
            ("resolver", "return input.toDTO();", "return null;", "Resolver"),
            ("sdl", "condCount: Int", "deleteUser: String", "비공개/deleteUser"),
        ):
            with self.subTest(key=key):
                self.assertIn(error, check(**{**self.sources, key: self.sources[key].replace(old, new)}))
