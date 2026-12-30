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

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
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
public class AmPermHashEventListener extends AbstractEventListener<AmPermHash.Event> {

    protected final EventHistoryService eventHistoryService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    protected final AmPermHashService amPermHashService;

    public AmPermHashEventListener(
            EventHistoryService eventHistoryService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmPermHashService amPermHashService) {
        this.eventHistoryService = eventHistoryService;
        this.amCacheInvalidationService = amCacheInvalidationService;
        this.amPermHashService = amPermHashService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmPermHash.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(AmPermHash.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 캐시 무효화
     */
    protected void invalidateCache() {
        if (amCacheInvalidationService != null) {
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    /** 해시 OID 유무와 관계없이 대상이 있으면 메뉴 목록을 한 번 지운다. */
    protected void invalidateCacheByPermHash(AmPermHash.DTO dto) {
        if (amCacheInvalidationService != null && dto != null) {
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    @Override
    protected void onAdded(AmPermHash.Event event) {
        addEventHistory(event);
        // 퍼미션 해시 추가는 기존 리소스와 미연결 상태이므로 영향 사용자 없음
    }

    @Override
    protected void onEdited(AmPermHash.Event event) {
        addEventHistory(event);
        invalidateCacheByPermHash(event.getDto());
    }

    @Override
    protected void onRemoved(AmPermHash.Event event) {
        addEventHistory(event);
        invalidateCacheByPermHash(event.getDto());
    }
}
