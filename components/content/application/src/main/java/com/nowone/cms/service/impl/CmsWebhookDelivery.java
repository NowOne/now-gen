package com.nowone.cms.service.impl;

import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.service.CmsWebhookEventService;

/** 웹훅 처리기가 공개 계약에 노출하지 않는 복구 전용 트랜잭션. */
interface CmsWebhookDelivery extends CmsWebhookEventService {
    /** 실패 기록 후 재시도 한도 안에서만 다음 전달을 예약한다. */
    CmsWebhookEvent.DTO reschedule(String oid, int maximumRetries);
    /** 오래된 전달 상태를 잠금 후 다시 검사한다. 상태가 바뀌었으면 null을 반환한다. */
    CmsWebhookEvent.DTO recoverStale(String oid, long now);
}
