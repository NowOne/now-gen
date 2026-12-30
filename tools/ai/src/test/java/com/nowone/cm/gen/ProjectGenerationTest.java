package com.nowone.cm.gen;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nowone.cm.gen.source.SourceGenMain;
import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.ResolvableType;

class ProjectGenerationTest {
    private static final Path ROOT = Path.of("../..").toAbsolutePath().normalize();

    @TempDir
    Path temp;

    @BeforeEach
    void resolveTemporaryRoot() throws IOException {
        temp = temp.toRealPath();
    }

    /** 컴포넌트별 표준 명칭과 업무별 DBML 코드가 다르더라도 실제 등록된 5개 역할과 동일한 위치를 사용한다. */
    @ParameterizedTest
    @CsvSource({
        "organization,hr",
        "authorization,am",
        "content,cms",
        "identity,login",
        "file,flm",
        "reference,share",
        "company,corp",
        "client,ct"
    })
    void mapsComponentNamesToRegisteredDomains(String component, String domain) throws IOException {
        int files =
                SourceGenMain.run(ROOT, "generateProject", Map.of("domain", component, "outputDir", temp.toString()));
        assertEquals(9, files);
        JsonObject expected = JsonParser.parseString(Files.readString(ROOT.resolve("gradle/modules.json")))
                .getAsJsonObject();
        JsonObject actual = JsonParser.parseString(Files.readString(temp.resolve("gradle/modules.json")))
                .getAsJsonObject();
        assertEquals(5, actual.size());
        for (String role : List.of("api", "application", "persistence-jpa", "graphql", "starter")) {
            String key = "now-" + domain + "-" + role;
            assertEquals(expected.get(key), actual.get(key), role);
            assertTrue(Files.isRegularFile(
                    temp.resolve("components").resolve(component).resolve(role).resolve("build.gradle")));
        }
    }

    /** 이미 사용 중인 모듈 등록부가 있는 경우 업무 소스와 프로젝트 파일을 하나도 쓰지 않는다. */
    @Test
    void abortsBeforeReplacingRegistry() throws IOException {
        Path registry = Files.createDirectory(temp.resolve("gradle")).resolve("modules.json");
        Files.writeString(registry, "{}");
        Map<String, String> options = Map.of("domain", "hr", "withSources", "true", "outputDir", temp.toString());
        assertThrows(IOException.class, () -> SourceGenMain.run(ROOT, "generateProject", options));
        assertEquals("{}", Files.readString(registry));
        assertFalse(Files.exists(temp.resolve("components")));
        assertFalse(Files.exists(temp.resolve("ui")));
    }

    /** 원격 저장소 요청으로 만들어진 어댑터 두 개는 업무 애플리케이션이나 JPA 모듈에 포함되지 않는다. */
    @Test
    void isolatesRemoteAdapters() throws IOException {
        int files = SourceGenMain.run(
                ROOT,
                "generateSources",
                Map.of(
                        "table",
                        "now_hr_user",
                        "artifacts",
                        "repository_rest,repository_rest_controller",
                        "outputDir",
                        temp.toString()));
        assertEquals(2, files);
        assertFalse(Files.exists(temp.resolve("components")));
        Path integration = temp.resolve("adapters/integration/organization");
        assertTrue(Files.isDirectory(
                integration.resolve("persistence-rest/src/main/java/com/nowone/hr/persistence/rest")));
        assertTrue(Files.isDirectory(integration.resolve(
                "persistence-rest-controller/src/main/java/com/nowone/hr/persistence/rest/controller")));
    }

