package com.nowone.cm.gen.source;

import static com.nowone.cm.gen.source.SourceGenerateService.*;

import com.google.gson.GsonBuilder;
import com.nowone.cm.data.template.StringVarUtil;
import com.nowone.cm.gen.OutputPlan;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 계층별 생성은 해당 계층과 컴파일에 필요한 공개 계약만 포함한다. */
enum GenerationScope {
    MODEL(List.of(DTO)),
    PERSISTENCE(List.of(DTO, REPOSITORY, JPA_ENTITY, JPA_REPOSITORY, JPA_ADAPTER_REPOSITORY)),
    SERVICE(List.of(DTO, REPOSITORY, SourceGenerateService.SERVICE, SERVICE_DEFAULT, SERVICE_EVENT)),
    API(List.of(
            DTO,
            SourceGenerateService.SERVICE,
            GRAPHQL,
            GRAPHQL_TEST,
            GQL_SERVICE,
            GQL_SERVICE_IMPL,
            GQL_QUERY_CONTROLLER,
            GQL_MUTATION_CONTROLLER)),
    FULL(SourceGenerateService.select("default"));

    private final List<SourceGenerateService> artifacts;

    GenerationScope(List<SourceGenerateService> artifacts) {
        this.artifacts = artifacts;
    }

    List<SourceGenerateService> artifacts() {
        return artifacts;
    }

    void addExamples(List<SourceInfo> models, List<String> warnings, OutputPlan output) {
        for (SourceInfo model : models) {
            String entity = model.entity().getEntityName();
            Path example = Path.of(
                    model.modulePath("api"),
                    "src/test/java",
                    model.getPackageName().replace('.', '/'),
                    entity + "ExampleTest.java");
            output.add(
                    example,
                    StringVarUtil.replace(
                            model.getTemplate("example_test.txt"),
                            Map.of("packageName", model.getPackageName(), "entityName", entity),
                            true));
        }
        SourceInfo first = models.getFirst();
        Path base = Path.of(first.getProjectFolder());
        List<String> files = new ArrayList<>(output.paths());
        files.add(first.getProjectFolder() + "/generation.md");
        files.add(first.getProjectFolder() + "/generation.json");
        String document = "# " + first.domain() + " 생성 범위 " + name()
                + "\n\n업무 모듈 등록 후 루트에서 `./gradlew :" + first.getProjectName()
                + "-api:test`로 이벤트 예제를 실행한다.\n\n## 별도 반영할 제약\n\n"
                + (warnings.isEmpty() ? "없음" : "- " + String.join("\n- ", warnings))
                + "\n\n## 생성 파일\n\n- " + String.join("\n- ", files) + "\n";
        output.add(base.resolve("generation.md"), document);
        output.add(
                base.resolve("generation.json"),
                new GsonBuilder()
                                .setPrettyPrinting()
                                .create()
                                .toJson(Map.of(
                                        "domain",
                                        first.domain(),
                                        "scope",
                                        name(),
                                        "files",
                                        files,
                                        "warnings",
                                        warnings))
                        + "\n");
    }
}
