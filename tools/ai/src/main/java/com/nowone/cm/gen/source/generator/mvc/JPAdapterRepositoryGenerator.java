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
import com.nowone.cm.util.CamelSnakeUtil;
import java.util.List;
import java.util.Map;

public class JPAdapterRepositoryGenerator extends AbstractSourceGenerator {

    public static final String ID = "JPAdapterRepository";

    public JPAdapterRepositoryGenerator(SourceInfo sourceInfo, String templatePath) {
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

    protected String getCompsiteGetMethod(String keyCallParmasSb, String keyMethodParmas) {
        StringBuilder sb = new StringBuilder();

        String entityName = entityInfo.getEntityName();

        sb.append("@Override \n");
        sb.append(idt(1) + "public " + entityName + ".DTO get(" + keyMethodParmas + "){\n");

        sb.append(idt(2) + "return get(new " + entityName + ".Id(" + keyCallParmasSb + "));\n");

        sb.append(idt(1) + "}\n");

        return sb.toString();
    }

    protected String getCompsiteRemoveMethod(String keyCallParmasSb, String keyMethodParmas) {
        StringBuilder sb = new StringBuilder();

        String entityName = entityInfo.getEntityName();

        sb.append("@Override \n");
        sb.append(idt(1) + "@Transactional \n");
        sb.append(idt(1) + "public void remove(" + keyMethodParmas + "){\n");

        sb.append(idt(2) + "remove(new " + entityName + ".Id(" + keyCallParmasSb + "));\n");

        sb.append(idt(1) + "}\n");

        return sb.toString();
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        String entityName = entityInfo.getEntityName();
        // String varEntityName = CamelSnakeUtil.toLower(entityName);

        StringBuilder updateToEntitySb = new StringBuilder();
        StringBuilder keyMethodParmasSb = new StringBuilder();
        StringBuilder keyCallParmasSb = new StringBuilder();
        StringBuilder builderAttrListSb = new StringBuilder(); // convertToDTO
        StringBuilder entityAttrListSB = new StringBuilder(); // convertToEntity

        String compositeGet = "";
        String compositeRemove = "";
        String idCallFormDTO = ""; // DTO 에서 ID 호출

        if (sourceInfo.getEntityInfo().isCompositeKey()) {

            String idCallDTOParam = "";

            for (FieldInfo f : fieldList) {
                String method = CamelSnakeUtil.toCapital(f.getFieldName());
                if (f.isKey()) {
                    keyMethodParmasSb.append(f.getFieldType() + " " + f.getFieldName() + ", ");
                    keyCallParmasSb.append(f.getFieldName() + ", ");

                    idCallDTOParam += "dto.get" + method + "(), ";
                }
            }

            String keyMethodParmas =
                    this.trimLastChar(keyMethodParmasSb.toString().trim());
            String keyCallParmas = this.trimLastChar(keyCallParmasSb.toString().trim());

            compositeGet = getCompsiteGetMethod(keyCallParmas, keyMethodParmas);
            compositeRemove = getCompsiteRemoveMethod(keyCallParmas, keyMethodParmas);

            idCallDTOParam = this.trimLastChar(idCallDTOParam.trim());
            idCallFormDTO = "new " + entityName + ".Id(" + idCallDTOParam + ")";
        } else {
            // 단일키 인경우
            for (FieldInfo f : fieldList) {
                String method = CamelSnakeUtil.toCapital(f.getFieldName());
                if (f.isKey()) {

                    idCallFormDTO = "dto.get" + method + "()";

                    break;
                }
            }
        }

        // ${builderAttrList}

        for (FieldInfo f : fieldList) {
            String method = CamelSnakeUtil.toCapital(f.getFieldName());

            builderAttrListSb.append(idt(4) + "." + f.getFieldName() + "(entity.get" + method + "())\n");
            entityAttrListSB.append(idt(2) + "entity.set" + method + "(dto.get" + method + "());\n");

            if (f.isKey()) {
                continue;
            }

            if ("insertTime".equals(f.getFieldName()) || "insertUser".equals(f.getFieldName())) {
                continue;
            } else if ("updateTime".equals(f.getFieldName())) {
                updateToEntitySb.append(idt(2) + "long curTime = DateUtil.currentTime();\n");
                updateToEntitySb.append(idt(2) + "entity.setUpdateTime(curTime);\n");
            } else if ("Long".equals(f.getFieldType())
                    || "Integer".equals(f.getFieldType())
                    || "Double".equals(f.getFieldType())) {
                updateToEntitySb.append(idt(2) + "if( dto.get" + method + "() != null ) {\n");
                updateToEntitySb.append(idt(3) + "entity.set" + method + "(dto.get" + method + "());\n");
                updateToEntitySb.append(idt(2) + "}\n\n");
            } else {
                updateToEntitySb.append(idt(2) + "if( dto.get" + method + "() != null ) {\n");
                updateToEntitySb.append(idt(3) + "entity.set" + method + "(dto.get" + method + "());\n");
                updateToEntitySb.append(idt(2) + "}\n\n");
            }
        }

        Map<String, String> templateMap = this.getBaseTemplateMap();

        templateMap.put("compositeGet", compositeGet);
        templateMap.put("compositeRemove", compositeRemove);
        templateMap.put("updateToEntity", updateToEntitySb.toString().trim());
        templateMap.put("idCallFormDTO", idCallFormDTO.trim());
        templateMap.put("builderAttrList", builderAttrListSb.toString().trim());
        templateMap.put("entityAttrList", entityAttrListSB.toString().trim());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectPath("persistence-jpa") + "/" + packageToPath() + "/persistence/jpa";
    }

    public String getFileName() {
        return getEntityName() + "JPAdapterRepository.java";
    }
}
