/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.graphql.service.FlmFileFolderGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileFolderQueryGqlController")
@SchemaMapping(typeName = "FlmFileFolderQuery")
public class FlmFileFolderQueryGqlController extends AbstractBaseQueryGqlController<FlmFileFolder.DTO, String> {

    protected final FlmFileFolderGqlService flmFileFolderGqlService;

    public FlmFileFolderQueryGqlController(
            FlmFileFolderGqlService flmFileFolderGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmFileFolderGqlService, loggedInfoInterService);

        this.flmFileFolderGqlService = flmFileFolderGqlService;
    }

    @QueryMapping(name = "flmFileFolder")
    public FlmFileFolderQueryGate gateQuery() {
        return FlmFileFolderQueryGate.INSTANCE;
    }

    public static final class FlmFileFolderQueryGate {

        private static final FlmFileFolderQueryGate INSTANCE = new FlmFileFolderQueryGate();

        private FlmFileFolderQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
