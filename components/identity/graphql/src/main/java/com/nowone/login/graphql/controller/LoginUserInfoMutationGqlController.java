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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.graphql.service.LoginUserInfoGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("loginUserInfoMutationGqlController")
@SchemaMapping(typeName = "LoginUserInfoMutation")
public class LoginUserInfoMutationGqlController
        extends AbstractBaseMutationGqlController<LoginUserInfo.DTO, LoginUserInfo.Input, String> {

    protected final LoginUserInfoGqlService loginUserInfoGqlService;

    public LoginUserInfoMutationGqlController(
            LoginUserInfoGqlService loginUserInfoGqlService, LoggedInfoService loggedInfoInterService) {
        super(loginUserInfoGqlService, loggedInfoInterService);
        this.loginUserInfoGqlService = loginUserInfoGqlService;
    }

    @Override
    protected LoginUserInfo.DTO inputToDTO(LoginUserInfo.Input input) {
        return input.toDTO();
    }

    @Override
    protected LoginUserInfo.DTO idToDTO(String oid) {
        return LoginUserInfo.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "loginUserInfo")
    public LoginUserInfoMutationGate gateMutation() {
        return LoginUserInfoMutationGate.INSTANCE;
    }

    public static final class LoginUserInfoMutationGate {
        private static final LoginUserInfoMutationGate INSTANCE = new LoginUserInfoMutationGate();

        private LoginUserInfoMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "unlock")
    public String unlock(@Argument(name = "oid") String oid) {
        String actorOid = loggedInfoService.loginUser().getOid();
        return loginUserInfoGqlService.unlock(oid, actorOid);
    }

    @SchemaMapping(field = "initPassword")
    public String initPassword(@Argument(name = "oid") String oid, @Argument(name = "newPassword") String newPassword) {
        String actorOid = loggedInfoService.loginUser().getOid();
        return loginUserInfoGqlService.initPassword(oid, newPassword, actorOid);
    }
}
