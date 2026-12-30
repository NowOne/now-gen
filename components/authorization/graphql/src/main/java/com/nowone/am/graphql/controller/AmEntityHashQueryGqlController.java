/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amEntityHashQueryGqlController")
@SchemaMapping(typeName = "AmEntityHashQuery")
public class AmEntityHashQueryGqlController extends AbstractBaseQueryGqlController<AmEntityHash.DTO, String> {

    public AmEntityHashQueryGqlController(
            GqlService<AmEntityHash.DTO, String> amEntityHashGqlService, LoggedInfoService loggedInfoInterService) {
        super(amEntityHashGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amEntityHash")
    public AmEntityHashQueryGate gateQuery() {
        return AmEntityHashQueryGate.INSTANCE;
    }

    public static final class AmEntityHashQueryGate {

        private static final AmEntityHashQueryGate INSTANCE = new AmEntityHashQueryGate();

        private AmEntityHashQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
