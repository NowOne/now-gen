/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.graphql.service.LoginUserInfoGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginUserInfoQueryGqlController")
@SchemaMapping(typeName = "LoginUserInfoQuery")
public class LoginUserInfoQueryGqlController extends AbstractBaseQueryGqlController<LoginUserInfo.DTO, String> {

    public LoginUserInfoQueryGqlController(
            LoginUserInfoGqlService loginUserInfoGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginUserInfoGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "loginUserInfo")
    public LoginUserInfoQueryGate gateQuery() {
        return LoginUserInfoQueryGate.INSTANCE;
    }

    public static final class LoginUserInfoQueryGate {
        private static final LoginUserInfoQueryGate INSTANCE = new LoginUserInfoQueryGate();

        private LoginUserInfoQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
