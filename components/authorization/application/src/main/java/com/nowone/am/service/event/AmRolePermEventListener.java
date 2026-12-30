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

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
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
public class AmRolePermEventListener extends AbstractEventListener<AmRolePerm.Event> {

    protected final EventHistoryService eventHistoryService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    protected final AmRoleSubjectService amRoleSubjectService;

    public AmRolePermEventListener(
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
    public void on(AmRolePerm.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(AmRolePerm.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 캐시 무효화 - 정밀 무효화 및 fallback
     */
    protected void invalidateCache(AmRolePerm.Event event) {
        if (amCacheInvalidationService == null) {
            return;
        }

        try {
            List<String> affectedUserOids = resolveAffectedUserOids(event);
            if (affectedUserOids != null && !affectedUserOids.isEmpty()) {
                amCacheInvalidationService.invalidatePermListCacheByUserOids(affectedUserOids);
                amCacheInvalidationService.invalidateMenuListCacheByUserOids(affectedUserOids);
            } else {
                // 역산 결과가 없으면 전체 삭제 fallback
                amCacheInvalidationService.invalidatePermListCache();
                amCacheInvalidationService.invalidateMenuListCache();
            }
        } catch (Exception e) {
            // 역산 실패 시 전체 삭제 fallback
            amCacheInvalidationService.invalidatePermListCache();
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    /**
     * 영향 받는 사용자 OID 목록을 역산한다.
     * @param event
     * @return 사용자 OID 목록
     */
    protected List<String> resolveAffectedUserOids(AmRolePerm.Event event) {
        AmRolePerm.DTO dto = event.getDto();
        if (dto == null) {
            return null;
        }

        String roleOid = dto.getRoleOid();
        if (roleOid == null) {
            return null;
        }

        return amRoleSubjectService.listUserOidsByRoleOid(roleOid);
    }

    @Override
    protected void onAdded(AmRolePerm.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }

    @Override
    protected void onEdited(AmRolePerm.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }

    @Override
    protected void onRemoved(AmRolePerm.Event event) {
        addEventHistory(event);
        invalidateCache(event);
    }
}
