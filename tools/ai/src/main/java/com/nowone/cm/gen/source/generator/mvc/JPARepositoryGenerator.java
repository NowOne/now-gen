/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.gen.source.generator.mvc;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.abst.AbstractSourceGenerator;
import java.util.List;
import java.util.Map;

public class JPARepositoryGenerator extends AbstractSourceGenerator {

    public static final String ID = "JPARepository";

    public JPARepositoryGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    /**
     * entityInfo type 에따라 template path가 달라진다.
     *
     */
    @Override
    protected String getTemplatePath() {

        return entityInfo.isNormal() ? templatePath : entityInfo.getType() + "_" + templatePath;
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        String keyType = "String";

        StringBuilder keyMethodParmasSb = new StringBuilder();

        StringBuilder keyWhereColumnSb = new StringBuilder();

        String entityName = getEntityName();

        String importCompositeKey = "";
        if (sourceInfo.getEntityInfo().isCompositeKey()) {
            // 복합키일 경우
            keyType = entityName + ".Id";
            importCompositeKey = "import " + getPackageName() + ".dto." + entityName + ";";
        } else {
            // 단일키 인경우
            for (FieldInfo f : fieldList) {
                if (f.isKey()) {
                    keyType = f.getFieldType();

                    break;
                }
            }
        }

        Map<String, String> templateMap = this.getBaseTemplateMap();

        templateMap.put("importCompositeKey", importCompositeKey);

        templateMap.put(
                "keyMethodParmas",
                this.trimLastChar(keyMethodParmasSb.toString().trim()));
        templateMap.put("keyWhereColumn", keyWhereColumnSb.toString().trim());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectPath("persistence-jpa") + "/" + packageToPath() + "/persistence/jpa/repository";
    }

    public String getFileName() {
        return getEntityName() + "JPARepository.java";
    }
}
