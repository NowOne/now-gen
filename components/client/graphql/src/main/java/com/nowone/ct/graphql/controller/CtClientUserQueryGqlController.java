/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClientUser;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientUserQueryGqlController")
@SchemaMapping(typeName = "CtClientUserQuery")
public class CtClientUserQueryGqlController extends AbstractBaseQueryGqlController<CtClientUser.DTO, String> {

    public CtClientUserQueryGqlController(
            GqlService<CtClientUser.DTO, String> ctClientUserGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientUserGqlService, loggedInfoService);
    }

    @QueryMapping(name = "ctClientUser")
    public CtClientUserQueryGate gateQuery() {
        return CtClientUserQueryGate.INSTANCE;
    }

    public static final class CtClientUserQueryGate {

        private static final CtClientUserQueryGate INSTANCE = new CtClientUserQueryGate();

        private CtClientUserQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
