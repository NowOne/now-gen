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

import com.nowone.cm.gen.source.SourceInfo;
import java.util.Map;

public abstract class AbstractRepositoryRsocketControllerGenerator extends AbstractResourceGenerator {

    public static final String ID = "RsocketRepositoryController";

    public AbstractRepositoryRsocketControllerGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        Map<String, String> template = controllerTemplate();
        template.put("controllerName", getControllerName(getVarEntityName()));
        template.put("inputGetterKey", template.get("dtoGetterKey"));
        return processTemplate(template);
    }

    public abstract String getControllerName(String varEntityName);

    public abstract String getResourceName(String beanVar, String entityName, String varEntityName);

    public String getSavePath() {
        return getProjectPath("persistence-rsocket-controller") + "/" + packageToPath()
                + "/persistence/rsocket/controller";
    }

    public String getFileName() {
        return getEntityName() + "RsocketFluxRepositoryController.java";
    }
}
