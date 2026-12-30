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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public abstract class AbstractFlutterDtoGenerator extends AbstractSourceGenerator {

    public static final String ID = "FlutterDTO";

    public AbstractFlutterDtoGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    String getFlutterType(FieldInfo f) {
        String fieldType = f.getFieldType();

        if ("int".equalsIgnoreCase(fieldType) || "integer".equalsIgnoreCase(fieldType)) {
            return "int";
        } else if ("long".equalsIgnoreCase(fieldType)) {
            return "int";
        } else if ("float".equalsIgnoreCase(fieldType)) {
            return "double";
        } else if ("double".equalsIgnoreCase(fieldType)) {
            return "double";
        } else if ("boolean".equalsIgnoreCase(fieldType)) {
            return "bool";
        } else {
            return fieldType;
        }
    }

    String getDefalut(FieldInfo f) {
        String fieldType = f.getFieldType();

        if ("int".equalsIgnoreCase(fieldType) || "integer".equalsIgnoreCase(fieldType)) {
            return "0";
        } else if ("long".equalsIgnoreCase(fieldType)) {
            return "0";
        } else if ("float".equalsIgnoreCase(fieldType)) {
            return "0";
        } else if ("double".equalsIgnoreCase(fieldType)) {
            return "0";
        } else if ("boolean".equalsIgnoreCase(fieldType)) {
            return "false";
        } else if (f.getFieldName() == "useYn") {
            return "'Y'";
        } else {
            return "''";
        }
    }

    public List<FieldInfo> getKeyList() {

        List<FieldInfo> fieldList = getFieldList();

        List<FieldInfo> keyList = new ArrayList<>();

        for (FieldInfo f : fieldList) {

            if (f.isKey()) {
                keyList.add(f);
            }
        }

        return keyList;
    }

    public String getKeyType() {

        List<FieldInfo> keyList = getKeyList();

        if (keyList.size() > 1) {
            // 복합키 Json 문자열 처리
            return "String";
        } else {
            return getFlutterType(keyList.get(0));
        }
    }

    public String getReturnKey() {

        List<FieldInfo> keyList = getKeyList();

        if (keyList.size() == 1) {
            return "return " + keyList.get(0).getFieldName() + ";\n";
        }

        StringBuilder returnSb = new StringBuilder();
        returnSb.append(idt2(2) + "Map<String, dynamic> keyMap = {};\n");

        for (FieldInfo f : keyList) {
            String fName = f.getFieldName();
            returnSb.append(idt2(2) + "keyMap['" + fName + "'] = " + fName + ";\n");
        }

        returnSb.append(idt2(2) + "return jsonEncode(keyMap);\n");
        return returnSb.toString().trim();
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        // 생성자 파라미터 속성
        StringBuilder attrParamSb = new StringBuilder();
        StringBuilder attrListSb = new StringBuilder();

        StringBuilder copyWithParamSb = new StringBuilder();
        StringBuilder copyWithListSb = new StringBuilder();

        StringBuilder fromJsonSb = new StringBuilder();
        StringBuilder toJsonSb = new StringBuilder();
        StringBuilder getValueSb = new StringBuilder();

        for (FieldInfo f : fieldList) {
            String fName = f.getFieldName();
            attrParamSb.append(idt2(2) + "this." + fName + " = " + getDefalut(f) + ",\n");
            attrListSb.append(idt2() + "final " + getFlutterType(f) + " " + fName + ";\n");

            copyWithParamSb.append(idt2(2) + getFlutterType(f) + "? " + f.getFieldName() + ",\n");
            copyWithListSb.append(idt2(3) + fName + ": " + fName + " ?? this." + fName + ",\n");

            fromJsonSb.append(idt2(3) + fName + ": json['" + fName + "'] ?? " + getDefalut(f) + ",\n");

            toJsonSb.append(idt2(3) + "'" + fName + "': " + fName + ",\n");

            getValueSb.append(idt2(3) + "case '" + fName + "':\n");
            getValueSb.append(idt2(4) + "return " + fName + ";\n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("keyType", getKeyType());
        templateMap.put("attrParam", attrParamSb.toString().trim());
        templateMap.put("attrList", attrListSb.toString().trim());
        templateMap.put("copyWithParam", copyWithParamSb.toString().trim());
        templateMap.put("copyWithList", copyWithListSb.toString().trim());
        templateMap.put("fromJson", fromJsonSb.toString().trim());
        templateMap.put("toJson", toJsonSb.toString().trim());
        templateMap.put("getValue", getValueSb.toString().trim());
        templateMap.put("returnKey", getReturnKey());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getFileName() {
        return this.getEntityName().toLowerCase() + "_dto.dart";
    }
}
