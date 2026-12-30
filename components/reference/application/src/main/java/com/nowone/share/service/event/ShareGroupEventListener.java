package com.nowone.share.service.event;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.share.cmm.dto.ShareGroup;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 그룹 등록, 수정, 삭제, 경로 변경, 사용 여부 변경 이력을 기록한다.
 * 원래 트랜잭션이 커밋된 후 별도 트랜잭션에서 비동기로 처리한다.
 */
public class ShareGroupEventListener extends AbstractEventListener<ShareGroup.Event> {

    protected final EventHistoryService eventHistoryService;

    public ShareGroupEventListener(EventHistoryService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ShareGroup.Event event) {
        if (event == null) {
            return;
        }
        switch (event.getEventType()) {
            case ShareGroup.Event.PATH_CHANGE -> onPathChanged(event);
            case ShareGroup.Event.USE_YN_CHANGE -> onUseChanged(event);
            case null, default -> super.on(event);
        }
    }

    /** 그룹 변경 이벤트를 이력 서비스에 전달한다. */
    protected void addEventHistory(ShareGroup.Event event) {
        eventHistoryService.add(event);
    }

    /** 그룹 사용 여부 변경 이력을 기록한다. */
    protected void onUseChanged(ShareGroup.Event event) {
        addEventHistory(event);
    }

    /** 그룹 경로 변경 이력을 기록한다. */
    protected void onPathChanged(ShareGroup.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onAdded(ShareGroup.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(ShareGroup.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(ShareGroup.Event event) {
        addEventHistory(event);
    }
}
