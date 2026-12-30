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
import java.util.List;
import java.util.Map;

public abstract class AbstractFlutterAdminGridConfigGenerator extends AbstractSourceGenerator {

    public static final String ID = "FlutterGraphQlGridConfig";

    public AbstractFlutterAdminGridConfigGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    protected String getColumnInfoList() {
        List<FieldInfo> fieldList = getFieldList();
        StringBuilder sb = new StringBuilder();

        for (FieldInfo f : fieldList) {

            if ("useYn".equals(f.getFieldName()) || f.getFieldName().endsWith("Time")) {
                sb.append(idt2(2) + "CmmGridColumnInfo(\n");
            } else {
                sb.append(idt2(2) + "const CmmGridColumnInfo(\n");
            }

            sb.append(idt2(3) + "title: '" + f.getFieldName() + "',\n");
            sb.append(idt2(3) + "field: '" + f.getFieldName() + "',\n");
            if (f.isKey()) {
                sb.append(idt2(3) + "isKey: true,\n");
                sb.append(idt2(3) + "enableRowChecked: true,\n");
                sb.append(idt2(3) + "hide: true,\n");
            }

            sb.append(idt2(3) + "searchOp: OpType.equal,\n");
            sb.append(idt2(3) + "isAddForm: true,\n");
            sb.append(idt2(3) + "isEditForm: true,\n");

            if (!f.isNullable()) {
                sb.append(idt2(3) + "isRequiredForm: true,\n");
            }

            sb.append(idt2(3) + "textAlign: TextAlign.center,\n");

            if ("useYn".equals(f.getFieldName())) {
                sb.append(idt2(3) + "fieldTypeInfo: FormFieldTypeInfo.selectYNBool(defaultValue: 'Y'),\n");
            }

            if (f.getFieldName().endsWith("Time")) {
                sb.append(idt2(3) + "fieldTypeInfo: FormFieldTypeInfo.date(),\n");
            }

            sb.append(idt2(2) + "),\n");
        }

        return sb.toString();
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();
        String entityName = getEntityName();
        String varEntityName = CamelSnakeUtil.toLower(entityName);
        String dallarVarEntityName = "$" + CamelSnakeUtil.toLower(entityName);
        StringBuilder attrListSb = new StringBuilder();
        StringBuilder varIdListSb = new StringBuilder();
        StringBuilder varIdList2Sb = new StringBuilder();

        StringBuilder idValueListSb = new StringBuilder();
        StringBuilder allValueListSb = new StringBuilder();

        for (FieldInfo f : fieldList) {

            if (f.isKey()) {

                varIdListSb.append("'" + f.getFieldName() + "', ");
                varIdList2Sb.append(f.getFieldName() + ": $" + f.getFieldName() + ", ");

                idValueListSb.append("\"" + f.getFieldName() + "\": \"" + f.getFieldName() + "\", \n");
            }

            attrListSb.append(idt2(2) + "'" + f.getFieldName() + "',\n");

            allValueListSb.append(idt() + "\"" + f.getFieldName() + "\": \"" + f.getFieldName() + "\", \n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("dallarVarEntityName", dallarVarEntityName);
        templateMap.put("attrList", attrListSb.toString().trim());
        templateMap.put("varIdList", this.trimLastChar(varIdListSb.toString().trim()));
        templateMap.put("varIdList2", this.trimLastChar(varIdList2Sb.toString().trim()));

        templateMap.put("gridColumnInfoList", getColumnInfoList().trim());

        templateMap.put(
                "idValueList", this.trimLastChar(idValueListSb.toString().trim()));
        templateMap.put(
                "allValueList", this.trimLastChar(allValueListSb.toString().trim()));

        String result = processTemplate(templateMap);

        return result;
    }

    public String getFileName() {
        return this.getEntityName().toLowerCase() + "_admin_grid_config.dart";
    }
}
