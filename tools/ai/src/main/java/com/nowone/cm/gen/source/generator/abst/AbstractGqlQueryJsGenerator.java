package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import java.util.Map;
import java.util.stream.Collectors;

public abstract class AbstractGqlQueryJsGenerator extends AbstractSourceGenerator {

    public static final String ID = "GqlQueryJs";

    public AbstractGqlQueryJsGenerator(SourceInfo sourceInfo, String templatePath) {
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
        Map<String, String> templateMap = getBaseTemplateMap();
        String key = templateMap.get("idName");
        String type = getGraphQlType(key, templateMap.get("idType"));
        templateMap.put("varIdList", "$" + key + ": " + type + "!");
        templateMap.put("varIdList2", key + ": $" + key);
        templateMap.put(
                "attrList",
                getFieldList().stream().map(FieldInfo::getFieldName).collect(Collectors.joining("\n        ")));
        templateMap.put("varPropsName", "${" + getVarEntityName() + "Props}");
        return processTemplate(templateMap);
    }

    @Override
    public String getSavePath() {
        return SourceInfo.JS_ROOT + "info/" + sourceInfo.getProjectHead();
    }

    @Override
    public String getFileName() {
        return sourceInfo.getProjectHead() + "." + sourceInfo.jsEntityName() + ".gql.query.js";
    }
}
