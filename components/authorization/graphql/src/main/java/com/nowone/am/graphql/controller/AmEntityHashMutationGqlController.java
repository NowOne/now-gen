/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amEntityHashMutationGqlController")
@SchemaMapping(typeName = "AmEntityHashMutation")
public class AmEntityHashMutationGqlController
        extends AbstractBaseMutationGqlController<AmEntityHash.DTO, AmEntityHash.Input, String> {

    public AmEntityHashMutationGqlController(
            GqlService<AmEntityHash.DTO, String> amEntityHashGqlService, LoggedInfoService loggedInfoInterService) {
        super(amEntityHashGqlService, loggedInfoInterService);
    }

    @Override
    protected AmEntityHash.DTO inputToDTO(AmEntityHash.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmEntityHash.DTO idToDTO(String oid) {
        return AmEntityHash.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amEntityHash")
    public AmEntityHashMutationGate gateMutation() {
        return AmEntityHashMutationGate.INSTANCE;
    }

    public static final class AmEntityHashMutationGate {

        private static final AmEntityHashMutationGate INSTANCE = new AmEntityHashMutationGate();

        private AmEntityHashMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
