package com.nowone.am.service.event;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermSubjectService;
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
public class AmPermSubjectEventListener extends AbstractEventListener<AmPermSubject.Event> {

    protected final AmPermSubjectService amPermSubjectService;

    protected final AmCacheInvalidationService amCacheInvalidationService;

    public AmPermSubjectEventListener(
            AmPermSubjectService amPermSubjectService, AmCacheInvalidationService amCacheInvalidationService) {
        this.amPermSubjectService = amPermSubjectService;
        this.amCacheInvalidationService = amCacheInvalidationService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmPermSubject.Event event) {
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
    protected void onAdded(AmPermSubject.Event event) {
        invalidateCache();
    }

    @Override
    protected void onEdited(AmPermSubject.Event event) {
        invalidateCache();
    }

    @Override
    protected void onRemoved(AmPermSubject.Event event) {
        invalidateCache();
    }
}
