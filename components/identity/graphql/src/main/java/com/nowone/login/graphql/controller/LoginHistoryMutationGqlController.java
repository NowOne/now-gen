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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginHistory;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginHistoryMutationGqlController")
@SchemaMapping(typeName = "LoginHistoryMutation")
public class LoginHistoryMutationGqlController
        extends AbstractBaseMutationGqlController<LoginHistory.DTO, LoginHistory.Input, String> {

    public LoginHistoryMutationGqlController(
            GqlService<LoginHistory.DTO, String> loginHistoryGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginHistoryGqlService, loggedInfoInterService);
    }

    @Override
    protected LoginHistory.DTO inputToDTO(LoginHistory.Input input) {
        return input.toDTO();
    }

    @Override
    protected LoginHistory.DTO idToDTO(String oid) {
        return LoginHistory.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "loginHistory")
    public LoginHistoryMutationGate gateMutation() {
        return LoginHistoryMutationGate.INSTANCE;
    }

    public static final class LoginHistoryMutationGate {
        private static final LoginHistoryMutationGate INSTANCE = new LoginHistoryMutationGate();

        private LoginHistoryMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
