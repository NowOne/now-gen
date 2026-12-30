/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-13 17:58:01
 */

package com.nowone.login.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginConfig;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginConfigQueryGqlController")
@SchemaMapping(typeName = "LoginConfigQuery")
public class LoginConfigQueryGqlController extends AbstractBaseQueryGqlController<LoginConfig.DTO, String> {

    public LoginConfigQueryGqlController(
            GqlService<LoginConfig.DTO, String> loginConfigGqlService, LoggedInfoService loggedInfoService) {
        super(loginConfigGqlService, loggedInfoService);
    }

    @QueryMapping(name = "loginConfig")
    public LoginConfigQueryGate gateQuery() {
        return LoginConfigQueryGate.INSTANCE;
    }

    public static final class LoginConfigQueryGate {

        private static final LoginConfigQueryGate INSTANCE = new LoginConfigQueryGate();

        private LoginConfigQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
