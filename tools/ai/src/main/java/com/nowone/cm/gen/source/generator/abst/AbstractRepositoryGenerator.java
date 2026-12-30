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

public abstract class AbstractRepositoryGenerator extends AbstractResourceGenerator {

    public static final String ID = "Repository";

    public AbstractRepositoryGenerator(SourceInfo sourceInfo, String templatePath) {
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

    public String getSavePath() {
        return getProjectPath("api") + "/" + packageToPath() + "/persistence";
    }

    public String getFileName() {
        return getEntityName() + "Repository.java";
    }
}
