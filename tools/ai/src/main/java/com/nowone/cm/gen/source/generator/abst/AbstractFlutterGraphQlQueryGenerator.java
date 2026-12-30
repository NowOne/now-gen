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

public abstract class AbstractFlutterGraphQlQueryGenerator extends AbstractSourceGenerator {

    public static final String ID = "FlutterGraphQlQuery";

    public AbstractFlutterGraphQlQueryGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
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

                varIdListSb.append(idt() + "$" + f.getFieldName() + ": "
                        + getGraphQlType(f.getFieldName(), f.getFieldType()) + "!,");
                varIdList2Sb.append(f.getFieldName() + ": $" + f.getFieldName() + ", ");

                idValueListSb.append("\"" + f.getFieldName() + "\": \"" + f.getFieldName() + "\", \n");
            }

            attrListSb.append(idt2(6) + f.getFieldName() + "\n");

            allValueListSb.append(idt() + "\"" + f.getFieldName() + "\": \"" + f.getFieldName() + "\", \n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("dallarVarEntityName", dallarVarEntityName);
        templateMap.put("attrList", attrListSb.toString().trim());
        templateMap.put("varIdList", this.trimLastChar(varIdListSb.toString().trim()));
        templateMap.put("varIdList2", this.trimLastChar(varIdList2Sb.toString().trim()));

        templateMap.put(
                "idValueList", this.trimLastChar(idValueListSb.toString().trim()));
        templateMap.put(
                "allValueList", this.trimLastChar(allValueListSb.toString().trim()));

        String result = processTemplate(templateMap);

        return result;
    }

    public String getFileName() {
        return this.getEntityName().toLowerCase() + "_graphql_query.dart";
    }
}
