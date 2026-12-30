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

public class AbstractGraphQlSchemeGenerator extends AbstractGraphQlGenerator {

    public static final String ID = "GraphQlScheme";

    public AbstractGraphQlSchemeGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    // 트리 엔티티도 확장 스키마에는 같은 템플릿을 사용한다.
    @Override
    protected String getTemplatePath() {
        return templatePath;
    }

    @Override
    public String getFileName() {
        return fileStem() + ".scheme.graphqls";
    }
}
