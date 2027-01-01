package com.nowone.cms.service.impl;

import com.nowone.cm.service.JobRun;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.service.CmsWebhookDeliverer;
import com.nowone.cms.service.CmsWebhookEventService;

/** 웹훅 처리기가 공개 계약에 노출하지 않는 복구 전용 트랜잭션. */
interface CmsWebhookDelivery extends CmsWebhookEventService {
    /** 같은 선점의 응답만 반영하고 실패 기록과 다음 예약을 함께 커밋한다. */
    JobRun.Item finish(CmsWebhookEvent.DTO claim, CmsWebhookDeliverer.Result result, boolean retryable);
    /** 오래된 전달 상태를 잠금 후 다시 검사한다. 상태가 바뀌었으면 null을 반환한다. */
    CmsWebhookEvent.DTO recoverStale(String oid, long now);
}
