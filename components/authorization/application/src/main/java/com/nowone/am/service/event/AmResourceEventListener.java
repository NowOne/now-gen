package com.nowone.am.service.event;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 리소스 변경 후 이력과 메뉴 캐시를 갱신한다.
 */
public class AmResourceEventListener extends AbstractEventListener<AmResource.Event> {

    protected final EventHistoryService eventHistoryService;

    protected final AmResourceService amResourceService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    protected final AmPermHashService amPermHashService;

    public AmResourceEventListener(
            EventHistoryService eventHistoryService,
            AmResourceService amResourceService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmPermHashService amPermHashService) {
        this.eventHistoryService = eventHistoryService;
        this.amResourceService = amResourceService;
        this.amCacheInvalidationService = amCacheInvalidationService;
        this.amPermHashService = amPermHashService;
    }

    /** 다음 요청에서 변경 전 메뉴를 재사용하지 않도록 커밋 직후 무효화를 마친다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmResource.Event event) {
        if (AmResource.Event.PATH_CHANGE.equals(event.getEventType())) {
            onPathChanged(event);
        } else if (AmResource.Event.USE_YN_CHANGE.equals(event.getEventType())) {
            onUseChanged(event);
        } else {
            super.on(event);
        }
    }

    protected void addEventHistory(AmResource.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 메뉴 목록 캐시 무효화
     */
    protected void invalidateCache() {
        if (amCacheInvalidationService != null) {
            amCacheInvalidationService.invalidateRoleListCache();
            amCacheInvalidationService.invalidatePermListCache();
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    /** 공개 여부와 관계없이 메뉴 목록 캐시를 한 번 무효화한다. */
    protected void invalidateMenuCacheByResource(AmResource.DTO dto) {
        if (amCacheInvalidationService != null && dto != null) {
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    protected void onUseChanged(AmResource.Event event) {
        invalidateMenuCacheByResource(event.getDto());
    }

    protected void onPathChanged(AmResource.Event event) {
        invalidateMenuCacheByResource(event.getDto());
    }

    @Override
    protected void onAdded(AmResource.Event event) {
        recordChange(event);
    }

    @Override
    protected void onEdited(AmResource.Event event) {
        recordChange(event);
    }

    @Override
    protected void onRemoved(AmResource.Event event) {
        recordChange(event);
    }

    private void recordChange(AmResource.Event event) {
        AmResource.DTO dto = event.getDto();
        addEventHistory(event);
        invalidateMenuCacheByResource(dto);
    }
}
