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
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.graphql.service.ShareHistoryGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareHistoryMutationGqlController")
@SchemaMapping(typeName = "ShareHistoryMutation")
public class ShareHistoryMutationGqlController
        extends AbstractBaseMutationGqlController<ShareHistory.DTO, ShareHistory.Input, String> {

    protected final ShareHistoryGqlService shareHistoryGqlService;

    public ShareHistoryMutationGqlController(
            ShareHistoryGqlService shareHistoryGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareHistoryGqlService, loggedInfoInterService);
        this.shareHistoryGqlService = shareHistoryGqlService;
    }

    @Override
    protected ShareHistory.DTO inputToDTO(ShareHistory.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareHistory.DTO idToDTO(String oid) {
        return ShareHistory.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareHistory")
    public ShareHistoryMutationGate gateMutation() {
        return ShareHistoryMutationGate.INSTANCE;
    }

    public static final class ShareHistoryMutationGate {

        private static final ShareHistoryMutationGate INSTANCE = new ShareHistoryMutationGate();

        private ShareHistoryMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================
    @SchemaMapping(field = "rollback")
    public ShareHistory.DTO rollback(
            @Argument(name = "oid") String oid, @Argument(name = "reason") String reason, GraphQLContext context) {
        return shareHistoryGqlService.rollback(oid, reason);
    }
}
