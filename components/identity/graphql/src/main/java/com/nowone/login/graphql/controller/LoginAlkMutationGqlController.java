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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginAlk;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginAlkMutationGqlController")
@SchemaMapping(typeName = "LoginAlkMutation")
public class LoginAlkMutationGqlController
        extends AbstractBaseMutationGqlController<LoginAlk.DTO, LoginAlk.Input, String> {

    public LoginAlkMutationGqlController(
            GqlService<LoginAlk.DTO, String> loginAlkGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginAlkGqlService, loggedInfoInterService);
    }

    @Override
    protected LoginAlk.DTO inputToDTO(LoginAlk.Input input) {
        return input.toDTO();
    }

    @Override
    protected LoginAlk.DTO idToDTO(String oid) {
        return LoginAlk.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "loginAlk")
    public LoginAlkMutationGate gateMutation() {
        return LoginAlkMutationGate.INSTANCE;
    }

    public static final class LoginAlkMutationGate {
        private static final LoginAlkMutationGate INSTANCE = new LoginAlkMutationGate();

        private LoginAlkMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
