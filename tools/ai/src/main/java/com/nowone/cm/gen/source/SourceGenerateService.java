package com.nowone.cm.gen.source;

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.gen.OutputPlan;
import com.nowone.cm.gen.source.generator.mvc.DbmlGenerator;
import com.nowone.cm.gen.source.generator.mvc.DtoGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlMutationControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlQueryControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlQueryJsGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlServiceGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlServiceImplGenerator;
import com.nowone.cm.gen.source.generator.mvc.GraphQlGenerator;
import com.nowone.cm.gen.source.generator.mvc.GraphQlTestGenerator;
import com.nowone.cm.gen.source.generator.mvc.HtmlGridInfoGenerator;
import com.nowone.cm.gen.source.generator.mvc.HtmlGridPageGenerator;
import com.nowone.cm.gen.source.generator.mvc.HtmlJsMessageGenerator;
import com.nowone.cm.gen.source.generator.mvc.HtmlPageJsGenerator;
import com.nowone.cm.gen.source.generator.mvc.JPAEntityGenerator;
import com.nowone.cm.gen.source.generator.mvc.JPARepositoryGenerator;
import com.nowone.cm.gen.source.generator.mvc.JPAdapterRepositoryGenerator;
import com.nowone.cm.gen.source.generator.mvc.RepositoryGenerator;
import com.nowone.cm.gen.source.generator.mvc.RepositoryRestControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.RepositoryRestGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceDefaultGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceEventGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceGenerator;
import com.nowone.cm.gen.source.generator.mvc.SqlGenerator;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

/** 기존 MVC 기본 생성 범위와 명시적으로 선택하는 추가 산출물을 한 곳에서 관리한다. */
public enum SourceGenerateService {
    DTO(DtoGenerator::new),
    REPOSITORY(RepositoryGenerator::new),
    SERVICE(ServiceGenerator::new),
    SERVICE_DEFAULT(ServiceDefaultGenerator::new),
    JPA_ENTITY(JPAEntityGenerator::new),
    JPA_REPOSITORY(JPARepositoryGenerator::new),
    JPA_ADAPTER_REPOSITORY(JPAdapterRepositoryGenerator::new),
    GRAPHQL(GraphQlGenerator::new),
    GRAPHQL_TEST(GraphQlTestGenerator::new),
    GQL_SERVICE(GqlServiceGenerator::new),
    GQL_SERVICE_IMPL(GqlServiceImplGenerator::new),
    GQL_QUERY_CONTROLLER(GqlQueryControllerGenerator::new),
    GQL_MUTATION_CONTROLLER(GqlMutationControllerGenerator::new),
    SERVICE_EVENT(ServiceEventGenerator::new),
    GQL_QUERY_JS(GqlQueryJsGenerator::new),
    HTML_GRID_INFO(HtmlGridInfoGenerator::new),
    HTML_GRID_PAGE(HtmlGridPageGenerator::new),
    HTML_PAGE_JS(HtmlPageJsGenerator::new),
    HTML_JS_MESSAGE(HtmlJsMessageGenerator::new),
    SQL(SqlGenerator::new, false),
    DBML(DbmlGenerator::new, false),
    REPOSITORY_REST(RepositoryRestGenerator::new, false),
    REPOSITORY_REST_CONTROLLER(RepositoryRestControllerGenerator::new, false);

    private final BiFunction<SourceInfo, String, SourceGenerator> factory;
    private final boolean standard;

    SourceGenerateService(BiFunction<SourceInfo, String, SourceGenerator> factory) {
        this(factory, true);
    }

    SourceGenerateService(BiFunction<SourceInfo, String, SourceGenerator> factory, boolean standard) {
        this.factory = factory;
        this.standard = standard;
    }

    public static List<SourceGenerateService> select(String names) {
        if (names.equals("default"))
            return Arrays.stream(values()).filter(kind -> kind.standard).toList();
        if (names.equals("all")) return List.of(values());
        return Arrays.stream(names.split(",", -1))
                .map(name -> valueOf(name.strip().toUpperCase(Locale.ROOT)))
                .toList();
    }

    public void render(String domain, EntityInfo entity, OutputPlan output) {
        render(new SourceInfo(domain, entity), output);
    }

    void render(SourceInfo info, OutputPlan output) {
        SourceGenerator generator = factory.apply(info, name().toLowerCase(Locale.ROOT) + ".txt");
        Path file = Path.of(generator.getSavePath()).resolve(generator.getFileName());
        output.add(file, generator.generate());
    }
}
