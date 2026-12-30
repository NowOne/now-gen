/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.graphql.service.CmsWebhookEventGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsWebhookEventQueryGqlController")
@SchemaMapping(typeName = "CmsWebhookEventQuery")
public class CmsWebhookEventQueryGqlController extends AbstractBaseQueryGqlController<CmsWebhookEvent.DTO, String> {

    private final CmsWebhookEventGqlService cmsWebhookEventGqlService;

    public CmsWebhookEventQueryGqlController(
            CmsWebhookEventGqlService cmsWebhookEventGqlService, LoggedInfoService loggedInfoService) {
        super(cmsWebhookEventGqlService, loggedInfoService);
        this.cmsWebhookEventGqlService = cmsWebhookEventGqlService;
    }

    /** 단일 스키마에서 웹훅별 전달 이력을 조회한다. */
    @SchemaMapping(field = "listByWebhook")
    public List<CmsWebhookEvent.DTO> listByWebhook(@Argument(name = "webhookOid") String webhookOid) {
        return cmsWebhookEventGqlService.listByWebhook(webhookOid);
    }

    @QueryMapping(name = "cmsWebhookEvent")
    public CmsWebhookEventQueryGate gateQuery() {
        return CmsWebhookEventQueryGate.INSTANCE;
    }

    public static final class CmsWebhookEventQueryGate {

        private static final CmsWebhookEventQueryGate INSTANCE = new CmsWebhookEventQueryGate();

        private CmsWebhookEventQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
