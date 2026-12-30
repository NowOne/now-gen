/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.service.event;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.cms.cmm.dto.CmsWebhook;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * CmsWebhook 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다.
 */
public class CmsWebhookEventListener extends AbstractEventListener<CmsWebhook.Event> {

    protected final EventHistoryService eventHistoryService;

    public CmsWebhookEventListener(EventHistoryService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CmsWebhook.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(CmsWebhook.Event event) {
        eventHistoryService.add(event);
    }

    @Override
    protected void onAdded(CmsWebhook.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(CmsWebhook.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(CmsWebhook.Event event) {
        addEventHistory(event);
    }
}
