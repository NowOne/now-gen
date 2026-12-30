package com.nowone.hr.service.event;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.share.cmm.dto.ShareHistory;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 소속을 변경한 시점의 값만 복사한다. 이후 변경될 수 있는 원본 DTO는 보관하지 않는다. */
public class HrGroupUserEventListener extends AbstractEventListener<HrGroupUser.Event> {

    private static final Logger log = LoggerFactory.getLogger(HrGroupUserEventListener.class);
    private static final int MAX_ATTEMPTS = 3;

    private final HrGroupUserHistoryStore hrGroupUserHistoryStore;

    public HrGroupUserEventListener(HrGroupUserHistoryStore hrGroupUserHistoryStore) {
        this.hrGroupUserHistoryStore = hrGroupUserHistoryStore;
    }

    /** 업무 커밋이 확정된 경우에만 이력을 저장한다. 롤백한 변경은 관찰자에게 노출하지 않는다. */
    @Override
    @EventListener
    public void on(HrGroupUser.Event event) {
        if (event == null
                || !TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        // 요청 순번과 처리자는 발행 스레드에서 확보하고, 저장만 커밋 뒤로 미룬다.
        ShareHistory.DTO history = capture(event);
        if (history == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                saveWithRetry(history);
            }
        });
    }

    // 커밋 후 실패를 호출자에게 전파하면 이미 반영된 업무가 실패로 보이고 다음 예약 처리도 중단된다.
    private void saveWithRetry(ShareHistory.DTO history) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                hrGroupUserHistoryStore.save(history);
                return;
            } catch (RuntimeException failure) {
                String confirmation = "미발견";
                try {
                    // 실제 커밋 후 응답만 끊어진 경우 마지막 시도에서도 성공 여부를 확인한다.
                    if (hrGroupUserHistoryStore.isRecorded(history)) {
                        return;
                    }
                } catch (RuntimeException unavailable) {
                    confirmation = unavailable.getClass().getSimpleName();
                }
                if (attempt == MAX_ATTEMPTS) {
                    // 예외 메시지에 포함될 수 있는 데이터와 세션 정보는 기록하지 않는다.
                    log.error(
                            "소속 이력 저장 확인 실패 historyOid={} action={} attempts={} saveError={} confirmation={}",
                            history.getOid(),
                            history.getActionType(),
                            attempt,
                            failure.getClass().getSimpleName(),
                            confirmation);
                }
            }
        }
    }

    static ShareHistory.DTO capture(HrGroupUser.Event event) {
        HrGroupUser.DTO before = event.getBeforeDTO();
        HrGroupUser.DTO saved = event.getDto();
        String action = event.getEventType();
        boolean department = HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE.equals(action);
        if (saved == null || (!department && !HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED.equals(action))) {
            return null;
        }

        Map<String, Object> params = event.getParams() == null ? Map.of() : event.getParams();
        String source = Objects.toString(params.get("sourceType"), null);
        String previous = before == null ? null : before.getGroupOid();
        // 해제된 행은 기존 부서를 보존하므로 저장된 groupOid만으로 새 대표를 판단할 수 없다.
        String next = "OUT".equals(source) || "REMOVE".equals(source) ? null : saved.getGroupOid();
        Map<String, Object> after = new LinkedHashMap<>();
        if (department) {
            after.put("groupOid", next);
            after.put("sourceType", source);
        } else {
            after.put("itemStatus", saved.getItemStatus());
            after.put("outTime", params.get("outTime"));
        }

        CmRequestContext context = CmScopedHelper.ctxOrSystem();
        String oid = UUID.randomUUID().toString();
        String requestId = context.getRequestId();
        // 요청이 없는 내부 처리도 합성 요청의 첫 순번이 다른 사건과 겹치지 않아야 한다.
        if (requestId == null || requestId.isBlank() || CmScopedHelper.SYSTEM_REQUEST_ID.equals(requestId)) {
            requestId = CmScopedHelper.SYSTEM_REQUEST_ID + "-" + oid;
        }
        String sessionId = context.getSessionId();
        return ShareHistory.DTO
                .builder()
                .oid(oid)
                .sessionId(sessionId == null || sessionId.isBlank() ? CmScopedHelper.SYSTEM_SESSION_ID : sessionId)
                .requestId(requestId)
                .requestSeq(context.nextRequestSeq())
                .eventTime(DateUtil.currentTime())
                .actorUserOid(Objects.toString(params.get("actorUserOid"), null))
                .actionType(action)
                .targetType(HrGroupUser.Event.TYPE)
                .targetOid(saved.getUserOid())
                .targetKey1(department ? previous : saved.getOid())
                .targetKey2(department ? next : saved.getGroupOid())
                .histBefore(beforeJson(department, before))
                .histAfter(JsonUtil.objectToString(after))
                .histReason(Objects.toString(params.get("changeReason"), null))
                .histSummary(action)
                .build();
    }

    private static String beforeJson(boolean department, HrGroupUser.DTO before) {
        if (before == null) {
            return null;
        }
        String value = department ? before.getGroupOid() : before.getItemStatus();
        return value == null ? null : JsonUtil.objectToString(Map.of(department ? "groupOid" : "itemStatus", value));
    }
}
