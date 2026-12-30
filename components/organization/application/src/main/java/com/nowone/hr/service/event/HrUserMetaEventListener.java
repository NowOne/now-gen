package com.nowone.hr.service.event;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

public class HrUserMetaEventListener extends AbstractEventListener<HrUserMeta.Event> {

    private static final Logger log = LoggerFactory.getLogger(HrUserMetaEventListener.class);

    protected final ShareEventHistoryInterService eventHistoryService;

    protected final CmCache<HrUser.DTO> hrUserCache;

    public HrUserMetaEventListener(ShareEventHistoryInterService eventHistoryService, CmCache<HrUser.DTO> hrUserCache) {
        this.eventHistoryService = eventHistoryService;
        this.hrUserCache = hrUserCache;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(HrUserMeta.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void removeCache(HrUserMeta.DTO dto) {
        if (dto == null || dto.getUserOid() == null) {
            return;
        }

        hrUserCache.remove(dto.getUserOid());
    }

    protected void addEventHistory(HrUserMeta.Event event) {
        HrMetaHistory.add(eventHistoryService, event, log);
    }

    @Override
    protected void onAdded(HrUserMeta.Event event) {
        removeCache(event.getDto());
        addEventHistory(event);
    }

    @Override
    protected void onEdited(HrUserMeta.Event event) {
        removeCache(event.getBeforeDTO());
        removeCache(event.getDto());
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(HrUserMeta.Event event) {
        removeCache(event.getDto());
        addEventHistory(event);
    }
}
