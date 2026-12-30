/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.gen.source.generator.mvc;

import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.abst.AbstractRepositoryRestControllerGenerator;

public class RepositoryRestControllerGenerator extends AbstractRepositoryRestControllerGenerator {

    public RepositoryRestControllerGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    public String getSavePath() {
        return getProjectPath("persistence-rest-controller") + "/" + packageToPath() + "/persistence/rest/controller";
    }

    public String getFileName() {
        return getEntityName() + "RestRepositoryController.java";
    }
}
