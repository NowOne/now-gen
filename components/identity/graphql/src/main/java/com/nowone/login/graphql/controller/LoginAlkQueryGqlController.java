/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginAlk;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginAlkQueryGqlController")
@SchemaMapping(typeName = "LoginAlkQuery")
public class LoginAlkQueryGqlController extends AbstractBaseQueryGqlController<LoginAlk.DTO, String> {

    public LoginAlkQueryGqlController(
            GqlService<LoginAlk.DTO, String> loginAlkGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginAlkGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "loginAlk")
    public LoginAlkQueryGate gateQuery() {
        return LoginAlkQueryGate.INSTANCE;
    }

    public static final class LoginAlkQueryGate {
        private static final LoginAlkQueryGate INSTANCE = new LoginAlkQueryGate();

        private LoginAlkQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