    /** 임시 인사 프로젝트에서 스타터와 트리 서비스가 같은 업무의 인터페이스와 구현을 조립해야 한다. */
    @Test
    void generatesDomainStarterAndTypedServices() throws IOException {
        Path out = temp.resolve("solution");
        SourceGenMain.run(
                ROOT, "generateProject", Map.of("domain", "hr", "withSources", "true", "outputDir", out.toString()));
        Path hr = out.resolve("components/organization");
        assertFalse(Files.exists(out.resolve("now-hr")));
        List<String> modules = List.of("api", "application", "graphql", "persistence-jpa", "starter");
        try (Stream<Path> files = Files.list(hr)) {
            assertEquals(
                    modules,
                    files.filter(Files::isDirectory)
                            .map(path -> path.getFileName().toString())
                            .sorted()
                            .toList());
        }
        JsonObject registry = JsonParser.parseString(Files.readString(out.resolve("gradle/modules.json")))
                .getAsJsonObject();
        assertEquals(5, registry.size());
        for (String module : modules) {
            assertEquals(
                    "components/organization/" + module,
                    registry.get("now-hr-" + module).getAsString());
            assertTrue(Files.isRegularFile(hr.resolve(module + "/build.gradle")));
        }
        String starter = Files.readString(hr.resolve("starter/build.gradle"));
        for (String role : List.of("application", "persistence-jpa", "graphql")) {
            assertTrue(starter.contains("runtimeOnly project(\":now-hr-" + role + "\")"));
            String dependencies = Files.readString(hr.resolve(role + "/build.gradle"));
            assertTrue(dependencies.contains("project(\":now-hr-api\")"));
        }
        Path contracts = hr.resolve("api/src/main/java/com/nowone/hr");
        assertTrue(Files.isRegularFile(contracts.resolve("cmm/dto/HrGroup.java")));
        assertTrue(Files.isRegularFile(contracts.resolve("persistence/HrGroupRepository.java")));
        assertTrue(Files.isRegularFile(contracts.resolve("service/HrGroupService.java")));
        Path jpa = hr.resolve("persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa");
        assertTrue(Files.isRegularFile(jpa.resolve("entity/HrGroupEntity.java")));
        assertTrue(Files.isRegularFile(jpa.resolve("repository/HrGroupJPARepository.java")));
        assertTrue(Files.isRegularFile(jpa.resolve("HrGroupJPAdapterRepository.java")));
        Path application = hr.resolve("application/src/main/java/com/nowone/hr/service");
        assertTrue(Files.isRegularFile(application.resolve("event/HrGroupEventListener.java")));
        Path services = application.resolve("impl");
        String group = Files.readString(services.resolve("DefaultHrGroupService.java"));
        assertTrue(group.contains("AbstractTreeService<HrGroup.DTO, HrGroupRepository>"));
        assertTrue(group.contains("super(idGenerator, hrGroupRepository);"));
        String user = Files.readString(services.resolve("DefaultHrUserService.java"));
        assertTrue(user.contains("AbstractCmService<HrUser.DTO, String, HrUserRepository>"));
        assertTrue(user.contains("super(idGenerator, hrUserRepository);"));
        Path api = hr.resolve("graphql");
        Path graphql = api.resolve("src/main/java/com/nowone/hr/graphql");
        assertTrue(Files.isRegularFile(graphql.resolve("service/HrGroupGqlService.java")));
        assertTrue(Files.isRegularFile(graphql.resolve("service/impl/DefaultHrGroupGqlService.java")));
        assertTrue(Files.isRegularFile(graphql.resolve("controller/HrGroupQueryGqlController.java")));
        assertTrue(Files.isRegularFile(graphql.resolve("controller/HrGroupMutationGqlController.java")));
        assertTrue(Files.isRegularFile(api.resolve("src/main/resources/graphqlall/hr/hr.group.graphqls")));
        assertTrue(Files.isRegularFile(api.resolve("doc/graphql_test/HrGroup_graphql_test.txt")));
        String config = Files.readString(graphql.resolve("service/HrCrudConfiguration.java"));
        assertTrue(config.contains("GqlService<HrUser.DTO, String>"));
        assertFalse(config.contains("GqlService<HrGroup.DTO, String>"));
        compileJava(hr);
    }

    /** 일반 업무에서 응답 가공이 필요한 경우 두 산출물을 명시하면 개별 계약과 구현만 생성한다. */
    @Test
    void keepsSpecializedGraphqlServicesOnRequest() throws IOException {
        int files = SourceGenMain.run(
                ROOT,
                "generateSources",
                Map.of(
                        "table",
                        "now_hr_user",
                        "artifacts",
                        "gql_service,gql_service_impl",
                        "outputDir",
                        temp.toString()));
        Path services = temp.resolve("components/organization/graphql/src/main/java/com/nowone/hr/graphql/service");
        assertEquals(2, files);
        assertTrue(Files.isRegularFile(services.resolve("HrUserGqlService.java")));
        assertTrue(Files.isRegularFile(services.resolve("impl/DefaultHrUserGqlService.java")));
        assertFalse(Files.exists(services.resolve("HrCrudConfiguration.java")));
    }

