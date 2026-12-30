/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:50:00
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermHashListMutationGqlController")
@SchemaMapping(typeName = "AmPermHashListMutation")
public class AmPermHashListMutationGqlController
        extends AbstractBaseMutationGqlController<AmPermHashList.DTO, AmPermHashList.Input, String> {

    public AmPermHashListMutationGqlController(
            GqlService<AmPermHashList.DTO, String> amPermHashListGqlService, LoggedInfoService loggedInfoService) {
        super(amPermHashListGqlService, loggedInfoService);
    }

    @Override
    protected AmPermHashList.DTO inputToDTO(AmPermHashList.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected AmPermHashList.DTO idToDTO(String oid) {
        return AmPermHashList.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "amPermHashList")
    public AmPermHashListMutationGate gateMutation() {
        return AmPermHashListMutationGate.INSTANCE;
    }

    public static final class AmPermHashListMutationGate {
        private static final AmPermHashListMutationGate INSTANCE = new AmPermHashListMutationGate();

        private AmPermHashListMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
