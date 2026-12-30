package com.nowone.cms.service.worker;

import com.nowone.cms.service.CmsWebhookEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 단일 스키마의 웹훅 전달 업무만 호출하는 기본 비활성 트리거. */
@Component
public class CmsWebhookWorker {
    private static final Logger log = LoggerFactory.getLogger(CmsWebhookWorker.class);

    private final CmsWebhookEventService cmsWebhookEventService;
    private final int limit;

    @Value("${now.cms.webhook.worker.enabled:false}")
    private boolean enabled;

    /** 전달 서비스와 회차별 처리 상한을 구성한다. 회사 속성으로 스키마를 순회하지 않는다. */
    public CmsWebhookWorker(
            CmsWebhookEventService cmsWebhookEventService, @Value("${now.cms.webhook.worker.limit:100}") int limit) {
        this.cmsWebhookEventService = cmsWebhookEventService;
        this.limit = limit;
    }

    /** 런타임 게이트를 통과한 회차만 위임하고 예외 원문 없이 트리거 식별자만 기록한다. */
    @Scheduled(fixedDelayString = "${now.cms.webhook.worker.fixed-delay:60000}")
    public void run() {
        if (!enabled) {
            return;
        }
        try {
            cmsWebhookEventService.processDue(limit);
        } catch (RuntimeException exception) {
            log.warn("웹훅 워커 회차 실패: worker=CmsWebhookWorker");
        }
    }
}
