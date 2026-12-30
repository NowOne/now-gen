/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginHistory;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginHistoryQueryGqlController")
@SchemaMapping(typeName = "LoginHistoryQuery")
public class LoginHistoryQueryGqlController extends AbstractBaseQueryGqlController<LoginHistory.DTO, String> {

    public LoginHistoryQueryGqlController(
            GqlService<LoginHistory.DTO, String> loginHistoryGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginHistoryGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "loginHistory")
    public LoginHistoryQueryGate gateQuery() {
        return LoginHistoryQueryGate.INSTANCE;
    }

    public static final class LoginHistoryQueryGate {
        private static final LoginHistoryQueryGate INSTANCE = new LoginHistoryQueryGate();

        private LoginHistoryQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