    /** 도서와 저자의 키 타입이 같아도 솔루션이 교체한 도서에만 전용 구현을 쓰고 저자는 공통 CRUD를 사용한다. */
    @Test
    void compilesGeneratedBusinessModules() throws IOException, ClassNotFoundException {
        Path model = temp.resolve("demo.dbml");
        Files.writeString(model, """
                Table now_demo_book {
                    oid varchar(50) [pk]
                    title varchar(120) [not null]
                    page_count int
                }
                Table now_demo_author {
                    oid varchar(50) [pk]
                    name varchar(120) [not null]
                }
                """);
        Path out = temp.resolve("demo");
        int files = SourceGenMain.run(
                ROOT,
                "generateProject",
                Map.of("dbmlFile", model.toString(), "withSources", "true", "outputDir", out.toString()));
        // 프로젝트 9개, 테이블당 17개, CRUD 설정과 화면 등록부를 각 1개씩 생성한다.
        assertEquals(9 + 17 * 2 + 2, files);
        Path services = out.resolve("components/demo/graphql/src/main/java/com/nowone/demo/graphql/service");
        assertTrue(Files.isRegularFile(services.resolve("DemoCrudConfiguration.java")));
        assertFalse(Files.exists(services.resolve("DemoBookGqlService.java")));
        assertFalse(Files.exists(services.resolve("impl/DefaultDemoAuthorGqlService.java")));
        compileJava(out);
        verifyCrudSelection();
    }

    /** 선택 범위마다 필요한 계약과 구현만 생성한다. 임시 업무의 예제 테스트를 컴파일하고 실제 호출한다. */
    @ParameterizedTest(name = "generatesOnlyRequestedLayers({index})")
    @CsvSource({
        "MODEL,false,false,false,false",
        "PERSISTENCE,true,false,false,false",
        "SERVICE,false,true,false,false",
        "API,false,false,true,false",
        "FULL,true,true,true,true"
    })
    void generatesOnlyRequestedLayers(String scope, boolean persistence, boolean service, boolean api, boolean ui)
            throws Exception {
        Path model = temp.resolve("demo.dbml");
        Files.writeString(model, """
                Table now_demo_book {
                    oid varchar(50) [pk]
                    title varchar(120) [unique]
                }
                """);
        Path out = temp.resolve("out");
        Map<String, String> options = Map.of("dbmlFile", model.toString(), "scope", scope, "outputDir", out.toString());
        int expected = SourceGenMain.run(ROOT, "previewSources", options);
        assertFalse(Files.exists(out));
        assertEquals(expected, SourceGenMain.run(ROOT, "generateSources", options));
        Path base = out.resolve("components/demo");
        assertEquals(persistence, Files.exists(base.resolve("persistence-jpa")));
        assertEquals(service, Files.exists(base.resolve("application")));
        assertEquals(api, Files.exists(base.resolve("graphql")));
        assertEquals(ui, Files.exists(out.resolve("ui")));
        JsonObject manifest = JsonParser.parseString(Files.readString(base.resolve("generation.json")))
                .getAsJsonObject();
        assertEquals(scope, manifest.get("scope").getAsString());
        assertEquals(expected, manifest.getAsJsonArray("files").size());
        assertFalse(manifest.getAsJsonArray("warnings").isEmpty());
        manifest.getAsJsonArray("files")
                .forEach(file -> assertTrue(Files.isRegularFile(out.resolve(file.getAsString()))));
        assertTrue(Files.readString(base.resolve("generation.md")).contains(scope));
        Map<Path, String> generated = contents(out);
        compileAndRunExample(out);
        assertEquals(generated, contents(out));

        // 개발자가 업무 클래스에 메서드를 추가하고 예제 테스트에서 직접 호출하도록 수정한다.
        Path dto = base.resolve("api/src/main/java/com/nowone/demo/cmm/dto/DemoBook.java");
        Path test = base.resolve("api/src/test/java/com/nowone/demo/DemoBookExampleTest.java");
        String original = Files.readString(dto);
        Files.writeString(dto, original.substring(0, original.lastIndexOf('}')) + """
                    public static String displayTitle(String title) {
                        return title.trim();
                    }
                }
                """);
        String assertion = "assertEquals(\"Title\", DemoBook.displayTitle(\" Title \"));";
        Files.writeString(
                test, Files.readString(test).replace("assertSame(record,", assertion + "\n        assertSame(record,"));
        assertTrue(Files.readString(test).contains(assertion));

        Map<Path, String> edited = contents(out);
        IOException collision =
                assertThrows(IOException.class, () -> SourceGenMain.run(ROOT, "generateSources", options));
        assertTrue(collision.getMessage().contains("충돌"));
        assertEquals(edited, contents(out));
        // 생성기 없이 다시 빌드하고 새 클래스로더에서 수정한 테스트를 호출한다.
        compileAndRunExample(out);
        assertEquals(edited, contents(out));
    }

