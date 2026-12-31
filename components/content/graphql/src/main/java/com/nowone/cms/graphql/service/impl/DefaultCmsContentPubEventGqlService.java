/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.graphql.service.CmsContentPubEventGqlService;
import com.nowone.cms.service.CmsContentPubEventService;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentPubEventGqlService")
public class DefaultCmsContentPubEventGqlService extends AbstractGqlService<CmsContentPubEvent.DTO, String>
        implements CmsContentPubEventGqlService {

    private final CmsContentPubEventService cmsContentPubEventService;

    public DefaultCmsContentPubEventGqlService(CmsContentPubEventService cmsContentPubEventService) {
        super(cmsContentPubEventService);
        this.cmsContentPubEventService = cmsContentPubEventService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 예약을 업무 서비스에 위임한다. */
    @Override
    public CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime, String draftRevOid) {
        return cmsContentPubEventService.schedule(cntOid, scheduledTime, draftRevOid);
    }

    /** 즉시 발행을 위임하며 도메인 오류를 보존한다. */
    @Override
    public CmsContentPubEvent.DTO publishNow(String oid) {
        return cmsContentPubEventService.publishNow(oid);
    }

    /** 예약 취소를 업무 서비스에 위임한다. */
    @Override
    public CmsContentPubEvent.DTO cancel(String oid) {
        return cmsContentPubEventService.cancel(oid);
    }

    /** 공개 해제를 업무 서비스에 위임한다. */
    @Override
    public CmsContentPubEvent.DTO unpublish(String oid) {
        return cmsContentPubEventService.unpublish(oid);
    }

    /** 수동 재큐잉을 업무 서비스에 위임한다. */
    @Override
    public CmsContentPubEvent.DTO requeue(String oid) {
        return cmsContentPubEventService.requeue(oid);
    }
}
