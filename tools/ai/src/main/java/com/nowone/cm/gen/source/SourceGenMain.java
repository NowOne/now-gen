package com.nowone.cm.gen.source;

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.gen.OutputPlan;
import com.nowone.cm.gen.dbml.DbmlParser;
import com.nowone.cm.gen.project.ComponentLayout;
import com.nowone.cm.gen.project.ProjectGenerateService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Stream;
import javax.lang.model.SourceVersion;

/** Gradle JavaExec 진입점. DBML 파일명은 업무 도메인이고 테이블 이름은 해당 파일 안에서 찾는다. */
public final class SourceGenMain {
    private SourceGenMain() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 1) throw new IllegalArgumentException("Gradle 생성 명령이 필요합니다.");
        Map<String, String> options = new HashMap<>();
        for (int i = 1; i < args.length; i++) {
            String[] pair = args[i].split("=", 2);
            if (pair.length != 2 || pair[1].isBlank() || options.putIfAbsent(pair[0], pair[1]) != null)
                throw new IllegalArgumentException("잘못된 인자 " + args[i]);
        }
        run(Path.of("").toAbsolutePath(), args[0], options);
    }

    public static int run(Path root, String command, Map<String, String> options) throws IOException {
        if (!Set.of("generateProject", "generateSources", "previewProject", "previewSources")
                .contains(command)) throw new IllegalArgumentException("지원하지 않는 명령 " + command);
        boolean project = command.endsWith("Project");
        boolean preview = command.startsWith("preview");
        String domain =
                ComponentLayout.domain(options.getOrDefault("domain", "").replaceFirst("^now-", ""));
        String table = options.get("table");
        if (options.containsKey("generatorTest"))
            throw new IllegalArgumentException("JUnit 입력 대신 -Ptable 또는 -Pdomain을 사용하세요.");
        if (project && table != null) throw new IllegalArgumentException("프로젝트는 -Pdomain으로 선택하세요.");
        if (!project && options.containsKey("withSources"))
            throw new IllegalArgumentException("withSources는 프로젝트 전용입니다.");
        String withSources = options.getOrDefault("withSources", "false");
        if (!Set.of("true", "false").contains(withSources))
            throw new IllegalArgumentException("withSources=true 또는 false");
        boolean sources = !project || Boolean.parseBoolean(withSources);
        if (!sources && (options.containsKey("artifacts") || options.containsKey("scope")))
            throw new IllegalArgumentException("산출물을 선택하려면 -PwithSources=true가 필요합니다.");
        if (options.containsKey("scope") && options.containsKey("artifacts"))
            throw new IllegalArgumentException("scope와 artifacts는 동시에 선택할 수 없습니다.");
        Path directory = root.resolve("database/dbml");
        DbmlParser parser = new DbmlParser(root);
        Path dbml;
        if (options.containsKey("dbmlFile")) {
            dbml = root.resolve(options.get("dbmlFile")).normalize();
            if (!dbml.getFileName().toString().endsWith(".dbml")) throw new IllegalArgumentException("DBML 파일을 지정하세요.");
            if (domain.isEmpty()) domain = dbml.getFileName().toString().replaceFirst("[.]dbml$", "");
        } else if (!domain.isEmpty()) {
            validateDomain(domain);
            dbml = directory.resolve(domain + ".dbml");
        } else if (table != null) {
            // now_ai_model처럼 테이블 접두사와 소유 DBML 파일명이 다른 경우도 처리한다.
            List<Path> matched = new ArrayList<>();
            try (Stream<Path> paths = Files.list(directory)) {
                for (Path file : paths.filter(p -> p.toString().endsWith(".dbml"))
                        .sorted()
                        .toList()) {
                    DbmlParser.Schema candidate = parser.parse(file);
                    candidate.rejectManualSelection(table);
                    if (candidate.tables().stream()
                            .anyMatch(e -> e.getTableName().equals(table))) matched.add(file);
                }
            }
            if (matched.size() != 1)
                throw new IllegalArgumentException("테이블을 하나로 결정할 수 없습니다. " + table + " " + matched);
            dbml = matched.getFirst();
            domain = dbml.getFileName().toString().replaceFirst("[.]dbml$", "");
        } else throw new IllegalArgumentException("-Pdomain, -Ptable 또는 -PdbmlFile을 지정하세요.");
        validateDomain(domain);
        DbmlParser.Schema schema = parser.parse(dbml);
        schema.rejectManualSelection(table);
        List<EntityInfo> selected = schema.tables().stream()
                .filter(e -> table == null || table.equals(e.getTableName()))
                .toList();
        if (selected.isEmpty()) throw new IllegalArgumentException("테이블 없음 " + table);
        Path module = root.resolve("tools/ai");
        Path destination =
                options.containsKey("outputDir") ? root.resolve(options.get("outputDir")) : module.resolve("generated");
        OutputPlan plan = new OutputPlan(destination);
        System.out.println("DBML " + dbml + " DOMAIN " + domain + " TABLES " + selected.size());
        if (project) new ProjectGenerateService().render(module.resolve("project_template/component"), domain, plan);
        if (sources) {
            String artifacts = options.getOrDefault("artifacts", "default");
            GenerationScope scope = options.containsKey("scope") ? GenerationScope.valueOf(options.get("scope")) : null;
            List<SourceGenerateService> kinds =
                    scope == null ? SourceGenerateService.select(artifacts) : scope.artifacts();
            schema.warnings().forEach(warning -> System.err.println("WARN " + warning));
            List<SourceInfo> models = new ArrayList<>();
            for (EntityInfo entity : selected) models.add(new SourceInfo(domain, entity));
            if (kinds.contains(SourceGenerateService.HTML_PAGE_JS)
                    || kinds.contains(SourceGenerateService.HTML_GRID_PAGE)) {
                Path input = root.resolve(SourceInfo.JS_ROOT).resolve("data/screens.json");
                ScreenRegistry registry = ScreenRegistry.parse(Files.readString(input));
                models.replaceAll(model -> {
                    String view = "admin/admin" + model.entity().getEntityName();
                    return new SourceInfo(model.domain(), model.entity(), registry.routeFor(view, model.pageRoute()));
                });
                if (kinds.contains(SourceGenerateService.HTML_PAGE_JS)) {
                    plan.add(Path.of(SourceInfo.JS_ROOT, "a2ui/pages.js"), registerPages(registry, models));
                }
            }
            List<SourceInfo> sharedCrud = new ArrayList<>();
            for (SourceInfo model : models) {
                System.out.println("TABLE " + model.entity().getTableName() + " "
                        + model.entity().getEntityName());
                // 트리는 전용 동작을 유지한다. 명시적으로 요청한 개별 서비스도 생략하지 않는다.
                boolean useSharedCrud = artifacts.equals("default")
                        && kinds.contains(SourceGenerateService.GQL_SERVICE)
                        && model.entity().isNormal();
                if (useSharedCrud) sharedCrud.add(model);
                for (SourceGenerateService kind : kinds) {
                    if (useSharedCrud
                            && (kind == SourceGenerateService.GQL_SERVICE
                                    || kind == SourceGenerateService.GQL_SERVICE_IMPL)) continue;
                    kind.render(model, plan);
                }
            }
            if (!sharedCrud.isEmpty()) CrudGqlConfigurationGenerator.render(sharedCrud, plan);
            if (scope != null) scope.addExamples(models, schema.warnings(), plan);
        }
        return plan.execute(preview);
    }

    /** 기존 JS 산출물의 형식은 유지하되 실행 중인 관리자 화면 등록부에는 쓰지 않는다. */
    private static String registerPages(ScreenRegistry registry, List<SourceInfo> models) {
        Map<String, String> files = new HashMap<>();
        for (SourceInfo model : models) {
            files.put(model.pageRoute(), model.pagePath());
        }
        StringJoiner entries = new StringJoiner(",\n");
        registry.routes().forEach((view, route) -> {
            // 구형 페이지 파일은 업무 경로의 첫 부분을 디렉터리로 사용하고 회사 선택만 별도 배치했다.
            String folder = switch (route) {
                case "select-company" -> "corp";
                default -> route.contains("-") ? route.substring(0, route.indexOf('-')) : "common";
            };
            String file = files.getOrDefault(route, folder + "/" + route + ".a2ui.js");
            entries.add("    ['" + view + "', '" + file + "']");
        });
        return models.getFirst().getTemplate("html_pages.txt").replace("${entries}", entries.toString());
    }

    private static void validateDomain(String domain) {
        if (!domain.matches("[a-z][a-z0-9]*") || SourceVersion.isKeyword(domain))
            throw new IllegalArgumentException("잘못된 도메인 " + domain);
    }
}
