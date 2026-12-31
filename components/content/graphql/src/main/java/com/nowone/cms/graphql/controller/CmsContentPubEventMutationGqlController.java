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

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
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
        // 공통 add/edit 경로에서 승인 상태나 예약 대상을 임의로 지정할 수 없다.
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    protected CmsContentPubEvent.DTO idToDTO(String oid) {
        // 기존 스키마의 remove 호출로 발행 이력을 지우지 못하도록 한다.
        throw new CmException(CmErrorCode.ACCESS_DENIED);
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

    /** 운영자가 확인한 작업본의 예약을 요청한다. */
    @SchemaMapping(field = "schedule")
    public CmsContentPubEvent.DTO schedule(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "scheduledTime") Long scheduledTime,
            @Argument(name = "draftRevOid") String draftRevOid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        if (scheduledTime == null || draftRevOid == null || draftRevOid.isBlank()) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        return cmsContentPubEventGqlService.schedule(cntOid, scheduledTime, draftRevOid);
    }

    /** 요청 회사의 이벤트를 즉시 발행하며 도메인 예외를 그대로 전달한다. */
    @SchemaMapping(field = "publishNow")
    public CmsContentPubEvent.DTO publishNow(@Argument(name = "oid") String oid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentPubEventGqlService.publishNow(oid);
    }

    /** 요청 회사의 예약을 취소한다. */
    @SchemaMapping(field = "cancel")
    public CmsContentPubEvent.DTO cancel(@Argument(name = "oid") String oid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentPubEventGqlService.cancel(oid);
    }

    /** 요청 회사의 발행 이벤트를 공개 해제한다. */
    @SchemaMapping(field = "unpublish")
    public CmsContentPubEvent.DTO unpublish(@Argument(name = "oid") String oid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentPubEventGqlService.unpublish(oid);
    }

    /** 요청 회사의 실패 이벤트를 재큐잉한다. */
    @SchemaMapping(field = "requeue")
    public CmsContentPubEvent.DTO requeue(@Argument(name = "oid") String oid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentPubEventGqlService.requeue(oid);
    }
}
