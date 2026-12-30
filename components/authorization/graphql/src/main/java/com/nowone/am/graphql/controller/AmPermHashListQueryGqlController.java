/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:50:00
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermHashListQueryGqlController")
@SchemaMapping(typeName = "AmPermHashListQuery")
public class AmPermHashListQueryGqlController extends AbstractBaseQueryGqlController<AmPermHashList.DTO, String> {

    public AmPermHashListQueryGqlController(
            GqlService<AmPermHashList.DTO, String> amPermHashListGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermHashListGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amPermHashList")
    public AmPermHashListQueryGate gateQuery() {
        return AmPermHashListQueryGate.INSTANCE;
    }

    public static final class AmPermHashListQueryGate {
        private static final AmPermHashListQueryGate INSTANCE = new AmPermHashListQueryGate();

        private AmPermHashListQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
