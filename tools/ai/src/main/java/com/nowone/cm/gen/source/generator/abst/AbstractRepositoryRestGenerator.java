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

public abstract class AbstractRepositoryRestGenerator extends AbstractSourceGenerator {

    public static final String ID = "RestRepository";

    public AbstractRepositoryRestGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        Map<String, String> template = restClientTemplate();
        template.put("restClient", template.get("projectHead") + "RestClient");
        return processTemplate(template);
    }

    public String getSavePath() {
        return getProjectPath("persistence-rest") + "/" + packageToPath() + "/persistence/rest";
    }

    public String getFileName() {
        return getEntityName() + "RestMvcRepository.java";
    }
}
