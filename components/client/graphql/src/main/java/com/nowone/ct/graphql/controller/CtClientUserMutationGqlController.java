/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClientUser;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientUserMutationGqlController")
@SchemaMapping(typeName = "CtClientUserMutation")
public class CtClientUserMutationGqlController
        extends AbstractBaseMutationGqlController<CtClientUser.DTO, CtClientUser.Input, String> {

    public CtClientUserMutationGqlController(
            GqlService<CtClientUser.DTO, String> ctClientUserGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientUserGqlService, loggedInfoService);
    }

    @Override
    protected CtClientUser.DTO inputToDTO(CtClientUser.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CtClientUser.DTO idToDTO(String oid) {
        return CtClientUser.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "ctClientUser")
    public CtClientUserMutationGate gateMutation() {
        return CtClientUserMutationGate.INSTANCE;
    }

    public static final class CtClientUserMutationGate {

        private static final CtClientUserMutationGate INSTANCE = new CtClientUserMutationGate();

        private CtClientUserMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
