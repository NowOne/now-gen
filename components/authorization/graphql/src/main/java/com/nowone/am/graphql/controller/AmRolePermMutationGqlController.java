/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 17:09:18
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRolePermMutationGqlController")
@SchemaMapping(typeName = "AmRolePermMutation")
public class AmRolePermMutationGqlController
        extends AbstractBaseMutationGqlController<AmRolePerm.DTO, AmRolePerm.Input, String> {

    public AmRolePermMutationGqlController(
            GqlService<AmRolePerm.DTO, String> amRolePermGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRolePermGqlService, loggedInfoInterService);
    }

    @Override
    protected AmRolePerm.DTO inputToDTO(AmRolePerm.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmRolePerm.DTO idToDTO(String oid) {
        return AmRolePerm.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amRolePerm")
    public AmRolePermMutationGate gateMutation() {
        return AmRolePermMutationGate.INSTANCE;
    }

    public static final class AmRolePermMutationGate {
        private static final AmRolePermMutationGate INSTANCE = new AmRolePermMutationGate();

        private AmRolePermMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
