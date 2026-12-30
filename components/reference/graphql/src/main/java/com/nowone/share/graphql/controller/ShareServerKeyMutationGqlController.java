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
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.graphql.service.ShareServerKeyGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareServerKeyMutationGqlController")
@SchemaMapping(typeName = "ShareServerKeyMutation")
public class ShareServerKeyMutationGqlController
        extends AbstractBaseMutationGqlController<ShareServerKey.DTO, ShareServerKey.Input, String> {

    protected final ShareServerKeyGqlService shareServerKeyGqlService;

    public ShareServerKeyMutationGqlController(
            ShareServerKeyGqlService shareServerKeyGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareServerKeyGqlService, loggedInfoInterService);
        this.shareServerKeyGqlService = shareServerKeyGqlService;
    }

    @Override
    protected ShareServerKey.DTO inputToDTO(ShareServerKey.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareServerKey.DTO idToDTO(String oid) {
        return ShareServerKey.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareServerKey")
    public ShareServerKeyMutationGate gateMutation() {
        return ShareServerKeyMutationGate.INSTANCE;
    }

    public static final class ShareServerKeyMutationGate {

        private static final ShareServerKeyMutationGate INSTANCE = new ShareServerKeyMutationGate();

        private ShareServerKeyMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "enable")
    public ShareServerKey.DTO enable(@Argument(name = "oid") String oid, GraphQLContext context) {
        return shareServerKeyGqlService.enable(oid);
    }

    @SchemaMapping(field = "expire")
    public ShareServerKey.DTO expire(@Argument(name = "oid") String oid, GraphQLContext context) {
        return shareServerKeyGqlService.expire(oid);
    }
}
