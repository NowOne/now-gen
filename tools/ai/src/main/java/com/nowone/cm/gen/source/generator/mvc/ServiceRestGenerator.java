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
import com.nowone.cm.gen.source.generator.abst.AbstractServiceRestGenerator;

public class ServiceRestGenerator extends AbstractServiceRestGenerator {

    public ServiceRestGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    public String getSavePath() {
        return getProjectPath("service-rest") + "/" + packageToPath() + "/service/rest";
    }

    public String getFileName() {
        return "Rest" + getEntityName() + "Service.java";
    }
}
