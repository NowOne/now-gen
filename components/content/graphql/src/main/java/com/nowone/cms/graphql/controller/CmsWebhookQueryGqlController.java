/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.graphql.service.CmsWebhookGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsWebhookQueryGqlController")
@SchemaMapping(typeName = "CmsWebhookQuery")
public class CmsWebhookQueryGqlController extends AbstractBaseQueryGqlController<CmsWebhook.DTO, String> {

    public CmsWebhookQueryGqlController(
            CmsWebhookGqlService cmsWebhookGqlService, LoggedInfoService loggedInfoService) {
        super(cmsWebhookGqlService, loggedInfoService);
    }

    @QueryMapping(name = "cmsWebhook")
    public CmsWebhookQueryGate gateQuery() {
        return CmsWebhookQueryGate.INSTANCE;
    }

    public static final class CmsWebhookQueryGate {

        private static final CmsWebhookQueryGate INSTANCE = new CmsWebhookQueryGate();

        private CmsWebhookQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
