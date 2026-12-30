/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 17:09:18
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRolePermQueryGqlController")
@SchemaMapping(typeName = "AmRolePermQuery")
public class AmRolePermQueryGqlController extends AbstractBaseQueryGqlController<AmRolePerm.DTO, String> {

    public AmRolePermQueryGqlController(
            GqlService<AmRolePerm.DTO, String> amRolePermGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRolePermGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amRolePerm")
    public AmRolePermQueryGate gateQuery() {
        return AmRolePermQueryGate.INSTANCE;
    }

    public static final class AmRolePermQueryGate {
        private static final AmRolePermQueryGate INSTANCE = new AmRolePermQueryGate();

        private AmRolePermQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
