/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 13:05:07
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRoleQueryGqlController")
@SchemaMapping(typeName = "AmRoleQuery")
public class AmRoleQueryGqlController extends AbstractBaseQueryGqlController<AmRole.DTO, String> {

    public AmRoleQueryGqlController(
            GqlService<AmRole.DTO, String> amRoleGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRoleGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amRole")
    public AmRoleQueryGate gateQuery() {
        return AmRoleQueryGate.INSTANCE;
    }

    public static final class AmRoleQueryGate {
        private static final AmRoleQueryGate INSTANCE = new AmRoleQueryGate();

        private AmRoleQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
