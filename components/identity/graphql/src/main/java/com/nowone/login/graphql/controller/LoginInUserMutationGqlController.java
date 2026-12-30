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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginInUser;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginInUserMutationGqlController")
@SchemaMapping(typeName = "LoginInUserMutation")
public class LoginInUserMutationGqlController
        extends AbstractBaseMutationGqlController<LoginInUser.DTO, LoginInUser.Input, String> {

    public LoginInUserMutationGqlController(
            GqlService<LoginInUser.DTO, String> loginInUserGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginInUserGqlService, loggedInfoInterService);
    }

    @Override
    protected LoginInUser.DTO inputToDTO(LoginInUser.Input input) {
        return input.toDTO();
    }

    @Override
    protected LoginInUser.DTO idToDTO(String oid) {
        return LoginInUser.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "loginInUser")
    public LoginInUserMutationGate gateMutation() {
        return LoginInUserMutationGate.INSTANCE;
    }

    public static final class LoginInUserMutationGate {
        private static final LoginInUserMutationGate INSTANCE = new LoginInUserMutationGate();

        private LoginInUserMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
