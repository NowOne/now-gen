package com.nowone.cm.gen.source;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.data.template.StringVarUtil;
import com.nowone.cm.gen.OutputPlan;
import com.nowone.cm.util.CamelSnakeUtil;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/** 일반 조회·변경은 DTO별 공통 구현을 한 업무 설정 파일에 모아 등록한다. */
final class CrudGqlConfigurationGenerator {
    private CrudGqlConfigurationGenerator() {}

    static void render(List<SourceInfo> models, OutputPlan output) {
        SourceInfo domain = models.getFirst();
        String className = CamelSnakeUtil.toCapital(domain.domain()) + "CrudConfiguration";
        String packageName = domain.getPackageName();
        StringJoiner imports = new StringJoiner("\n");
        StringJoiner beans = new StringJoiner("\n");
        String bean = domain.getTemplate("crud_gql_bean.txt");
        for (SourceInfo model : models) {
            String entity = model.entity().getEntityName();
            FieldInfo id = model.entity().getFieldList().stream()
                    .filter(FieldInfo::isKey)
                    .findFirst()
                    .orElseThrow();
            imports.add("import " + packageName + ".cmm.dto." + entity + ";");
            imports.add("import " + packageName + ".service." + entity + "Service;");
            beans.add(StringVarUtil.replace(
                    bean,
                    Map.of(
                            "entityName",
                            entity,
                            "idType",
                            id.getFieldType(),
                            "varEntityName",
                            CamelSnakeUtil.toLower(entity)),
                    true));
        }
        String config = StringVarUtil.replace(
                domain.getTemplate("crud_gql_configuration.txt"),
                Map.of(
                        "packageName",
                        packageName,
                        "basePackage",
                        domain.getBasePackage(),
                        "className",
                        className,
                        "imports",
                        imports.toString(),
                        "beans",
                        beans.toString()),
                true);
        output.add(
                Path.of(
                        domain.modulePath("graphql"),
                        "src/main/java",
                        packageName.replace('.', '/'),
                        "graphql/service",
                        className + ".java"),
                config);
    }
}
