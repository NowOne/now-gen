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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.graphql.service.CmsWebhookGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsWebhookMutationGqlController")
@SchemaMapping(typeName = "CmsWebhookMutation")
public class CmsWebhookMutationGqlController
        extends AbstractBaseMutationGqlController<CmsWebhook.DTO, CmsWebhook.Input, String> {

    private final CmsWebhookGqlService cmsWebhookGqlService;

    public CmsWebhookMutationGqlController(
            CmsWebhookGqlService cmsWebhookGqlService, LoggedInfoService loggedInfoService) {
        super(cmsWebhookGqlService, loggedInfoService);
        this.cmsWebhookGqlService = cmsWebhookGqlService;
    }

    /** 단일 스키마에서 식별자로 웹훅을 비활성화한다. */
    @SchemaMapping(field = "disable")
    public CmsWebhook.DTO disable(@Argument(name = "oid") String oid) {
        return cmsWebhookGqlService.disable(oid);
    }

    /** 단일 스키마에서 식별자로 웹훅을 활성화한다. */
    @SchemaMapping(field = "enable")
    public CmsWebhook.DTO enable(@Argument(name = "oid") String oid) {
        return cmsWebhookGqlService.enable(oid);
    }

    @Override
    protected CmsWebhook.DTO inputToDTO(CmsWebhook.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsWebhook.DTO idToDTO(String oid) {
        return CmsWebhook.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "cmsWebhook")
    public CmsWebhookMutationGate gateMutation() {
        return CmsWebhookMutationGate.INSTANCE;
    }

    public static final class CmsWebhookMutationGate {

        private static final CmsWebhookMutationGate INSTANCE = new CmsWebhookMutationGate();

        private CmsWebhookMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
