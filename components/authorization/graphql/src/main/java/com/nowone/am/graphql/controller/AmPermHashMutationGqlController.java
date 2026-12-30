/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:49:37
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermHashMutationGqlController")
@SchemaMapping(typeName = "AmPermHashMutation")
public class AmPermHashMutationGqlController
        extends AbstractBaseMutationGqlController<AmPermHash.DTO, AmPermHash.Input, String> {

    public AmPermHashMutationGqlController(
            GqlService<AmPermHash.DTO, String> amPermHashGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermHashGqlService, loggedInfoInterService);
    }

    @Override
    protected AmPermHash.DTO inputToDTO(AmPermHash.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmPermHash.DTO idToDTO(String oid) {
        return AmPermHash.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amPermHash")
    public AmPermHashMutationGate gateMutation() {
        return AmPermHashMutationGate.INSTANCE;
    }

    public static final class AmPermHashMutationGate {
        private static final AmPermHashMutationGate INSTANCE = new AmPermHashMutationGate();

        private AmPermHashMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
