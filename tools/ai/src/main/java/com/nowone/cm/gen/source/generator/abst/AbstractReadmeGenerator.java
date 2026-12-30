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

public abstract class AbstractReadmeGenerator extends AbstractSourceGenerator {

    public static final String ID = "README";

    public AbstractReadmeGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {

        Map<String, String> templateMap = getBaseTemplateMap();
        templateMap.put("prefix", this.getPrefix());
        templateMap.put("projectName", this.getProjectName());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectRootPath();
    }

    public String getFileName() {
        return "README.md";
    }
}
