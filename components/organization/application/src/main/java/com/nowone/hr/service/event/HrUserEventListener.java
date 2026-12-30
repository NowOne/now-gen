package com.nowone.hr.service.event;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public class HrUserEventListener extends AbstractEventListener<HrUser.Event> {

    private static final Logger log = LoggerFactory.getLogger(HrUserEventListener.class);
    private static final String RESTORE_APPLIED = "restoreApplied";

    protected final EventHistoryService eventHistoryService;

    private final EventPublisher eventPublisher;

    protected final HrUserRepository repository;

    protected final CmCache<HrUser.DTO> hrUserCache;

    protected final CmCache<String> idToOidCache;

    public HrUserEventListener(
            EventHistoryService eventHistoryService,
            EventPublisher eventPublisher,
            HrUserRepository repository,
            CmCache<HrUser.DTO> hrUserCache,
            CmCache<String> idToOidCache) {
        this.eventHistoryService = eventHistoryService;
        this.eventPublisher = eventPublisher;
        this.repository = repository;
        this.hrUserCache = hrUserCache;
        this.idToOidCache = idToOidCache;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(HrUser.Event event) {

        if (HrUser.Event.ADD.equals(event.getEventType())) {
            // 입력
            onAdded(event);
        } else if (HrUser.Event.EDIT.equals(event.getEventType())) {
            // 복원은 같은 트랜잭션에서 캐시를 무효화하고 기존 롤백 이력을 유지한다.
            if (event.getParams() == null
                    || !Boolean.TRUE.equals(event.getParams().get(RESTORE_APPLIED))) {
                onEdited(event);
            }
        } else if (HrUser.Event.REMOVE.equals(event.getEventType())) {
            // 삭제
            onRemoved(event);
        } else if (HrUser.Event.ID_RELEASED.equals(event.getEventType())) {
            // 계정 등록 트랜잭션이 별도 감사 기록을 저장한다. 이 리스너는 두 ID의 캐시를 갱신한다.
            removeCache(event.getBeforeDTO());
            removeCache(event.getDto());
        } else if (HrUser.Event.ROLLBACK.equals(event.getEventType())) {
            onRollback(event);
        }
    }

    /**
     * dto를 이용해서 cache 삭제
     * @param dto
     */
    protected void removeCache(HrUser.DTO dto) {

        if (dto == null) {
            return;
        }

        if (dto.getOid() != null) {
            hrUserCache.remove(dto.getOid());
        }

        if (dto.getUserId() != null) {
            idToOidCache.remove(toUserIdCacheKey(dto.getUserId()));
        }
    }

    protected String toUserIdCacheKey(String userId) {
        return "USER:" + userId;
    }

    /**
     * event 기록
     * @param event
     */
    protected void addEventHistory(HrUser.Event event) {
        eventHistoryService.add(event);
    }

    /**
     * 입력 후 처리
     * @param event
     */
    protected void onAdded(HrUser.Event event) {

        addEventHistory(event);
    }

    /**
     * 수정 후 처리
     * @param event
     */
    protected void onEdited(HrUser.Event event) {
        HrUser.DTO dto = event.getDto();

        removeCache(event.getBeforeDTO());
        removeCache(dto);

        addEventHistory(event);
    }

    /**
     * 삭제 후 처리
     * @param event
     */
    protected void onRemoved(HrUser.Event event) {

        HrUser.DTO dto = event.getDto();

        removeCache(dto);

        addEventHistory(event);
    }

    /** 이력은 이미 커밋됐다. 복원 트랜잭션은 기존 예외로 취소하고 원본 이력 OID로 실패를 추적한다. */
    public void onRollback(HrUser.Event event) {
        HrUser.DTO dto = event.getDto();
        String historyOid = originalHistoryOid(event);
        String stage = "USER_EDIT";
        try {
            HrUser.DTO restored = repository.edit(dto);
            stage = "CACHE_INVALIDATION";
            removeCache(dto);
            stage = "ROLLBACK_APPLIED_EVENT";
            eventPublisher.publish(new HrUser.Event(HrUser.Event.EDIT, restored, null, Map.of(RESTORE_APPLIED, true)));
        } catch (RuntimeException failure) {
            log.error(
                    "롤백 커밋 후 사용자 복원 확인 필요 historyOid={} stage={} exception={}",
                    historyOid,
                    stage,
                    failure.getClass().getName());
            throw failure;
        }

        // 본문이 끝난 뒤에만 등록해 수정·캐시 예외에 따른 롤백을 중복 기록하지 않는다.
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        log.error(
                                "롤백 커밋 후 사용자 복원 확인 필요 historyOid={} stage=TRANSACTION status={}",
                                historyOid,
                                status == STATUS_ROLLED_BACK ? "ROLLED_BACK" : "UNKNOWN");
                    }
                }
            });
        }
    }

    private static String originalHistoryOid(HrUser.Event event) {
        Object value = event.getParams() == null ? null : event.getParams().get("historyOid");
        if (value instanceof String oid
                && !oid.isBlank()
                && oid.length() <= 50
                && oid.chars().noneMatch(Character::isISOControl)) {
            return oid;
        }
        return "UNKNOWN";
    }
}
