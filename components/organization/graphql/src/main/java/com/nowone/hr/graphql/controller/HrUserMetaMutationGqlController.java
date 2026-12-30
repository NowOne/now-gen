/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUserMeta;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrUserMetaMutationGqlController")
@SchemaMapping(typeName = "HrUserMetaMutation")
public class HrUserMetaMutationGqlController
        extends AbstractBaseMutationGqlController<HrUserMeta.DTO, HrUserMeta.Input, String> {

    public HrUserMetaMutationGqlController(
            GqlService<HrUserMeta.DTO, String> hrUserMetaGqlService, LoggedInfoService loggedInfoService) {
        super(hrUserMetaGqlService, loggedInfoService);
    }

    @Override
    protected HrUserMeta.DTO inputToDTO(HrUserMeta.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected HrUserMeta.DTO idToDTO(String oid) {
        return HrUserMeta.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "hrUserMeta")
    public HrUserMetaMutationGate gateMutation() {
        return HrUserMetaMutationGate.INSTANCE;
    }

    public static final class HrUserMetaMutationGate {
        private static final HrUserMetaMutationGate INSTANCE = new HrUserMetaMutationGate();

        private HrUserMetaMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
