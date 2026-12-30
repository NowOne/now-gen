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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.graphql.service.CmsWebhookEventGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsWebhookEventMutationGqlController")
@SchemaMapping(typeName = "CmsWebhookEventMutation")
public class CmsWebhookEventMutationGqlController
        extends AbstractBaseMutationGqlController<CmsWebhookEvent.DTO, CmsWebhookEvent.Input, String> {

    private final CmsWebhookEventGqlService cmsWebhookEventGqlService;

    public CmsWebhookEventMutationGqlController(
            CmsWebhookEventGqlService cmsWebhookEventGqlService, LoggedInfoService loggedInfoService) {
        super(cmsWebhookEventGqlService, loggedInfoService);
        this.cmsWebhookEventGqlService = cmsWebhookEventGqlService;
    }

    /** 실패 이벤트의 수동 재시도를 위임하고 도메인 예외를 보존한다. */
    @SchemaMapping(field = "retry")
    public CmsWebhookEvent.DTO retry(@Argument(name = "oid") String oid) {
        return cmsWebhookEventGqlService.retry(oid);
    }

    @Override
    protected CmsWebhookEvent.DTO inputToDTO(CmsWebhookEvent.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsWebhookEvent.DTO idToDTO(String oid) {
        return CmsWebhookEvent.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "cmsWebhookEvent")
    public CmsWebhookEventMutationGate gateMutation() {
        return CmsWebhookEventMutationGate.INSTANCE;
    }

    public static final class CmsWebhookEventMutationGate {

        private static final CmsWebhookEventMutationGate INSTANCE = new CmsWebhookEventMutationGate();

        private CmsWebhookEventMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
