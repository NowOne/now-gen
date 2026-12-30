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
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.graphql.service.ShareGroupGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareGroupMutationGqlController")
@SchemaMapping(typeName = "ShareGroupMutation")
public class ShareGroupMutationGqlController
        extends AbstractBaseMutationGqlController<ShareGroup.DTO, ShareGroup.Input, String> {

    protected final ShareGroupGqlService shareGroupGqlService;

    public ShareGroupMutationGqlController(
            ShareGroupGqlService shareGroupGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareGroupGqlService, loggedInfoInterService);
        this.shareGroupGqlService = shareGroupGqlService;
    }

    @Override
    protected ShareGroup.DTO inputToDTO(ShareGroup.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareGroup.DTO idToDTO(String oid) {
        return ShareGroup.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareGroup")
    public ShareGroupMutationGate gateMutation() {
        return ShareGroupMutationGate.INSTANCE;
    }

    public static final class ShareGroupMutationGate {

        private static final ShareGroupMutationGate INSTANCE = new ShareGroupMutationGate();

        private ShareGroupMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeParentOrder")
    public ShareGroup.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return shareGroupGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public ShareGroup.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return shareGroupGqlService.changeUseYn(oid, useYn);
    }
}
