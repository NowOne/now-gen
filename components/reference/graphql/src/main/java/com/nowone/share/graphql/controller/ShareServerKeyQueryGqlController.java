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

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.graphql.service.ShareServerKeyGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareServerKeyQueryGqlController")
@SchemaMapping(typeName = "ShareServerKeyQuery")
public class ShareServerKeyQueryGqlController extends AbstractBaseQueryGqlController<ShareServerKey.DTO, String> {

    public ShareServerKeyQueryGqlController(
            ShareServerKeyGqlService shareServerKeyGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareServerKeyGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareServerKey")
    public ShareServerKeyQueryGate gateQuery() {
        return ShareServerKeyQueryGate.INSTANCE;
    }

    public static final class ShareServerKeyQueryGate {

        private static final ShareServerKeyQueryGate INSTANCE = new ShareServerKeyQueryGate();

        private ShareServerKeyQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
