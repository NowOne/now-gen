/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-25 08:43:26
 */

package com.nowone.am.service.event;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 서비스의 이벤트를 처리 한다.
 */
public class AmRoleEventListener extends AbstractEventListener<AmRole.Event> {

    protected final EventHistoryService eventHistoryService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    public AmRoleEventListener(
            EventHistoryService eventHistoryService, AmCacheInvalidationService amCacheInvalidationService) {
        this.eventHistoryService = eventHistoryService;
        this.amCacheInvalidationService = amCacheInvalidationService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmRole.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(AmRole.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 캐시 무효화
     */
    protected void invalidateCache() {
        if (amCacheInvalidationService != null) {
            amCacheInvalidationService.invalidateAllAuthorityCaches();
        }
    }

    @Override
    protected void onAdded(AmRole.Event event) {
        addEventHistory(event);
        invalidateCache();
    }

    @Override
    protected void onEdited(AmRole.Event event) {
        addEventHistory(event);
        invalidateCache();
    }

    @Override
    protected void onRemoved(AmRole.Event event) {
        addEventHistory(event);
        invalidateCache();
    }
}
