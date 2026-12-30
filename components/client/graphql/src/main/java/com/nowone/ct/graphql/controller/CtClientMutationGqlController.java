/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:10
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClient;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientMutationGqlController")
@SchemaMapping(typeName = "CtClientMutation")
public class CtClientMutationGqlController
        extends AbstractBaseMutationGqlController<CtClient.DTO, CtClient.Input, String> {

    public CtClientMutationGqlController(
            GqlService<CtClient.DTO, String> ctClientGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientGqlService, loggedInfoService);
    }

    @Override
    protected CtClient.DTO inputToDTO(CtClient.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CtClient.DTO idToDTO(String oid) {
        return CtClient.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "ctClient")
    public CtClientMutationGate gateMutation() {
        return CtClientMutationGate.INSTANCE;
    }

    public static final class CtClientMutationGate {

        private static final CtClientMutationGate INSTANCE = new CtClientMutationGate();

        private CtClientMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
