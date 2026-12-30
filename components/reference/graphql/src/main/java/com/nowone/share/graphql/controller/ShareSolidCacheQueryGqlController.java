/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 18:34:56
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.graphql.service.ShareSolidCacheGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareSolidCacheQueryGqlController")
@SchemaMapping(typeName = "ShareSolidCacheQuery")
public class ShareSolidCacheQueryGqlController extends AbstractBaseQueryGqlController<ShareSolidCache.DTO, String> {

    public ShareSolidCacheQueryGqlController(
            ShareSolidCacheGqlService shareSolidCacheGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareSolidCacheGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareSolidCache")
    public ShareSolidCacheQueryGate gateQuery() {
        return ShareSolidCacheQueryGate.INSTANCE;
    }

    /**
     * id 이름이 oid가 아닌 경우 Overriding
     * @Override
     * @SchemaMapping(field = "get")
     * public ShareSolidCache.DTO get(@Argument(name = "stringId") String stringId, DataFetchingEnvironment env) {
     * return super.get(stringId, env);
     * }
     */
    public static final class ShareSolidCacheQueryGate {

        private static final ShareSolidCacheQueryGate INSTANCE = new ShareSolidCacheQueryGate();

        private ShareSolidCacheQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
