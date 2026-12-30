/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.util.CamelSnakeUtil;
import java.util.Map;
import java.util.StringJoiner;

public abstract class AbstractGqlControllerGenerator extends AbstractSourceGenerator {

    public static final String ID = "GqlController";

    public AbstractGqlControllerGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        String entityName = entityInfo.getEntityName();
        String beanVar = getProjectHead();
        String pureEntityName = entityName.substring(beanVar.length());
        StringJoiner arguments = new StringJoiner(", ");
        for (FieldInfo field : getFieldList()) {
            if (field.isKey()) {
                String name = field.getFieldName();
                arguments.add("@Argument(name = \"" + name + "\") " + field.getFieldType() + " " + name);
            }
        }

        Map<String, String> template = getBaseTemplateMap();
        template.put("argKeyFields", arguments.toString());
        template.put("resouceName", getResourceName(beanVar, pureEntityName, entityName));
        template.put("controllerName", getControllerName(CamelSnakeUtil.toLower(entityName)));
        return processTemplate(template);
    }

    public String getControllerName(String varEntityName) {
        return varEntityName + getId();
    }

    @Override
    public String getSavePath() {
        return getProjectPath("graphql") + "/" + packageToPath() + "/graphql/controller";
    }

    @Override
    public String getFileName() {
        return getEntityName() + getId() + ".java";
    }

    public String getResourceName(String beanVar, String pureEntityName, String entityName) {
        return "${bean." + beanVar + "." + pureEntityName.toLowerCase() + ".gql.service:default" + entityName
                + "GqlService}";
    }
}
