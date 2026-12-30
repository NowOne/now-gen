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
import com.nowone.share.cmm.dto.ShareAuthCode;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareAuthCodeMutationGqlController")
@SchemaMapping(typeName = "ShareAuthCodeMutation")
public class ShareAuthCodeMutationGqlController
        extends AbstractBaseMutationGqlController<ShareAuthCode.DTO, ShareAuthCode.Input, String> {

    public ShareAuthCodeMutationGqlController(
            GqlService<ShareAuthCode.DTO, String> shareAuthCodeGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareAuthCodeGqlService, loggedInfoInterService);
    }

    @Override
    protected ShareAuthCode.DTO inputToDTO(ShareAuthCode.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareAuthCode.DTO idToDTO(String oid) {
        return ShareAuthCode.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareAuthCode")
    public ShareAuthCodeMutationGate gateMutation() {
        return ShareAuthCodeMutationGate.INSTANCE;
    }

    public static final class ShareAuthCodeMutationGate {

        private static final ShareAuthCodeMutationGate INSTANCE = new ShareAuthCodeMutationGate();

        private ShareAuthCodeMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
