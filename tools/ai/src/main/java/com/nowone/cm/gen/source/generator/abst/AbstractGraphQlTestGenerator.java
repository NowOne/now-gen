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

public abstract class AbstractGraphQlTestGenerator extends AbstractSourceGenerator {

    public static final String ID = "GraphQlTest";

    public AbstractGraphQlTestGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        StringJoiner selection = new StringJoiner(" ");
        StringJoiner declarations = new StringJoiner(", ");
        StringJoiner arguments = new StringJoiner(", ");
        StringJoiner keys = new StringJoiner(", ");
        StringJoiner inputs = new StringJoiner(", ");
        for (FieldInfo field : getFieldList()) {
            String name = field.getFieldName();
            String type = getGraphQlType(name, field.getFieldType());
            String value = switch (type) {
                case "Boolean" -> "true";
                case "Int", "Long", "Float" -> "1";
                default -> "\"" + name + "\"";
            };
            String sample = "\"" + name + "\": " + value;
            selection.add(name);
            inputs.add(sample);
            if (field.isKey()) {
                declarations.add("$" + name + ": " + type + "!");
                arguments.add(name + ": $" + name);
                keys.add(sample);
            }
        }
        Map<String, String> template = getBaseTemplateMap();
        template.put("attrList", selection.toString());
        template.put("varIdList", declarations.toString());
        template.put("varIdList2", arguments.toString());
        template.put("idValueList", keys.toString());
        template.put("allValueList", inputs.toString());
        return processTemplate(template);
    }

    @Override
    public String getSavePath() {
        return getProjectRootPath("graphql") + "/doc/graphql_test";
    }

    @Override
    public String getFileName() {
        return getEntityName() + "_graphql_test.txt";
    }
}
