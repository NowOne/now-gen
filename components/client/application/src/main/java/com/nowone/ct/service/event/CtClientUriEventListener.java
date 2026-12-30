/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.service.event;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.ct.cmm.dto.CtClientUri;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * CtClientUri 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다.
 */
public class CtClientUriEventListener extends AbstractEventListener<CtClientUri.Event> {

    protected final EventHistoryService eventHistoryService;

    public CtClientUriEventListener(EventHistoryService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CtClientUri.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(CtClientUri.Event event) {
        eventHistoryService.add(event);
    }

    @Override
    protected void onAdded(CtClientUri.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(CtClientUri.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(CtClientUri.Event event) {
        addEventHistory(event);
    }
}
