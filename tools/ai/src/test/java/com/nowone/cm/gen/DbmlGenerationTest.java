package com.nowone.cm.gen;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.dbml.DbmlParser;
import com.nowone.cm.gen.source.SourceGenMain;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.mvc.DbmlGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlMutationControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.JPAEntityGenerator;
import com.nowone.cm.gen.source.generator.mvc.JPAdapterRepositoryGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceDefaultGenerator;
import com.nowone.cm.gen.source.generator.mvc.SqlGenerator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DbmlGenerationTest {
    private static final Path ROOT = Path.of("../..").toAbsolutePath().normalize();
    private final DbmlParser parser = new DbmlParser(ROOT);

    @TempDir
    Path temp;

    @BeforeEach
    void resolveTemporaryRoot() throws IOException {
        // JUnit의 임시 경로에 시스템 링크가 있을 수 있다. 출력 계획의 링크 검사는 그대로 적용한다.
        temp = temp.toRealPath();
    }

    /** 컬럼 설명에 들어간 가짜 키와 URL이 타입·필수 여부·키 판정에 영향을 주지 않는지 확인한다. */
    @Test
    void mapsColumnsFromDbml() throws IOException {
        Path dbml = temp.resolve("demo.dbml");
        Files.writeString(dbml, """
            Table now_demo_book {
              oid VARCHAR(50) [pk]
              item_name varchar(80) [not null, note: 'https://host/path, pk, ] }']
              price bigint [default: 100]
              body text
              data varbinary(512)
              Note: '''
                malicious INVALID [pk]
              '''
              indexes {
                (item_name) [unique]
              }
            }
            """);
        DbmlParser.Schema schema = parser.parse(dbml);
        EntityInfo book = schema.tables().getFirst();
        assertEquals("DemoBook", book.getEntityName());
        assertEquals(5, book.getFieldList().size());
        assertTrue(book.getFieldInfo("oid").isKey());
        FieldInfo name = book.getFieldInfo("itemName");
        assertFalse(name.isKey());
        assertFalse(name.isNullable());
        assertEquals(80, name.getMaxLength());
        assertEquals("Long", book.getFieldType("price"));
        assertTrue(book.getFieldInfo("body").isClob());
        assertEquals("byte[]", book.getFieldType("data"));
        assertEquals(2, schema.warnings().size());
    }

    /** 기존 도메인별 이름과 트리 설정을 유지하는지 일반 테이블과 약어 테이블로 검증한다. */
    @Test
    void retainsExistingConventions() throws IOException {
        List<EntityInfo> cms =
                parser.parse(ROOT.resolve("database/dbml/cms.dbml")).tables();
        assertTrue(cms.stream().anyMatch(e -> e.getEntityName().equals("CmsContentRevision")));
        assertTrue(cms.stream().anyMatch(e -> e.getEntityName().equals("CmsBoard") && e.isTree()));
        assertTrue(cms.stream().anyMatch(e -> e.getEntityName().equals("CmsRoute") && e.isNormal()));
    }

    /** 일반 목록과 트리의 모듈, 등록 경로 및 Express 위젯이 같은 엔티티를 가리키는지 확인한다. */
    @Test
    void generatesAdminModules() throws IOException {
        Path model = temp.resolve("demo.dbml");
        Files.writeString(model, """
                Table now_demo_book_item {
                    id int [pk]
                    item_name varchar(100) [not null]
                }
                Table now_demo_author {
                    oid varchar(50) [pk]
                }
                """);
        Path out = temp.resolve("output");
        String artifacts = "gql_query_js,html_grid_info,html_grid_page,html_page_js,html_js_message";
        Map<String, String> options =
                Map.of("dbmlFile", model.toString(), "artifacts", artifacts, "outputDir", out.toString());
        assertEquals(11, SourceGenMain.run(ROOT, "previewSources", options));
        assertFalse(Files.exists(out));
        assertEquals(11, SourceGenMain.run(ROOT, "generateSources", options));
        Path src = out.resolve("ui/runtime/src");
        String query = Files.readString(src.resolve("info/demo/demo.bookitem.gql.query.js"));
        assertTrue(query.contains("export default function register(innerJS)"));
        assertTrue(query.contains("get('$id: Int!', 'id: $id')"));
        String info = Files.readString(src.resolve("info/demo/demo.bookitem.ui.info.js"));
        assertTrue(info.contains("export default function register(innerJS)"));
        assertTrue(info.contains("itemName: { required: true }"));
        assertTrue(Files.readString(src.resolve("locales/demo_bookitem_en.js")).contains("export default"));
        Path pages = src.resolve("a2ui/pages");
        assertTrue(Files.readString(pages.resolve("demo/demo-book-item.a2ui.js"))
                .contains("new A2GridComponent('DemoBookItem')"));
        assertTrue(Files.readString(pages.resolve("demo/demo-book-item.a2ui.expr"))
                .contains("Grid_DemoBookItem = A2GridUI"));
        String registry = Files.readString(src.resolve("a2ui/pages.js"));
        assertTrue(registry.contains("['admin/adminDemoBookItem', 'demo/demo-book-item.a2ui.js']"));
        assertTrue(registry.contains("['admin/adminDemoAuthor', 'demo/demo-author.a2ui.js']"));
        assertTrue(registry.contains("['admin/adminHrGroup', 'hr/hr-group.a2ui.js']"));
        assertThrows(IOException.class, () -> SourceGenMain.run(ROOT, "generateSources", options));

        Path tree = temp.resolve("tree");
        SourceGenMain.run(
                ROOT,
                "generateSources",
                Map.of("table", "now_hr_group", "artifacts", artifacts, "outputDir", tree.toString()));
        Path js = tree.resolve("ui/runtime/src");
        String treeRegistry = Files.readString(js.resolve("a2ui/pages.js"));
        String screens = Files.readString(ROOT.resolve("ui/runtime/src/data/screens.json"));
        for (JsonElement element : JsonParser.parseString(screens).getAsJsonArray()) {
            JsonObject screen = element.getAsJsonObject();
            String view = screen.get("view").getAsString();
            String route = screen.get("route").getAsString();
            List<String> entries = treeRegistry
                    .lines()
                    .map(String::strip)
                    .filter(line -> line.startsWith("['" + view + "', '"))
                    .toList();
            assertEquals(1, entries.size(), view);
            assertTrue(entries.getFirst().contains("/" + route + ".a2ui.js']"), view);
        }
        assertTrue(treeRegistry.contains("['admin/adminHrGroup', 'hr/hr-group.a2ui.js']"));
        assertTrue(treeRegistry.contains("['admin/adminSelectCompany', 'corp/select-company.a2ui.js']"));
        assertTrue(treeRegistry.contains("['admin/adminLoginInUser', 'login/login-inuser.a2ui.js']"));
        assertTrue(treeRegistry.contains("export const views = validateRegistry(["));
        assertTrue(treeRegistry.contains("export async function loadPage(view)"));
        assertFalse(Files.exists(js.resolve("data/screens.json")));
        assertTrue(Files.readString(js.resolve("a2ui/pages/hr/hr-group.a2ui.js"))
                .contains("new A2TreeComponent('HrGroup')"));
        assertTrue(
                Files.readString(js.resolve("a2ui/pages/hr/hr-group.a2ui.expr")).contains("Tree_HrGroup = A2TreeUI"));
        String treeQuery = Files.readString(js.resolve("info/hr/hr.group.gql.query.js"));
        assertTrue(treeQuery.contains("changeParentOrderHrGroup"));
        assertTrue(treeQuery.contains("${hrGroupProps}"));
        String treeInfo = Files.readString(js.resolve("info/hr/hr.group.ui.info.js"));
        assertTrue(treeInfo.contains("parentName: 'parentOid'"));
        assertTrue(treeInfo.contains("titleName: 'groupName'"));
        assertTrue(treeInfo.contains("const itemStatusKeys"));
        assertTrue(treeInfo.contains("key: true, header: false"));
        assertFalse(treeQuery.contains("window.nowJS"));
    }

    /** URL을 수동 지정한 로그인 화면을 각각 생성해도 JS와 배치가 등록부의 기존 주소를 공유해야 한다. */
    @Test
    void keepsExistingAdminRouteForSeparateArtifacts() throws IOException {
        for (String artifact : List.of("html_grid_page", "html_page_js")) {
            Path out = temp.resolve(artifact);
            SourceGenMain.run(
                    ROOT,
                    "generateSources",
                    Map.of("table", "now_login_in_user", "artifacts", artifact, "outputDir", out.toString()));
            Path pages = out.resolve("ui/runtime/src/a2ui");
            if (artifact.equals("html_grid_page")) {
                assertTrue(Files.exists(pages.resolve("pages/login/login-inuser.a2ui.expr")));
                assertFalse(Files.exists(pages.resolve("pages.js")));
            } else {
                assertTrue(Files.readString(pages.resolve("pages/login/login-inuser.a2ui.js"))
                        .contains("route = 'login-inuser'"));
            }
        }
    }

    /** 모든 업무 모델을 읽어 선택 가능한 템플릿을 검증한다. 미리보기는 디렉터리도 만들지 않아야 한다. */
    @Test
    void previewsEveryDomainWithoutWriting() throws IOException {
        Path out = temp.resolve("preview");
        int count = 0;
        try (Stream<Path> paths = Files.list(ROOT.resolve("database/dbml"))) {
            for (Path dbml :
                    paths.filter(p -> p.toString().endsWith(".dbml")).sorted().toList()) {
                DbmlParser.Schema schema = parser.parse(dbml);
                int tables = schema.tables().size();
                List<String> manual =
                        dbml.getFileName().toString().equals("share.dbml") ? List.of("now_share_message") : List.of();
                assertEquals(manual, schema.manualTables(), dbml.toString());
                try (Stream<String> lines = Files.lines(dbml)) {
                    assertEquals(
                            lines.filter(line -> line.strip().matches("(?i)table\\s+.*"))
                                    .count(),
                            tables + manual.size(),
                            dbml.toString());
                }
                count += tables;
                assertEquals(
                        23 * tables + 1,
                        SourceGenMain.run(
                                ROOT,
                                "previewSources",
                                Map.of("dbmlFile", dbml.toString(), "artifacts", "all", "outputDir", out.toString())),
                        dbml.toString());
            }
        }
        assertTrue(count > 0);
        assertFalse(Files.exists(out));
    }

    /** 저장소의 수동 관리 복합키만 제외한다. 동일 이름의 외부 파일과 직접 선택은 거절한다. */
    @Test
    void excludesOnlyRegisteredManualTable() throws IOException {
        Path source = ROOT.resolve("database/dbml/share.dbml");
        DbmlParser.Schema schema = parser.parse(source);
        assertEquals(List.of("now_share_message"), schema.manualTables());
        assertTrue(
                schema.tables().stream().noneMatch(table -> table.getTableName().equals("now_share_message")));
        assertTrue(schema.warnings().stream().anyMatch(message -> message.contains("now_share_message 수동 관리")));
        Path copy = Files.copy(source, temp.resolve("share.dbml"));
        assertThrows(IllegalArgumentException.class, () -> parser.parse(copy));
        assertThrows(IllegalArgumentException.class, () -> new DbmlParser().parse(source));

        Path out = temp.resolve("manual");
        IllegalArgumentException blocked = assertThrows(
                IllegalArgumentException.class,
                () -> SourceGenMain.run(
                        ROOT, "generateSources", Map.of("table", "now_share_message", "outputDir", out.toString())));
        assertTrue(blocked.getMessage().contains("수동 관리"));
        assertFalse(Files.exists(out));
    }

    /** 수동 관리 모델의 키 순서나 컬럼이 달라져도 임의의 단일 키를 고르지 않는다. */
    @Test
    void rejectsDriftInManualCompositeKey() throws IOException {
        Path directory = Files.createDirectories(temp.resolve("database/dbml"));
        String original = Files.readString(ROOT.resolve("database/dbml/share.dbml"));
        Path file = directory.resolve("share.dbml");
        DbmlParser local = new DbmlParser(temp);
        for (String invalid : List.of(
                original.replace("comp_oid, language_code, message_key", "message_key, language_code, comp_oid"),
                original.replace("language_code VARCHAR(8)", "missing_code VARCHAR(8)"),
                original.replace("message_key VARCHAR(100) [not null]", "message_key VARCHAR(100) [pk]"))) {
            assertNotEquals(original, invalid);
            Files.writeString(file, invalid);
            assertThrows(IllegalArgumentException.class, () -> local.parse(file));
        }
    }

    /** 트리의 oid는 상위 엔티티에서 이미 식별자로 선언한다. 다음 필드가 추가 식별자가 되지 않아야 한다. */
    @Test
    void inheritedTreeKeyDoesNotLeakIntoNextColumn() throws IOException {
        EntityInfo tree = parser.parse(ROOT.resolve("database/dbml/hr.dbml")).tables().stream()
                .filter(EntityInfo::isTree)
                .findFirst()
                .orElseThrow();
        String entity = new JPAEntityGenerator(new SourceInfo("hr", tree), "jpa_entity.txt").generate();
        assertTrue(entity.contains("extends AbstractTreeEntity"));
        assertFalse(entity.contains("@Id"));
    }

    /** DBML의 필수 숫자와 바이너리 대용량 컬럼이 JPA 매핑에서 길이 250 문자열로 축소되지 않아야 한다. */
    @Test
    void keepsNonStringColumnConstraints() throws IOException {
        Path file = temp.resolve("demo.dbml");
        Files.writeString(
                file, "Table now_demo_item {\n oid varchar(50) [pk]\n amount INT [not null]\n payload BLOB\n}");
        EntityInfo item = parser.parse(file).tables().getFirst();
        String entity = new JPAEntityGenerator(new SourceInfo("demo", item), "jpa_entity.txt").generate();
        assertTrue(entity.contains("@Column(name=\"amount\", nullable=false)"));
        assertTrue(entity.contains("import org.hibernate.annotations.JdbcTypeCode;"));
        assertTrue(entity.contains("import org.hibernate.type.SqlTypes;"));
        assertTrue(entity.contains("@JdbcTypeCode(SqlTypes.LONG32VARBINARY)"));
        assertFalse(entity.contains("@Lob"));
        assertTrue(entity.contains("byte[] payload"));
    }

    /** 지원하지 않는 컬럼이나 단일 PK가 없는 테이블은 일부 필드만 생성하지 않고 거부해야 한다. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "oid UUID [pk]",
                "oid int",
                "oid int [pk]\n oid int",
                "id int [pk]\n other int [pk]",
                "class INT [pk]",
                "oid INT [pk]\n invalid",
                "oid INT [pk, note: 'open]"
            })
    void rejectsInvalidModels(String columns) throws IOException {
        Path model = temp.resolve("invalid.dbml");
        Files.writeString(model, "Table now_demo_test {\n" + columns + "\n}");
        assertThrows(IllegalArgumentException.class, () -> parser.parse(model));
    }

    /** 기존 파일과 새 파일을 섞으면 첫 파일도 쓰기 전에 전체 작업이 중단되어야 한다. */
    @Test
    void detectsConflictsBeforeWriting() throws IOException {
        OutputPlan plan = new OutputPlan(temp);
        Files.writeString(temp.resolve("existing"), "original");
        plan.add(Path.of("new"), "first");
        plan.add(Path.of("existing"), "second");
        assertThrows(IOException.class, () -> plan.execute(false));
        assertFalse(Files.exists(temp.resolve("new")));
        assertEquals("original", Files.readString(temp.resolve("existing")));
        assertThrows(IllegalArgumentException.class, () -> plan.add(Path.of("../outside"), "x"));
        assertThrows(IllegalArgumentException.class, () -> plan.add(Path.of("NEW"), "x"));
    }

    /** 프로젝트 선택과 엔티티 선택은 독립적이다. 경로 조작, 미등록 대상, 과거 실행 옵션을 거부한다. */
    @Test
    void validatesTargets() throws IOException {
        assertEquals(
                9, SourceGenMain.run(ROOT, "previewProject", Map.of("domain", "hr", "outputDir", temp.toString())));
        assertEquals(
                1,
                SourceGenMain.run(
                        ROOT,
                        "previewSources",
                        Map.of("table", "now_hr_group", "artifacts", "dto", "outputDir", temp.toString())));
        for (Map<String, String> options : List.of(
                Map.of("domain", "../hr"),
                Map.of("table", "unknown"),
                Map.of("generatorTest", "old"),
                Map.of("domain", "hr", "artifacts", "wrong"))) {
            assertThrows(IllegalArgumentException.class, () -> SourceGenMain.run(ROOT, "previewSources", options));
        }
    }

    /** 실제 캐시 두 테이블은 String oid 대신 byte[] cacheId를 사용한다. 서비스와 어댑터의 키 타입을 확인한다. */
    @ParameterizedTest
    @ValueSource(strings = {"now_share_solid_cache", "now_share_db_cache"})
    void usesBinaryKeysAcrossLayers(String table) throws IOException {
        EntityInfo cache = parser.parse(ROOT.resolve("database/dbml/share.dbml")).tables().stream()
                .filter(e -> e.getTableName().equals(table))
                .findFirst()
                .orElseThrow();
        SourceInfo info = new SourceInfo("share", cache);
        String adapter = new JPAdapterRepositoryGenerator(info, "jpa_adapter_repository.txt").generate();
        String service = new ServiceDefaultGenerator(info, "service_default.txt").generate();
        String controller = new GqlMutationControllerGenerator(info, "gql_mutation_controller.txt").generate();
        assertTrue(adapter.contains("return remove(dto.getCacheId());"));
        assertTrue(service.contains("get(dto.getCacheId())"));
        assertFalse(service.contains("newOid()"));
        assertTrue(controller.contains("idToDTO(byte[] id)"));
        assertTrue(controller.contains(".cacheId(id)"));
    }

    /** SQL과 파생 DBML은 원본의 이진·텍스트 타입을 보존하고 지정하지 않은 기본값을 만들지 않아야 한다. */
    @Test
    void preservesStorageTypesWithoutInventingDefaults() throws IOException {
        Path file = temp.resolve("demo.dbml");
        Files.writeString(
                file,
                "Table now_demo_item {\n cache_id BINARY(16) [pk]\n payload BLOB\n title TEXT\n amount bigint\n use_yn VARCHAR(1)\n}");
        SourceInfo info = new SourceInfo("demo", parser.parse(file).tables().getFirst());
        String entity = new JPAEntityGenerator(info, "jpa_entity.txt").generate();
        assertTrue(entity.contains("@JdbcTypeCode(SqlTypes.BINARY)"));
        assertTrue(entity.contains("@JdbcTypeCode(SqlTypes.LONG32VARBINARY)"));
        assertTrue(entity.contains("@JdbcTypeCode(SqlTypes.LONG32VARCHAR)"));
        assertTrue(entity.contains("@Column(name=\"payload\", nullable=true, length=Integer.MAX_VALUE)"));
        assertTrue(entity.contains("@Column(name=\"title\", nullable=true, length=Integer.MAX_VALUE)"));
        assertFalse(entity.contains("columnDefinition"));
        for (String text :
                List.of(new SqlGenerator(info, "sql.txt").generate(), new DbmlGenerator(info, "dbml.txt").generate())) {
            assertTrue(text.contains("cache_id BINARY(16)"));
            assertTrue(text.contains("payload BLOB"));
            assertTrue(text.contains("title TEXT"));
            assertTrue(text.contains("amount BIGINT"));
            assertFalse(text.toLowerCase(java.util.Locale.ROOT).contains("default"));
        }
    }
}
