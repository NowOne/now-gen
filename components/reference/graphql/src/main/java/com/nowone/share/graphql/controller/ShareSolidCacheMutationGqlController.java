/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 18:33:33
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.graphql.service.ShareSolidCacheGqlService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareSolidCacheMutationGqlController")
@SchemaMapping(typeName = "ShareSolidCacheMutation")
public class ShareSolidCacheMutationGqlController
        extends AbstractBaseMutationGqlController<ShareSolidCache.DTO, ShareSolidCache.Input, String> {

    public ShareSolidCacheMutationGqlController(
            ShareSolidCacheGqlService shareSolidCacheGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareSolidCacheGqlService, loggedInfoInterService);
    }

    @Override
    protected ShareSolidCache.DTO inputToDTO(ShareSolidCache.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareSolidCache.DTO idToDTO(String oid) {
        return ShareSolidCache.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareSolidCache")
    public ShareSolidCacheMutationGate gateMutation() {
        return ShareSolidCacheMutationGate.INSTANCE;
    }

    public static final class ShareSolidCacheMutationGate {

        private static final ShareSolidCacheMutationGate INSTANCE = new ShareSolidCacheMutationGate();

        private ShareSolidCacheMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
