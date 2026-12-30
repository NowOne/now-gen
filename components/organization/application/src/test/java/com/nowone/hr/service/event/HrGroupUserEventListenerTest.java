package com.nowone.hr.service.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

@ExtendWith(MockitoExtension.class)
class HrGroupUserEventListenerTest {

    @Mock
    private ShareEventHistoryInterService eventHistoryService;

    private HrGroupUserEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new HrGroupUserEventListener(new HrGroupUserHistoryRecorder(eventHistoryService));
    }

    /** 대표 부서 변경 시 이전·이후 부서와 사용자 식별자를 전달하고 버전은 저장소에 맡긴다. */
    @Test
    void onRepresentativeDeptChanged_shouldRecordRepresentativeDeptHistory() {
        ArgumentCaptor<ShareHistory.DTO> historyCaptor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        HrGroupUser.DTO previousRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO savedRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-2")
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        Map<String, Object> params = new HashMap<>();
        params.put("actorUserOid", "actor-1");
        params.put("sourceType", "MANUAL");
        params.put("changeReason", "조직개편");
        HrGroupUser.Event event = new HrGroupUser.Event(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                savedRepresentativeDept,
                previousRepresentativeDept,
                params);

        commit(event);

        verify(eventHistoryService).addEvent(historyCaptor.capture());
        ShareHistory.DTO history = historyCaptor.getValue();
        assertEquals("REPRESENTATIVE_DEPT_CHANGE", history.getActionType());
        assertEquals("HrGroupUser", history.getTargetType());
        assertEquals("user-1", history.getTargetOid());
        assertEquals("dept-1", history.getTargetKey1());
        assertEquals("dept-2", history.getTargetKey2());
        assertEquals("actor-1", history.getActorUserOid());
        assertEquals("조직개편", history.getHistReason());
        assertNotNull(history.getSessionId());
        assertNotNull(history.getRequestId());
        assertEquals(1, history.getRequestSeq());
        assertNull(history.getTargetVersion());
        verifyNoMoreInteractions(eventHistoryService);
    }

    /** OUT 때 비활성 행에 이전 부서가 남아 있어도 해제 이력의 새 부서는 없어야 한다. */
    @Test
    void clearsDepartmentOnExit() {
        HrGroupUser.DTO before = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("dept-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        commit(new HrGroupUser.Event(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                before.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build(),
                before,
                Map.of("actorUserOid", "actor-1", "sourceType", "OUT")));

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(eventHistoryService).addEvent(captor.capture());
        assertEquals("dept-1", captor.getValue().getTargetKey1());
        assertNull(captor.getValue().getTargetKey2());
        assertEquals(
                "OUT", JsonUtil.toStringMap(captor.getValue().getHistAfter()).get("sourceType"));
    }

    /** 미래 소속 예약을 무효화하면 관계와 사용자 식별자를 보존하고 버전 조회 없이 기록한다. */
    @Test
    void onFutureReservedRelationInvalidated_shouldRecordInvalidationHistory() {
        ArgumentCaptor<ShareHistory.DTO> historyCaptor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        HrGroupUser.DTO futureReservedRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(300L)
                .endTime(400L)
                .build();
        HrGroupUser.DTO invalidatedRelation = futureReservedRelation.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        Map<String, Object> params = new HashMap<>();
        params.put("actorUserOid", "actor-1");
        params.put("outTime", 200L);
        HrGroupUser.Event event = new HrGroupUser.Event(
                HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED,
                invalidatedRelation,
                futureReservedRelation,
                params);

        commit(event);

        verify(eventHistoryService).addEvent(historyCaptor.capture());
        ShareHistory.DTO history = historyCaptor.getValue();
        assertEquals("FUTURE_RESERVED_RELATION_INVALIDATED", history.getActionType());
        assertEquals("HrGroupUser", history.getTargetType());
        assertEquals("user-1", history.getTargetOid());
        assertEquals("group-user-1", history.getTargetKey1());
        assertEquals("vg-1", history.getTargetKey2());
        assertNotNull(history.getHistAfter());
        assertEquals("DISABLED", JsonUtil.toStringMap(history.getHistAfter()).get("itemStatus"));
        assertEquals("actor-1", history.getActorUserOid());
        assertNull(history.getTargetVersion());
        verifyNoMoreInteractions(eventHistoryService);
    }

    /** 커밋 통지 전에는 Share를 호출하지 않아야 한다. */
    private void commit(HrGroupUser.Event event) {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            listener.on(event);
            verifyNoInteractions(eventHistoryService);
            TransactionSynchronizationUtils.triggerAfterCommit();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }
}