    private Map<Path, String> contents(Path out) throws IOException {
        Map<Path, String> result = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(out)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                result.put(out.relativize(file), Files.readString(file));
            }
        }
        return result;
    }

    private void compileAndRunExample(Path out) throws Exception {
        compileJava(out);
        try (URLClassLoader loader = new URLClassLoader(
                new URL[] {temp.resolve("classes").toUri().toURL()}, getClass().getClassLoader())) {
            Class<?> example = loader.loadClass("com.nowone.demo.DemoBookExampleTest");
            example.getMethod("createsAddEvent").invoke(example.getConstructor().newInstance());
        }
    }

    /** 단일 service 산출물 선택을 SERVICE 범위로 해석하지 않고 모호한 호출을 기록 전에 거부한다. */
    @Test
    void rejectsAmbiguousScope() {
        Path out = temp.resolve("out");
        Map<String, String> options =
                Map.of("table", "now_hr_user", "artifacts", "service", "scope", "SERVICE", "outputDir", out.toString());
        assertThrows(IllegalArgumentException.class, () -> SourceGenMain.run(ROOT, "generateSources", options));
        assertFalse(Files.exists(out));
    }

    private void verifyCrudSelection() throws IOException, ClassNotFoundException {
        URL classes = temp.resolve("classes").toUri().toURL();
        try (URLClassLoader loader =
                        new URLClassLoader(new URL[] {classes}, getClass().getClassLoader());
                AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.setClassLoader(loader);
            context.register(loader.loadClass("com.nowone.demo.graphql.service.DemoCrudConfiguration"));
            context.getBeanFactory().registerSingleton("loggedInfoService", mock(LoggedInfoService.class));
            for (String entity : List.of("DemoBook", "DemoAuthor")) {
                Class<?> type = loader.loadClass("com.nowone.demo.service." + entity + "Service");
                context.getBeanFactory().registerSingleton(entity + "Service", mock(type));
                context.register(
                        loader.loadClass("com.nowone.demo.graphql.controller." + entity + "QueryGqlController"));
                context.register(
                        loader.loadClass("com.nowone.demo.graphql.controller." + entity + "MutationGqlController"));
            }
            ResolvableType book = gqlServiceType(loader, "DemoBook");
            ResolvableType author = gqlServiceType(loader, "DemoAuthor");
            GqlService<?, ?> replacement = mock(GqlService.class);
            RootBeanDefinition custom = new RootBeanDefinition(GqlService.class);
            custom.setTargetType(book);
            custom.setInstanceSupplier(() -> replacement);
            context.registerBeanDefinition("customBookGqlService", custom);
            context.refresh();
            assertInstanceOf(CrudGqlService.class, context.getBean("defaultDemoBookGqlService"));
            assertSame(replacement, context.getBeanProvider(book).getObject());
            assertInstanceOf(
                    CrudGqlService.class, context.getBeanProvider(author).getObject());
        }
    }

    private ResolvableType gqlServiceType(ClassLoader loader, String entity) throws ClassNotFoundException {
        Class<?> dto = loader.loadClass("com.nowone.demo.cmm.dto." + entity + "$DTO");
        return ResolvableType.forClassWithGenerics(GqlService.class, dto, String.class);
    }

    private void compileJava(Path out) throws IOException {
        List<String> args = new ArrayList<>(List.of(
                "-classpath", System.getProperty("fixture.classpath", System.getProperty("java.class.path")),
                "-processor", "lombok.launch.AnnotationProcessorHider$AnnotationProcessor",
                "-d", temp.resolve("classes").toString()));
        try (Stream<Path> files = Files.walk(out)) {
            files.filter(path -> path.toString().endsWith(".java"))
                    .sorted()
                    .map(Path::toString)
                    .forEach(args::add);
        }
        ByteArrayOutputStream diagnostics = new ByteArrayOutputStream();
        int result = ToolProvider.getSystemJavaCompiler().run(null, null, diagnostics, args.toArray(String[]::new));
        assertEquals(0, result, diagnostics::toString);
    }
}
