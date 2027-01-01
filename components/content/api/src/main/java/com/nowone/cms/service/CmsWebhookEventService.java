/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cm.service.JobRun;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import java.util.List;

/**
 * CmsWebhookEventService
 *
 */
public interface CmsWebhookEventService extends CmService<CmsWebhookEvent.DTO, String> {

    /** 구독별 이벤트를 명시적으로 생성한다. 첫 생성 결과 또는 null을 반환한다. */
    CmsWebhookEvent.DTO enqueue(String eventType, String payload);

    /** due 후보를 건별로 선점·전달하며 성공 여부와 무관한 처리 건수를 반환한다. */
    int processDue(int limit);

    /** 이번 회차의 성공·지연 재시도·실패·선점 제외 건수를 반환한다. 후보 조회 실패는 예외로 전파한다. */
    JobRun processBatch(int limit);

    /** PENDING 행을 잠금으로 DELIVERING 선점한다. 이미 선점되었으면 null을 반환한다. */
    CmsWebhookEvent.DTO claim(String oid);

    /** DELIVERING을 SUCCESS로 전환하고 최종 성공 시각과 최신 응답을 기록한다. */
    CmsWebhookEvent.DTO completeSuccess(String oid, int statusCode, String responseBody);

    /** DELIVERING을 FAILED로 전환하고 최신 응답과 오류 사유를 기록한다. */
    CmsWebhookEvent.DTO completeFailure(String oid, int statusCode, String responseBody, String errorMessage);

    /** FAILED 이벤트를 즉시 PENDING으로 예약하고 재시도 횟수를 증가시킨다. */
    CmsWebhookEvent.DTO retry(String oid);

    /** 회사 격리 조건 없이 해당 webhook의 이벤트 목록을 조회한다. */
    List<CmsWebhookEvent.DTO> listByWebhook(String webhookOid);
}
