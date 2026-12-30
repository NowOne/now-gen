/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileItem;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileItemMutationGqlController")
@SchemaMapping(typeName = "FlmFileItemMutation")
public class FlmFileItemMutationGqlController
        extends AbstractBaseMutationGqlController<FlmFileItem.DTO, FlmFileItem.Input, String> {

    public FlmFileItemMutationGqlController(
            GqlService<FlmFileItem.DTO, String> flmFileItemGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmFileItemGqlService, loggedInfoInterService);
    }

    @Override
    protected FlmFileItem.DTO inputToDTO(FlmFileItem.Input input) {
        return input.toDTO();
    }

    @Override
    protected FlmFileItem.DTO idToDTO(String oid) {
        return FlmFileItem.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "flmFileItem")
    public FlmFileItemMutationGate gateMutation() {
        return FlmFileItemMutationGate.INSTANCE;
    }

    public static final class FlmFileItemMutationGate {

        private static final FlmFileItemMutationGate INSTANCE = new FlmFileItemMutationGate();

        private FlmFileItemMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
