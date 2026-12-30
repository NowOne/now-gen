/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.graphql.service.CmsContentPubEventGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentPubEventQueryGqlController")
@SchemaMapping(typeName = "CmsContentPubEventQuery")
public class CmsContentPubEventQueryGqlController
        extends AbstractBaseQueryGqlController<CmsContentPubEvent.DTO, String> {

    public CmsContentPubEventQueryGqlController(
            CmsContentPubEventGqlService cmsContentPubEventGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentPubEventGqlService, loggedInfoService);
    }

    @QueryMapping(name = "cmsContentPubEvent")
    public CmsContentPubEventQueryGate gateQuery() {
        return CmsContentPubEventQueryGate.INSTANCE;
    }

    public static final class CmsContentPubEventQueryGate {

        private static final CmsContentPubEventQueryGate INSTANCE = new CmsContentPubEventQueryGate();

        private CmsContentPubEventQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
