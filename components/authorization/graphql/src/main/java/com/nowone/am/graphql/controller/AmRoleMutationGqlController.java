/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 13:05:07
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRoleMutationGqlController")
@SchemaMapping(typeName = "AmRoleMutation")
public class AmRoleMutationGqlController extends AbstractBaseMutationGqlController<AmRole.DTO, AmRole.Input, String> {

    public AmRoleMutationGqlController(
            GqlService<AmRole.DTO, String> amRoleGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRoleGqlService, loggedInfoInterService);
    }

    @Override
    protected AmRole.DTO inputToDTO(AmRole.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmRole.DTO idToDTO(String oid) {
        return AmRole.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amRole")
    public AmRoleMutationGate gateMutation() {
        return AmRoleMutationGate.INSTANCE;
    }

    public static final class AmRoleMutationGate {
        private static final AmRoleMutationGate INSTANCE = new AmRoleMutationGate();

        private AmRoleMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
