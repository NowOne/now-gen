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

public abstract class AbstractCompositeKeyGenerator extends AbstractSourceGenerator {

    public static final String ID = "CompositeKey";

    public AbstractCompositeKeyGenerator(SourceInfo sourceInfo, String templatePath) {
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

        String keyType = "";
        String keyField = "";
        String idFields = "";
        String lombokIdFields = "";

        for (FieldInfo f : fieldList) {

            if (!f.isKey()) {
                continue;
            }

            keyType = f.getFieldType();
            keyField = f.getFieldName();

            if (idFields.length() < 1) {
                idFields = f.getFieldName();
                lombokIdFields = "\"" + f.getFieldName() + "\"";
            } else {
                idFields += "+ \",\" +" + f.getFieldName();
                lombokIdFields += ", \"" + f.getFieldName() + "\"";
            }

            sb.append(idt() + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();
        templateMap.put("attrList", sb.toString().trim());
        templateMap.put("keyType", keyType);
        templateMap.put("keyField", keyField);
        templateMap.put("lombokIdFields", lombokIdFields);

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectPath("api") + "/" + packageToPath() + "/dto";
    }

    public String getFileName() {
        return getEntityName() + "Id.java";
    }
}
