/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:49:37
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermHashQueryGqlController")
@SchemaMapping(typeName = "AmPermHashQuery")
public class AmPermHashQueryGqlController extends AbstractBaseQueryGqlController<AmPermHash.DTO, String> {

    public AmPermHashQueryGqlController(
            GqlService<AmPermHash.DTO, String> amPermHashGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermHashGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amPermHash")
    public AmPermHashQueryGate gateQuery() {
        return AmPermHashQueryGate.INSTANCE;
    }

    public static final class AmPermHashQueryGate {
        private static final AmPermHashQueryGate INSTANCE = new AmPermHashQueryGate();

        private AmPermHashQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
