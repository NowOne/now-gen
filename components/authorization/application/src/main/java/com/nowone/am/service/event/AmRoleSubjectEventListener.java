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

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 서비스의 이벤트를 처리 한다.
 */
public class AmRoleSubjectEventListener extends AbstractEventListener<AmRoleSubject.Event> {

    protected final EventHistoryService eventHistoryService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    protected final AmRoleSubjectService amRoleSubjectService;

    public AmRoleSubjectEventListener(
            EventHistoryService eventHistoryService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmRoleSubjectService amRoleSubjectService) {
        this.eventHistoryService = eventHistoryService;
        this.amCacheInvalidationService = amCacheInvalidationService;
        this.amRoleSubjectService = amRoleSubjectService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmRoleSubject.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(AmRoleSubject.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 캐시 무효화 - 정밀 무효화 및 fallback
     */
    protected void invalidateCache(AmRoleSubject.Event event) {
        if (amCacheInvalidationService == null) {
            return;
        }

        try {
            List<String> affectedUserOids = resolveAffectedUserOids(event);
            if (affectedUserOids != null && !affectedUserOids.isEmpty()) {
                amCacheInvalidationService.invalidateAllAuthorityCachesByUserOids(affectedUserOids);
            } else {
                // 역산 결과가 없으면 전체 삭제 fallback
                amCacheInvalidationService.invalidateRoleListCache();
                amCacheInvalidationService.invalidatePermListCache();
                amCacheInvalidationService.invalidateMenuListCache();
            }
        } catch (Exception e) {
            // 역산 실패 시 전체 삭제 fallback
            amCacheInvalidationService.invalidateRoleListCache();
            amCacheInvalidationService.invalidatePermListCache();
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    /**
     * 영향 받는 사용자 OID 목록을 역산한다.
     * @param event
     * @return 사용자 OID 목록
     */
    protected List<String> resolveAffectedUserOids(AmRoleSubject.Event event) {
        AmRoleSubject.DTO dto = event.getDto();
        if (dto == null) {
            return null;
        }

        String subjectType = dto.getSubjectType();
        String subjectOid = dto.getSubjectOid();

        if (AmConst.SubjectType.USER.equals(subjectType)) {
            List<String> userOids = new ArrayList<>();
            userOids.add(subjectOid);
            return userOids;
        } else if (AmConst.SubjectType.GROUP.equals(subjectType)) {
            return amRoleSubjectService.listUserOidsByGroupOid(subjectOid);
        }

        return null;
    }

    @Override
    protected void onAdded(AmRoleSubject.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }

    @Override
    protected void onEdited(AmRoleSubject.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }

    @Override
    protected void onRemoved(AmRoleSubject.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }
}
