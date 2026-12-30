/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrGroupMetaMutationGqlController")
@SchemaMapping(typeName = "HrGroupMetaMutation")
public class HrGroupMetaMutationGqlController
        extends AbstractBaseMutationGqlController<HrGroupMeta.DTO, HrGroupMeta.Input, String> {

    public HrGroupMetaMutationGqlController(
            GqlService<HrGroupMeta.DTO, String> hrGroupMetaGqlService, LoggedInfoService loggedInfoService) {
        super(hrGroupMetaGqlService, loggedInfoService);
    }

    @Override
    protected HrGroupMeta.DTO inputToDTO(HrGroupMeta.Input input) {
        return input.toDTO();
    }

    @Override
    protected HrGroupMeta.DTO idToDTO(String oid) {
        CmUserInfo userInfo = loggedInfoService.loginUser();

        String userOid = null;
        if (userInfo != null) {
            userOid = userInfo.getOid();
        }

        return HrGroupMeta.DTO.builder().oid(oid).updateUser(userOid).build();
    }

    @MutationMapping(name = "hrGroupMeta")
    public HrGroupMetaMutationGate gateMutation() {
        return HrGroupMetaMutationGate.INSTANCE;
    }

    public static final class HrGroupMetaMutationGate {
        private static final HrGroupMetaMutationGate INSTANCE = new HrGroupMetaMutationGate();

        private HrGroupMetaMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
