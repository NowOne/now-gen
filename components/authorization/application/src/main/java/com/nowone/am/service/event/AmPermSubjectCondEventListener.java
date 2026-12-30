package com.nowone.am.service.event;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.service.AmCacheInvalidationService;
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
public class AmPermSubjectCondEventListener extends AbstractEventListener<AmPermSubjectCond.Event> {

    protected final AmCacheInvalidationService amCacheInvalidationService;

    public AmPermSubjectCondEventListener(AmCacheInvalidationService amCacheInvalidationService) {
        this.amCacheInvalidationService = amCacheInvalidationService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmPermSubjectCond.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    /**
     * 퍼미션/메뉴 목록 캐시 무효화
     */
    protected void invalidateCache() {
        if (amCacheInvalidationService != null) {
            amCacheInvalidationService.invalidatePermListCache();
            amCacheInvalidationService.invalidateMenuListCache();
        }
    }

    @Override
    protected void onAdded(AmPermSubjectCond.Event event) {
        invalidateCache();
    }

    @Override
    protected void onEdited(AmPermSubjectCond.Event event) {
        invalidateCache();
    }

    @Override
    protected void onRemoved(AmPermSubjectCond.Event event) {
        invalidateCache();
    }
}
