/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-09-06 10:59:13
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileAssetMutationGqlController")
@SchemaMapping(typeName = "FlmFileAssetMutation")
public class FlmFileAssetMutationGqlController
        extends AbstractBaseMutationGqlController<FlmFileAsset.DTO, FlmFileAsset.Input, String> {

    public FlmFileAssetMutationGqlController(
            GqlService<FlmFileAsset.DTO, String> flmFileAssetGqlService, LoggedInfoService loggedInfoService) {
        super(flmFileAssetGqlService, loggedInfoService);
    }

    @Override
    protected FlmFileAsset.DTO inputToDTO(FlmFileAsset.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected FlmFileAsset.DTO idToDTO(String oid) {
        return FlmFileAsset.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "flmFileAsset")
    public FlmFileAssetMutationGate gateMutation() {
        return FlmFileAssetMutationGate.INSTANCE;
    }

    public static final class FlmFileAssetMutationGate {

        private static final FlmFileAssetMutationGate INSTANCE = new FlmFileAssetMutationGate();

        private FlmFileAssetMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
