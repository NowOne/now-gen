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

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.data.template.StringVarUtil;
import com.nowone.cm.gen.source.SourceGenerator;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.util.CamelSnakeUtil;
import com.nowone.cm.util.DateUtil;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class AbstractSourceGenerator implements SourceGenerator {

    protected EntityInfo entityInfo;

    protected SourceInfo sourceInfo;

    protected String templatePath;

    public AbstractSourceGenerator(SourceInfo sourceInfo, String templatePath) {
        this.sourceInfo = sourceInfo;
        this.entityInfo = sourceInfo.getEntityInfo();
        this.templatePath = templatePath;
    }

    protected String idt() {
        return idt(1);
    }

    protected String idt(int count) {
        return sourceInfo.getIndent(count);
    }

    protected String idt2() {
        return sourceInfo.getIndent2(1);
    }

    protected String idt2(int count) {
        return sourceInfo.getIndent2(count);
    }

    protected String getPrefix() {
        return sourceInfo.getPrefix();
    }

    protected String getProjectFolder() {
        return sourceInfo.getProjectFolder();
    }

    protected String getProjectHead() {
        return sourceInfo.getProjectHead();
    }

    protected String getProjectName() {
        return sourceInfo.getProjectName();
    }

    protected String getPackageName() {
        return sourceInfo.getPackageName();
    }

    protected String getTableName() {
        return entityInfo.getTableName();
    }

    protected String getEntityName() {
        return entityInfo.getEntityName();
    }

    protected String getVarEntityName() {
        return CamelSnakeUtil.toLower(getEntityName());
    }

    protected List<FieldInfo> getFieldList() {
        return entityInfo.getFieldList();
    }

    protected String getPath(String path) {
        return sourceInfo.getPath(path);
    }

    protected String getProjectPath(String projectPost) {
        return getProjectRootPath(projectPost) + "/src/main/java";
    }

    protected String getResourcesPath(String projectPost) {
        return getProjectRootPath(projectPost) + "/src/main/resources";
    }

    protected String getProjectRootPath(String projectPost) {
        return sourceInfo.modulePath(projectPost);
    }

    protected String getProjectRootPath() {
        return getPath(sourceInfo.getSavePath() + getProjectFolder());
    }

    protected String packageToPath() {
        return getPackageName().replace(".", "/");
    }

    /**
     * entityInfo type 에따라 template path가 달라질 수 있다.
     */
    protected String getTemplatePath() {
        return templatePath;
    }

    protected String processTemplate(Map<String, String> templateMap) {
        String template = sourceInfo.getTemplate(getTemplatePath());

        return StringVarUtil.replace(template, templateMap);
    }

    protected String trimLastChar(String value) {
        return trimLastChar(value, ",");
    }

    protected String trimLastChar(String value, String charStr) {
        if (value == null) {
            return value;
        }

        value = value.trim();
        if (value.endsWith(charStr)) {
            return value.substring(0, value.length() - 1);
        }

        return value;
    }

    protected String projectHead() {
        return sourceInfo.getProjectHead();
    }

    protected String getBasePackage() {
        return sourceInfo.getBasePackage();
    }

    protected String lastPackageName() {
        // return getPackageName().substring(getPackageName().lastIndexOf('.')+1);
        return getPackageName().substring(getPackageName().lastIndexOf('.') + 1);
    }

    protected String getGenerateDate() {
        return DateUtil.toYMDHMS();
    }

    protected String getYear() {
        return LocalDateTime.now().getYear() + "";
    }

    protected String toCapital(String value) {
        return CamelSnakeUtil.toCapital(value);
    }

    protected String getterKey(String dtoName, int indent) {
        StringBuilder sb = new StringBuilder();
        for (FieldInfo f : getFieldList()) {

            if (f.isKey()) {
                String capFieldName = toCapital(f.getFieldName());
                sb.append(idt(indent) + f.getFieldType() + " " + f.getFieldName() + " = " + dtoName + ".get"
                        + capFieldName + "();\n");
            }
        }

        return sb.toString();
    }

    protected String getterMathod(FieldInfo f, int indent) {
        StringBuilder getsb = new StringBuilder();
        getsb.append(idt(indent) + "public " + f.getFieldType() + " get" + toCapital(f.getFieldName()) + "( ){\n");
        getsb.append(idt(indent + 2) + "return " + f.getFieldName() + ";\n");
        getsb.append(idt(indent) + "}\n\n");

        return getsb.toString();
    }

    protected String setterMathod(FieldInfo f, int indent) {
        StringBuilder getsb = new StringBuilder();
        getsb.append(idt(indent) + "public void set" + toCapital(f.getFieldName()) + "(" + f.getFieldType() + " "
                + f.getFieldName() + "){\n");
        getsb.append(idt(indent + 2) + "this." + f.getFieldName() + " = " + f.getFieldName() + ";\n");
        getsb.append(idt(indent) + "}\n\n");

        return getsb.toString();
    }

    protected String setterKey(int indent) {
        StringBuilder sb = new StringBuilder();
        for (FieldInfo f : getFieldList()) {

            if (f.isKey()) {
                String fieldName = f.getFieldName();
                sb.append(idt(indent) + "." + fieldName + "(" + f.getFieldName() + ")\n");
            }
        }
        sb.append(idt(indent) + ".build();\n\n");

        return sb.toString();
    }

    Map<String, String> restClientTemplate() {
        Map<String, String> template = getBaseTemplateMap();
        String head = template.get("projectHead");
        template.put("restClientResource", "\"${bean." + head + ".rest.client:" + head + "RestClient}\"");
        template.put("buildIdSetter", buildIdSetter(3).trim());
        return template;
    }

    protected String buildIdSetter(int indent) {
        StringBuilder sb = new StringBuilder();

        if (entityInfo.isCompositeKey()) {
            // 복합키
            for (FieldInfo f : getFieldList()) {

                if (f.isKey()) {
                    String capFieldName = toCapital(f.getFieldName());
                    String fieldName = f.getFieldName();
                    sb.append(idt(indent) + "." + fieldName + "(id.get" + capFieldName + "())\n");
                }
            }
        } else {
            for (FieldInfo f : getFieldList()) {

                if (f.isKey()) {
                    String fieldName = f.getFieldName();
                    sb.append(idt(indent) + "." + fieldName + "(id)\n");
                }
            }
        }
        sb.append(idt(indent) + ".build();\n\n");

        return sb.toString();
    }

    protected String getGraphQlType(String columnName, String fieldType) {
        if ("Long".equalsIgnoreCase(fieldType)) {
            return "Long";
        } else if ("Integer".equalsIgnoreCase(fieldType)) {
            return "Int";
        } else if ("Double".equalsIgnoreCase(fieldType)) {
            return "Float";
        } else if ("Boolean".equalsIgnoreCase(fieldType)) {
            return "Boolean";
        }

        return "String";
    }

    public Map<String, String> getBaseTemplateMap() {
        String entityName = entityInfo.getEntityName();
        List<FieldInfo> fieldList = getFieldList();

        FieldInfo key = fieldList.stream().filter(FieldInfo::isKey).findFirst().orElseThrow();
        String idType = key.getFieldType();
        String idName = key.getFieldName();
        String getter = "dto.get" + Character.toUpperCase(idName.charAt(0)) + idName.substring(1) + "()";
        String paramKeyFields = idType + " " + idName;
        String callKeyFields = idName;
        Map<String, String> templateMap = new HashMap<>();
        templateMap.put("genYear", getYear());
        templateMap.put("genDate", getGenerateDate());
        templateMap.put("tableName", getTableName());
        templateMap.put("basePackage", getBasePackage());
        templateMap.put("projectHead", getProjectHead());
        templateMap.put("packageName", getPackageName());
        templateMap.put("entityName", entityName);
        templateMap.put("idType", idType);
        templateMap.put("idName", idName);
        templateMap.put("idGetter", getter);
        String eventId = switch (idType) {
            case "String" -> getter;
            case "byte[]" -> getter + " == null ? null : java.util.HexFormat.of().formatHex(" + getter + ")";
            default -> "java.util.Objects.toString(" + getter + ", null)";
        };
        templateMap.put("eventId", eventId);
        // 공통 oid만 문자열 자동 발급을 지원한다. 나머지 키는 호출자가 제공한다.
        templateMap.put(
                "initializeId",
                idName.equals("oid")
                        ? "if (StringCheck.isEmpty(dto.getOid(), true)) {\n            dto = dto.toBuilder().oid(newOid()).build();\n        }"
                        : "java.util.Objects.requireNonNull(" + getter + ", \"" + idName + "\");");
        templateMap.put("varEntityName", getVarEntityName());
        templateMap.put("paramKeyFields", this.trimLastChar(paramKeyFields));
        templateMap.put("keyCallParams", this.trimLastChar(callKeyFields));

        return templateMap;
    }
}
