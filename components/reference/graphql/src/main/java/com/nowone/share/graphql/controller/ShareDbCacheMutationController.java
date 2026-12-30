/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.graphql.service.ShareDbCacheGqlService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareDbCacheMutationGqlController")
@SchemaMapping(typeName = "ShareDbCacheMutation")
public class ShareDbCacheMutationController
        extends AbstractBaseMutationGqlController<ShareDbCache.DTO, ShareDbCache.Input, String> {

    protected static final ShareDbCache.DTO GATE_DTO = new ShareDbCache.DTO();

    protected final ShareDbCacheGqlService shareDbCacheGqlService;

    public ShareDbCacheMutationController(
            ShareDbCacheGqlService shareDbCacheGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareDbCacheGqlService, loggedInfoInterService);
        this.shareDbCacheGqlService = shareDbCacheGqlService;
    }

    @MutationMapping(name = "shareDbCache")
    public ShareDbCacheMutationGate gateMutation() {
        return ShareDbCacheMutationGate.INSTANCE;
    }

    @Override
    protected ShareDbCache.DTO inputToDTO(ShareDbCache.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareDbCache.DTO idToDTO(String oid) {
        return ShareDbCache.DTO.builder().oid(oid).build();
    }

    public static final class ShareDbCacheMutationGate {

        private static final ShareDbCacheMutationGate INSTANCE = new ShareDbCacheMutationGate();

        private ShareDbCacheMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
