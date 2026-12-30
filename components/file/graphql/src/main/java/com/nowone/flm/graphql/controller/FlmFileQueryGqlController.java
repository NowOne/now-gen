/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.graphql.service.FlmFileGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileQueryGqlController")
@SchemaMapping(typeName = "FlmFileQuery")
public class FlmFileQueryGqlController extends AbstractBaseQueryGqlController<FlmFile.DTO, String> {

    public FlmFileQueryGqlController(FlmFileGqlService flmFileGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmFileGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "flmFile")
    public FlmFileQueryGate gateQuery() {
        return FlmFileQueryGate.INSTANCE;
    }

    public static final class FlmFileQueryGate {

        private static final FlmFileQueryGate INSTANCE = new FlmFileQueryGate();

        private FlmFileQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
