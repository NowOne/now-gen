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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginConfig;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginConfigMutationGqlController")
@SchemaMapping(typeName = "LoginConfigMutation")
public class LoginConfigMutationGqlController
        extends AbstractBaseMutationGqlController<LoginConfig.DTO, LoginConfig.Input, String> {

    public LoginConfigMutationGqlController(
            GqlService<LoginConfig.DTO, String> loginConfigGqlService, LoggedInfoService loggedInfoService) {
        super(loginConfigGqlService, loggedInfoService);
    }

    @Override
    protected LoginConfig.DTO inputToDTO(LoginConfig.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected LoginConfig.DTO idToDTO(String oid) {
        return LoginConfig.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "loginConfig")
    public LoginConfigMutationGate gateMutation() {
        return LoginConfigMutationGate.INSTANCE;
    }

    public static final class LoginConfigMutationGate {

        private static final LoginConfigMutationGate INSTANCE = new LoginConfigMutationGate();

        private LoginConfigMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
