/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginInUser;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginInUserQueryGqlController")
@SchemaMapping(typeName = "LoginInUserQuery")
public class LoginInUserQueryGqlController extends AbstractBaseQueryGqlController<LoginInUser.DTO, String> {

    public LoginInUserQueryGqlController(
            GqlService<LoginInUser.DTO, String> loginInUserGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginInUserGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "loginInUser")
    public LoginInUserQueryGate gateQuery() {
        return LoginInUserQueryGate.INSTANCE;
    }

    public static final class LoginInUserQueryGate {
        private static final LoginInUserQueryGate INSTANCE = new LoginInUserQueryGate();

        private LoginInUserQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
