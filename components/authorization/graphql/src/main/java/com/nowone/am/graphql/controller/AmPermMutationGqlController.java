/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermMutationGqlController")
@SchemaMapping(typeName = "AmPermMutation")
public class AmPermMutationGqlController extends AbstractBaseMutationGqlController<AmPerm.DTO, AmPerm.Input, String> {

    public AmPermMutationGqlController(
            GqlService<AmPerm.DTO, String> amPermGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermGqlService, loggedInfoInterService);
    }

    @Override
    protected AmPerm.DTO inputToDTO(AmPerm.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmPerm.DTO idToDTO(String oid) {
        return AmPerm.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amPerm")
    public AmPermMutationGate gateMutation() {
        return AmPermMutationGate.INSTANCE;
    }

    public static final class AmPermMutationGate {
        private static final AmPermMutationGate INSTANCE = new AmPermMutationGate();

        private AmPermMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
