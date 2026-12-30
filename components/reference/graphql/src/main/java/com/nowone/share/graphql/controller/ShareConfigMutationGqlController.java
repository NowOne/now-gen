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
import com.nowone.share.cmm.dto.ShareConfig;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareConfigMutationGqlController")
@SchemaMapping(typeName = "ShareConfigMutation")
public class ShareConfigMutationGqlController
        extends AbstractBaseMutationGqlController<ShareConfig.DTO, ShareConfig.Input, String> {

    public ShareConfigMutationGqlController(
            GqlService<ShareConfig.DTO, String> shareConfigGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareConfigGqlService, loggedInfoInterService);
    }

    @Override
    protected ShareConfig.DTO inputToDTO(ShareConfig.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareConfig.DTO idToDTO(String oid) {
        return ShareConfig.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareConfig")
    public ShareConfigMutationGate gateMutation() {
        return ShareConfigMutationGate.INSTANCE;
    }

    public static final class ShareConfigMutationGate {

        private static final ShareConfigMutationGate INSTANCE = new ShareConfigMutationGate();

        private ShareConfigMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
