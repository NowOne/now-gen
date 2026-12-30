/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmAttach;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmAttachMutationGqlController")
@SchemaMapping(typeName = "FlmAttachMutation")
public class FlmAttachMutationGqlController
        extends AbstractBaseMutationGqlController<FlmAttach.DTO, FlmAttach.Input, String> {

    public FlmAttachMutationGqlController(
            GqlService<FlmAttach.DTO, String> flmAttachGqlService, LoggedInfoService loggedInfoService) {
        super(flmAttachGqlService, loggedInfoService);
    }

    @Override
    protected FlmAttach.DTO inputToDTO(FlmAttach.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected FlmAttach.DTO idToDTO(String oid) {
        return FlmAttach.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "flmAttach")
    public FlmAttachMutationGate gateMutation() {
        return FlmAttachMutationGate.INSTANCE;
    }

    public static final class FlmAttachMutationGate {

        private static final FlmAttachMutationGate INSTANCE = new FlmAttachMutationGate();

        private FlmAttachMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
