/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;

/**
 * CmsContentPubEventGqlService
 *
 */
public interface CmsContentPubEventGqlService extends GqlService<CmsContentPubEvent.DTO, String> {

    /** 회사의 현재 작업중 리비전을 고정하여 예약한다. null 시각은 즉시 발행 대기다. */
    CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime);

    /** 대기 또는 실패 이벤트를 즉시 발행한다. 부적법 전이 오류는 그대로 전달한다. */
    CmsContentPubEvent.DTO publishNow(String oid);

    /** 회사 소유의 대기 이벤트를 취소한다. */
    CmsContentPubEvent.DTO cancel(String oid);

    /** 회사 소유의 발행 이벤트 공개 상태를 해제한다. */
    CmsContentPubEvent.DTO unpublish(String oid);

    /** 회사 소유의 실패 이벤트를 수동 재큐잉한다. */
    CmsContentPubEvent.DTO requeue(String oid);

    // 소스 생성후 추가된 메소드  =========================================================

}
