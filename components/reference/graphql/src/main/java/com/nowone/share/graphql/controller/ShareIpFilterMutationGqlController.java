/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-19 00:00:00
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareIpFilter;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareIpFilterMutationGqlController")
@SchemaMapping(typeName = "ShareIpFilterMutation")
public class ShareIpFilterMutationGqlController
        extends AbstractBaseMutationGqlController<ShareIpFilter.DTO, ShareIpFilter.Input, String> {

    public ShareIpFilterMutationGqlController(
            GqlService<ShareIpFilter.DTO, String> shareIpFilterGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareIpFilterGqlService, loggedInfoInterService);
    }

    @Override
    protected ShareIpFilter.DTO inputToDTO(ShareIpFilter.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareIpFilter.DTO idToDTO(String oid) {
        return ShareIpFilter.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareIpFilter")
    public ShareIpFilterMutationGate gateMutation() {
        return ShareIpFilterMutationGate.INSTANCE;
    }

    public static final class ShareIpFilterMutationGate {

        private static final ShareIpFilterMutationGate INSTANCE = new ShareIpFilterMutationGate();

        private ShareIpFilterMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
