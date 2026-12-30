/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 22:53:33
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareCode;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareCodeQueryGqlController")
@SchemaMapping(typeName = "ShareCodeQuery")
public class ShareCodeQueryGqlController extends AbstractBaseQueryGqlController<ShareCode.DTO, String> {

    public ShareCodeQueryGqlController(
            GqlService<ShareCode.DTO, String> shareCodeGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareCodeGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareCode")
    public ShareCodeQueryGate gateQuery() {
        return ShareCodeQueryGate.INSTANCE;
    }

    public static final class ShareCodeQueryGate {

        private static final ShareCodeQueryGate INSTANCE = new ShareCodeQueryGate();

        private ShareCodeQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
