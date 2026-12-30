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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.graphql.service.CmsContentPubEventGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentPubEventMutationGqlController")
@SchemaMapping(typeName = "CmsContentPubEventMutation")
public class CmsContentPubEventMutationGqlController
        extends AbstractBaseMutationGqlController<CmsContentPubEvent.DTO, CmsContentPubEvent.Input, String> {

    private final CmsContentPubEventGqlService cmsContentPubEventGqlService;

    public CmsContentPubEventMutationGqlController(
            CmsContentPubEventGqlService cmsContentPubEventGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentPubEventGqlService, loggedInfoService);
        this.cmsContentPubEventGqlService = cmsContentPubEventGqlService;
    }

    @Override
    protected CmsContentPubEvent.DTO inputToDTO(CmsContentPubEvent.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsContentPubEvent.DTO idToDTO(String oid) {
        return CmsContentPubEvent.DTO
                .builder()
                .oid(oid)
                .updateUser(loginUserOid())
                .build();
    }

    @MutationMapping(name = "cmsContentPubEvent")
    public CmsContentPubEventMutationGate gateMutation() {
        return CmsContentPubEventMutationGate.INSTANCE;
    }

    public static final class CmsContentPubEventMutationGate {

        private static final CmsContentPubEventMutationGate INSTANCE = new CmsContentPubEventMutationGate();

        private CmsContentPubEventMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 요청 회사의 콘텐츠를 예약한다. 예약 시각 생략은 즉시 발행 대기다. */
    @SchemaMapping(field = "schedule")
    public CmsContentPubEvent.DTO schedule(
            @Argument(name = "cntOid") String cntOid, @Argument(name = "scheduledTime") Long scheduledTime) {
        return cmsContentPubEventGqlService.schedule(cntOid, scheduledTime);
    }

    /** 요청 회사의 이벤트를 즉시 발행하며 도메인 예외를 그대로 전달한다. */
    @SchemaMapping(field = "publishNow")
    public CmsContentPubEvent.DTO publishNow(@Argument(name = "oid") String oid) {
        return cmsContentPubEventGqlService.publishNow(oid);
    }

    /** 요청 회사의 예약을 취소한다. */
    @SchemaMapping(field = "cancel")
    public CmsContentPubEvent.DTO cancel(@Argument(name = "oid") String oid) {
        return cmsContentPubEventGqlService.cancel(oid);
    }

    /** 요청 회사의 발행 이벤트를 공개 해제한다. */
    @SchemaMapping(field = "unpublish")
    public CmsContentPubEvent.DTO unpublish(@Argument(name = "oid") String oid) {
        return cmsContentPubEventGqlService.unpublish(oid);
    }

    /** 요청 회사의 실패 이벤트를 재큐잉한다. */
    @SchemaMapping(field = "requeue")
    public CmsContentPubEvent.DTO requeue(@Argument(name = "oid") String oid) {
        return cmsContentPubEventGqlService.requeue(oid);
    }
}
