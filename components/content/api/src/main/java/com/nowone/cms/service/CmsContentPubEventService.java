/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;

/**
 * CmsContentPubEventService
 *
 */
public interface CmsContentPubEventService extends CmService<CmsContentPubEvent.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /** 현재 회사가 발행 워커 처리 대상인지 확인한다. */
    boolean schedulingEnabled();

    /** 대기·실행·재시도 중인 예약을 찾는다. 없으면 null이다. */
    CmsContentPubEvent.DTO activeSchedule(String cntOid);

    /** 사용자가 확인한 버전이 그대로일 때만 미래 시각으로 예약한다. */
    CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime, String expectedRevOid);

    /** 확인한 공개본만 중단한다. 즉시 게시한 글도 같은 정책을 적용한다. */
    CmsContent.DTO stopPublication(String cntOid, String expectedLiveRevOid);

    /** 처리 기한이 지난 선점 건을 잠금 후 다시 확인해 수동 재시도 대상으로 바꾼다. */
    void recoverClaim(String oid);

    /** 트랜잭션 없이 due 후보를 조회하고 선점·발행·실패 기록을 각각 독립 실행한다. */
    void processDue(int limit);

    /** 대기 행을 잠가 실행 상태로 전환한다. 변경 없이 건너뛴 경우 false를 반환한다. */
    boolean claimDue(String oid);

    /** 선점한 이벤트와 콘텐츠의 live 전환을 하나의 트랜잭션으로 발행한다. */
    CmsContentPubEvent.DTO publishClaimed(String oid);

    /** 실행 이벤트의 실패를 독립 기록한다. 수동 재큐잉 횟수는 변경하지 않는다. */
    CmsContentPubEvent.DTO failDue(String oid, String errorCode, String errorMessage);

    /** 현재 작업중 리비전을 고정하여 예약한다. null 시각은 즉시 발행 대기다. */
    CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime);

    /** 대기 또는 실패 이벤트를 같은 트랜잭션에서 즉시 발행한다. */
    CmsContentPubEvent.DTO publishNow(String oid);

    /** 대기 이벤트를 취소한다. 실행 중인 이벤트는 취소할 수 없다. */
    CmsContentPubEvent.DTO cancel(String oid);

    /** 해당 이벤트가 현재 공개한 버전만 중단한다. 이력은 보존한다. */
    CmsContentPubEvent.DTO unpublish(String oid);

    /** 실패 이벤트의 실패 정보를 지우고 수동 재큐잉 횟수를 증가시킨다. */
    CmsContentPubEvent.DTO requeue(String oid);
}
