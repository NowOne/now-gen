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

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.graphql.service.ShareDbCacheGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareDbCacheQueryGqlController")
@SchemaMapping(typeName = "ShareDbCacheQuery")
public class ShareDbCacheQueryGqlController extends AbstractBaseQueryGqlController<ShareDbCache.DTO, String> {

    protected final ShareDbCacheGqlService shareDbCacheGqlService;

    public ShareDbCacheQueryGqlController(
            ShareDbCacheGqlService shareDbCacheGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareDbCacheGqlService, loggedInfoInterService);
        this.shareDbCacheGqlService = shareDbCacheGqlService;
    }

    /**
     * Query namespace gate
     */
    @QueryMapping(name = "shareDbCache")
    public ShareDbCacheQueryGate gateQuery() {
        return ShareDbCacheQueryGate.INSTANCE;
    }

    /**
     * id 이름이 oid가 아닌 경우 Overriding
     * @Override
     * @SchemaMapping(field = "get")
     * public ShareDbCache.DTO get(@Argument(name = "stringId") String stringId, DataFetchingEnvironment env) {
     * return super.get(stringId, env);
     * }
     */
    /**
     * Query namespace gate class
     */
    public static final class ShareDbCacheQueryGate {

        private static final ShareDbCacheQueryGate INSTANCE = new ShareDbCacheQueryGate();

        private ShareDbCacheQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
