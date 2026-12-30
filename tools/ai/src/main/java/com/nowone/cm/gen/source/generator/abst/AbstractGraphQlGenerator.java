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
import java.util.Map;
import java.util.StringJoiner;

public abstract class AbstractGraphQlGenerator extends AbstractSourceGenerator {

    public static final String ID = "GraphQl";

    public AbstractGraphQlGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    protected String getTemplatePath() {
        return entityInfo.isNormal() ? templatePath : entityInfo.getType() + "_" + templatePath;
    }

    @Override
    public String generate() {
        StringJoiner fields = new StringJoiner("\n" + idt());
        StringJoiner inputs = new StringJoiner("\n" + idt());
        StringJoiner keys = new StringJoiner(", ");
        for (FieldInfo field : getFieldList()) {
            String name = field.getFieldName();
            String declaration = name + ": " + getGraphQlType(name, field.getFieldType());
            fields.add(field.isKey() ? name + ": ID!" : declaration);
            inputs.add(declaration);
            if (field.isKey()) {
                keys.add(declaration + "!");
            }
        }

        Map<String, String> template = getBaseTemplateMap();
        template.put("typeAttrList", fields.toString());
        template.put("inputAttrList", inputs.toString());
        template.put("keyMethodParmas", keys.toString());
        return processTemplate(template);
    }

    @Override
    public String getSavePath() {
        return getResourcesPath("graphql") + "/graphqlall/" + getProjectHead();
    }

    @Override
    public String getFileName() {
        return fileStem() + ".graphqls";
    }

    protected String fileStem() {
        String head = sourceInfo.getProjectHead().toLowerCase();
        String entityName = getEntityName().toLowerCase();
        return head + "." + (entityName.startsWith(head) ? entityName.substring(head.length()) : entityName);
    }
}
