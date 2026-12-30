/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-21 10:08:18
 */

package com.nowone.share.service.event;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.share.cmm.dto.ShareConfig;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * ShareConfig 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다.
 */
public class ShareConfigEventListener extends AbstractEventListener<ShareConfig.Event> {

    protected final EventHistoryService eventHistoryService;

    public ShareConfigEventListener(EventHistoryService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ShareConfig.Event event) {
        // 캐시 무효화 통지는 별도 감사 이력을 만들지 않는다(SRS NFR-109).
        if (ShareModelEvents.isCacheOnly(event)) {
            return;
        }

        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(ShareConfig.Event event) {
        eventHistoryService.add(event);
    }

    @Override
    protected void onAdded(ShareConfig.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(ShareConfig.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(ShareConfig.Event event) {
        addEventHistory(event);
    }
}
