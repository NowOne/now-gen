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
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareAuthCode;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareAuthCodeQueryGqlController")
@SchemaMapping(typeName = "ShareAuthCodeQuery")
public class ShareAuthCodeQueryGqlController extends AbstractBaseQueryGqlController<ShareAuthCode.DTO, String> {

    public ShareAuthCodeQueryGqlController(
            GqlService<ShareAuthCode.DTO, String> shareAuthCodeGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareAuthCodeGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareAuthCode")
    public ShareAuthCodeQueryGate gateQuery() {
        return ShareAuthCodeQueryGate.INSTANCE;
    }

    public static final class ShareAuthCodeQueryGate {

        private static final ShareAuthCodeQueryGate INSTANCE = new ShareAuthCodeQueryGate();

        private ShareAuthCodeQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
