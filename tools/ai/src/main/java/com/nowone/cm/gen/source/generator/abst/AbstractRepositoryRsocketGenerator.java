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

public abstract class AbstractRepositoryRsocketGenerator extends AbstractResourceGenerator {

    public static final String ID = "RsocketRepository";

    public AbstractRepositoryRsocketGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        Map<String, String> template = resourceTemplate();
        template.put("setterKey", setterKey(3).trim());
        template.put("buildIdSetter", buildIdSetter(3).trim());
        template.put("serviceName", getVarEntityName() + "RsocketFluxRepository");
        return processTemplate(template);
    }

    public abstract String getResourceName(String beanVar, String entityName, String varEntityName);

    public String getSavePath() {
        return getProjectPath("persistence-rsocket") + "/" + packageToPath() + "/persistence/rsocket";
    }

    public String getFileName() {
        return getEntityName() + "RsocketFluxRepository.java";
    }
}
