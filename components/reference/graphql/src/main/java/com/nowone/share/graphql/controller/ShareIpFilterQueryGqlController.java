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
import com.nowone.share.cmm.dto.ShareIpFilter;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareIpFilterQueryGqlController")
@SchemaMapping(typeName = "ShareIpFilterQuery")
public class ShareIpFilterQueryGqlController extends AbstractBaseQueryGqlController<ShareIpFilter.DTO, String> {

    public ShareIpFilterQueryGqlController(
            GqlService<ShareIpFilter.DTO, String> shareIpFilterGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareIpFilterGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "shareIpFilter")
    public ShareIpFilterQueryGate gateQuery() {
        return ShareIpFilterQueryGate.INSTANCE;
    }

    public static final class ShareIpFilterQueryGate {

        private static final ShareIpFilterQueryGate INSTANCE = new ShareIpFilterQueryGate();

        private ShareIpFilterQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
