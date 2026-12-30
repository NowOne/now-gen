/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.service.event;

import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 서비스의 이벤트를 처리 한다.
 */
public class FlmFileItemEventListener extends AbstractEventListener<FlmFileItem.Event> {

    protected final ShareEventHistoryInterService eventHistoryService;

    public FlmFileItemEventListener(ShareEventHistoryInterService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(FlmFileItem.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(FlmFileItem.Event event) {
        FlmEventHistory.add(eventHistoryService, event, event.getDto().getCompOid());
    }

    @Override
    protected void onAdded(FlmFileItem.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(FlmFileItem.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(FlmFileItem.Event event) {
        addEventHistory(event);
    }
}
