/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-09-06 10:59:13
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileAssetQueryGqlController")
@SchemaMapping(typeName = "FlmFileAssetQuery")
public class FlmFileAssetQueryGqlController extends AbstractBaseQueryGqlController<FlmFileAsset.DTO, String> {

    public FlmFileAssetQueryGqlController(
            GqlService<FlmFileAsset.DTO, String> flmFileAssetGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmFileAssetGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "flmFileAsset")
    public FlmFileAssetQueryGate gateQuery() {
        return FlmFileAssetQueryGate.INSTANCE;
    }

    public static final class FlmFileAssetQueryGate {

        private static final FlmFileAssetQueryGate INSTANCE = new FlmFileAssetQueryGate();

        private FlmFileAssetQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
