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
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.graphql.service.ShareGroupGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareGroupQueryGqlController")
@SchemaMapping(typeName = "ShareGroupQuery")
public class ShareGroupQueryGqlController extends AbstractBaseQueryGqlController<ShareGroup.DTO, String> {

    public ShareGroupQueryGqlController(
            ShareGroupGqlService shareGroupGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareGroupGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareGroup")
    public ShareGroupQueryGate gateQuery() {
        return ShareGroupQueryGate.INSTANCE;
    }

    public static final class ShareGroupQueryGate {

        private static final ShareGroupQueryGate INSTANCE = new ShareGroupQueryGate();

        private ShareGroupQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
