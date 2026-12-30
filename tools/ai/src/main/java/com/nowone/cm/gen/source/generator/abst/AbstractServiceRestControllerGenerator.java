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

public abstract class AbstractServiceRestControllerGenerator extends AbstractResourceGenerator {

    public static final String ID = "RestServiceController";

    public AbstractServiceRestControllerGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        return processTemplate(controllerTemplate());
    }

    @Override
    public String getResourceName(String beanVar, String pureEntityName, String entityName) {
        return "${bean." + beanVar + "." + pureEntityName.toLowerCase() + ".service:default" + entityName + "Service}";
    }

    public String getSavePath() {
        return getProjectPath("service-rest-controller") + "/" + packageToPath() + "/service/rsocket/controller";
    }

    public String getFileName() {
        return getEntityName() + "ServiceRestController.java";
    }
}
