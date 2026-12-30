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

public abstract class AbstractGqlServiceImplGenerator extends AbstractSourceGenerator {

    public static final String ID = "GqlServiceImpl";

    public AbstractGqlServiceImplGenerator(SourceInfo sourceInfo, String templatePath) {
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

        String entityName = entityInfo.getEntityName();
        String varEntityName = CamelSnakeUtil.toLower(entityName);

        StringBuilder keyCallParmasSb = new StringBuilder();
        String beanVar = getProjectHead();
        String pureEntityName = entityName.substring(beanVar.length());

        String serviceName = "default" + entityName + "GqlFluxService";

        String resouceName = getResourceName(beanVar, pureEntityName, entityName);
        // String resouceName =
        // "${bean."+beanVar+"."+entityName.toLowerCase()+".flux.service:default"+entityName+"FluxService}";

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("resouceName", resouceName);
        templateMap.put("serviceName", serviceName);

        String keyCallParams = templateMap.get("keyCallParams");

        if (entityInfo.isCompositeKey()) {
            keyCallParams = "new " + entityName + ".Id(" + keyCallParams + ")";

            templateMap.put("keyCallParams", keyCallParams);

            templateMap.put("newId", keyCallParams);
        }

        String result = processTemplate(templateMap);

        return result;
    }

    public String getResourceName(String beanVar, String pureEntityName, String entityName) {
        return "${bean." + beanVar + "." + pureEntityName.toLowerCase() + ".service:default" + entityName + "Service}";
    }
}
