/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClientUri;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientUriMutationGqlController")
@SchemaMapping(typeName = "CtClientUriMutation")
public class CtClientUriMutationGqlController
        extends AbstractBaseMutationGqlController<CtClientUri.DTO, CtClientUri.Input, String> {

    public CtClientUriMutationGqlController(
            GqlService<CtClientUri.DTO, String> ctClientUriGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientUriGqlService, loggedInfoService);
    }

    @Override
    protected CtClientUri.DTO inputToDTO(CtClientUri.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CtClientUri.DTO idToDTO(String oid) {
        return CtClientUri.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "ctClientUri")
    public CtClientUriMutationGate gateMutation() {
        return CtClientUriMutationGate.INSTANCE;
    }

    public static final class CtClientUriMutationGate {

        private static final CtClientUriMutationGate INSTANCE = new CtClientUriMutationGate();

        private CtClientUriMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
