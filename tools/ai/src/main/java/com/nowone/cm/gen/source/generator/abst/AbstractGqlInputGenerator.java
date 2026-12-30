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
import java.util.List;
import java.util.Map;

public abstract class AbstractGqlInputGenerator extends AbstractSourceGenerator {

    public static final String ID = "GqlInput";

    public AbstractGqlInputGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        StringBuilder sb = new StringBuilder();
        StringBuilder inputToDtoSb = new StringBuilder();

        for (FieldInfo f : fieldList) {
            sb.append(idt() + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");

            inputToDtoSb.append(idt(3) + "." + f.getFieldName() + "(" + f.getFieldName() + ")\n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("attrList", sb.toString().trim());
        templateMap.put("inputToDtoSets", inputToDtoSb.toString().trim());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectPath("graphql") + "/" + packageToPath() + "/graphql/dto";
    }

    public String getFileName() {
        return getEntityName() + "Input.java";
    }
}
