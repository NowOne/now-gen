package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ShaUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.util.ShareHistoryChecksum;
import com.nowone.share.inter.RollbackEventInterService;
import com.nowone.share.persistence.ShareHistoryRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.slf4j.LoggerFactory;

class DefaultShareHistoryServiceTest {

    private static final String BEFORE = "{\"oid\":\"user\",\"userId\":\"before\"}";
    private static final String AFTER = "{\"oid\":\"user\",\"userId\":\"after\"}";

    private final ShareHistoryRepository repository = mock(ShareHistoryRepository.class);
    private final RollbackEventInterService publisher = mock(RollbackEventInterService.class, CALLS_REAL_METHODS);
    private final DefaultShareHistoryService service =
            new DefaultShareHistoryService(() -> "rollback-oid", repository, publisher);

    private final ShareHistory.DTO original = withChecksum(ShareHistory.DTO
            .builder()
            .oid("original")
            .requestId("old-request")
            .requestSeq(7)
            .sessionId("old-session")
            .actionType("EDIT")
            .targetType("HrUser")
            .targetOid("user")
            .targetVersion(1)
            .histBefore(BEFORE)
            .histAfter(AFTER)
            .eventTime(100L)
            .build());

    private static ShareHistory.DTO withChecksum(ShareHistory.DTO dto) {
        return dto.toBuilder().histChecksum(ShareHistoryChecksum.calculate(dto)).build();
    }

    /** 이미 이력을 남긴 요청에서 사용자 수정을 되돌리면 다음 순번과 뒤바뀐 전후 값으로 해시를 계산하고 원본을 발행·반환한다. */
    @Test
    void rollbackUsesCurrentRequestAndHashesTheNewEvent() {
        when(repository.lockByOid("original")).thenReturn(original);
        CmRequestContext context = new CmRequestContext("current", "session", "company");
        context.nextRequestSeq();

        ScopedValue.where(CmScopedHelper.CTX, context)
                .run(() -> assertSame(original, service.rollback("original", "취소")));

        ArgumentCaptor<ShareHistory.DTO> saved = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        InOrder order = inOrder(repository, publisher);
        order.verify(repository).add(saved.capture());
        order.verify(publisher).publish(same(original));
        ShareHistory.DTO rollback = saved.getValue();
        assertEquals("current", rollback.getRequestId());
        assertEquals(2, rollback.getRequestSeq());
        assertEquals("session", rollback.getSessionId());
        assertEquals("rollback-oid", rollback.getOid());
        assertEquals("original", rollback.getRollbackOid());
        assertEquals("ROLLBACK", rollback.getActionType());
        assertEquals("취소", rollback.getHistReason());
        verify(repository, never()).getNextTargetVersion(any(), any());
        assertNull(rollback.getTargetVersion());
        assertEquals(AFTER, rollback.getHistBefore());
        assertEquals(BEFORE, rollback.getHistAfter());
        assertTrue(rollback.getEventTime() > original.getEventTime());
        assertEquals(rollback.getEventTime(), rollback.getInsertTime());
        String input = String.join(
                "\u001F",
                "ROLLBACK",
                "HrUser",
                "user",
                AFTER,
                BEFORE,
                rollback.getEventTime().toString());
        assertEquals(ShaUtil.toSha256Hex(input.getBytes(StandardCharsets.UTF_8)), rollback.getHistChecksum());
        assertEquals(ShareHistoryChecksum.calculate(original), original.getHistChecksum());
        assertEquals("old-request", original.getRequestId());
    }

    /** 요청 정보가 비어 있는 내부 호출에서도 원본의 요청·세션을 재사용하지 않고 추적 가능한 키로 저장한다. */
    @Test
    void rollbackUsesSyntheticKeysForBlankIdentifiers() {
        when(repository.lockByOid("original")).thenReturn(original);
        CmRequestContext context = new CmRequestContext(" ", null, "company");

        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> service.rollback("original", "취소"));

        ArgumentCaptor<ShareHistory.DTO> saved = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(repository).add(saved.capture());
        assertEquals(
                CmScopedHelper.SYSTEM_REQUEST_ID + "-rollback-oid",
                saved.getValue().getRequestId());
        assertEquals(CmScopedHelper.SYSTEM_SESSION_ID, saved.getValue().getSessionId());
        assertEquals(1, saved.getValue().getRequestSeq());
    }

    /** 저장 실패를 모의하여 새 이력이 기록되지 않으면 원본 복원 이벤트도 발행하지 않는지 검증한다. */
    @Test
    void rollbackDoesNotPublishWhenInsertFails() {
        when(repository.lockByOid("original")).thenReturn(original);
        IllegalStateException failure = new IllegalStateException("insert failed");
        when(repository.add(any(ShareHistory.DTO.class))).thenThrow(failure);

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.rollback("original", "취소")));
        verify(publisher, never()).publish(any());
    }

    /** 발행 예외에 사용자 정보가 담겨도 로그에는 이력 식별자와 실패 유형만 남기고 예외는 그대로 전파한다. */
    @Test
    void logsPublicationFailureWithoutUserData() {
        when(repository.lockByOid("original")).thenReturn(original);
        IllegalStateException failure = new IllegalStateException(BEFORE);
        doThrow(failure).when(publisher).publish(original);
        Logger logger = (Logger) LoggerFactory.getLogger(DefaultShareHistoryService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            assertSame(failure, assertThrows(IllegalStateException.class, () -> service.rollback("original", "사유")));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }

        List<ILoggingEvent> errors = appender.list.stream()
                .filter(event -> event.getLevel() == Level.ERROR)
                .toList();
        assertEquals(1, errors.size());
        ILoggingEvent error = errors.getFirst();
        assertEquals(
                "롤백 이벤트 발행 실패 historyOid=original rollbackHistoryOid=rollback-oid exception=java.lang.IllegalStateException",
                error.getFormattedMessage());
        assertNull(error.getThrowableProxy());
    }

    /** 원본 식별자가 없거나 공백뿐이면 저장소와 발행 구현을 호출하지 않는다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void rejectsBlankHistoryOid(String oid) {
        CmException failure = assertThrows(CmException.class, () -> service.rollback(oid, null));
        assertEquals(CmErrorCode.REQUIRED_ERROR.getErrorId(), failure.getErrorId());
        verifyNoInteractions(repository, publisher);
    }

    /** 대상 OID가 누락된 수정 이력은 복원할 사용자를 특정할 수 없어 거부한다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void rejectsMissingTargetOid(String targetOid) {
        when(repository.lockByOid("original"))
                .thenReturn(original.toBuilder().targetOid(targetOid).build());
        CmException failure = assertThrows(CmException.class, () -> service.rollback("original", null));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), failure.getErrorId());
        verify(repository, never()).add(any(ShareHistory.DTO.class));
        verifyNoInteractions(publisher);
    }

    /** 복원 이벤트 준비 단계에서 미지원 유형을 거부하면 저장 시도와 요청 순번 소모를 막는다. */
    @Test
    void rejectsUnsupportedTargetBeforeInsert() {
        ShareHistory.DTO unsupported =
                withChecksum(original.toBuilder().targetType("ShareConfig").build());
        when(repository.lockByOid("original")).thenReturn(unsupported);
        CmException rejection = new CmException(CmErrorCode.UNSUPPORTED_OPERATION);
        doThrow(rejection).when(publisher).prepare(unsupported);
        CmRequestContext context = new CmRequestContext("current", "session", "company");

        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            assertSame(rejection, assertThrows(CmException.class, () -> service.rollback("original", null)));
            assertEquals(1, context.nextRequestSeq());
        });
        verify(repository, never()).add(any(ShareHistory.DTO.class));
        verify(publisher, never()).publish(any());
    }

    /** 이미 롤백된 원본을 재요청해도 새 이력과 이벤트, 요청 순번이 생기지 않는다. */
    @Test
    void rejectsRepeatedRollbackBeforeAllocatingSequence() {
        when(repository.lockByOid("original")).thenReturn(original);
        when(repository.hasRollbackConflict(original)).thenReturn(true);
        CmRequestContext context = new CmRequestContext("current", "session", "company");

        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            CmException failure = assertThrows(CmException.class, () -> service.rollback("original", null));
            assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), failure.getErrorId());
            assertEquals(1, context.nextRequestSeq());
        });
        verify(repository, never()).add(any(ShareHistory.DTO.class));
        verifyNoInteractions(publisher);
    }

    /** 원본 체크섬이 없거나 저장된 값과 맞지 않으면 순번을 소모하거나 복원 이벤트를 준비하지 않는다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "invalid"})
    void rejectsInvalidChecksum(String checksum) {
        assertRejectedBeforePrepare(
                original.toBuilder().histChecksum(checksum).build(), CmErrorCode.HASH_CODE_NOT_EQUAL);
    }

    /** 기존 체크섬을 유지한 채 변경 후 값 또는 발생 시각만 바꾸어도 무결성 오류로 거부한다. */
    @Test
    void rejectsChangedHistoryFields() {
        assertRejectedBeforePrepare(original.toBuilder().histAfter(BEFORE).build(), CmErrorCode.HASH_CODE_NOT_EQUAL);
        assertRejectedBeforePrepare(original.toBuilder().eventTime(101L).build(), CmErrorCode.HASH_CODE_NOT_EQUAL);
    }

    /** 채번되지 않았거나 유효하지 않은 버전은 체크섬이 일치하더라도 최신 버전으로 인정하지 않는다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsInvalidVersion(Integer version) {
        assertRejectedBeforePrepare(original.toBuilder().targetVersion(version).build(), CmErrorCode.INVALID_STATUS);
    }

    /** 요약과 차이 이력은 원본 스냅샷이 없어 체크섬이 맞더라도 발행과 새 이력 작성을 거절한다. */
    @Test
    void rejectsIncompleteSnapshot() {
        assertRejectedBeforePrepare(
                withChecksum(original.toBuilder().histBefore(null).build()), CmErrorCode.DATA_VALIDATE_ERROR);
    }

    private void assertRejectedBeforePrepare(ShareHistory.DTO source, CmErrorCode expected) {
        when(repository.lockByOid("original")).thenReturn(source);
        CmRequestContext context = new CmRequestContext("current", "session", "company");
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            CmException failure = assertThrows(CmException.class, () -> service.rollback("original", null));
            assertEquals(expected.getErrorId(), failure.getErrorId());
            assertEquals(1, context.nextRequestSeq());
        });
        verify(repository, never()).add(any(ShareHistory.DTO.class));
        verifyNoInteractions(publisher);
    }

    /** 전체 스냅샷과 차이 기록 모두 이전·현재 버전과 실제로 바뀐 필드 이름만 반환한다. */
    @Test
    void reportsChangedFieldsWithoutValues() {
        when(repository.get("original")).thenReturn(original);
        var first = service.changes("original");
        assertNull(first.previousVersion());
        assertEquals(1, first.version());
        assertEquals(List.of("userId"), first.fields());
        when(repository.get("next"))
                .thenReturn(original.toBuilder()
                        .targetVersion(2)
                        .histBefore(null)
                        .histAfter("{\"userId\":{\"before\":\"old\"}}")
                        .histSummary("EDIT DIFF 복원 불가")
                        .build());
        var next = service.changes("next");
        assertEquals(1, next.previousVersion());
        assertEquals(2, next.version());
        assertEquals(List.of("userId"), next.fields());
    }

    /** 수동 수정·삭제는 거부하고 복원된 이력은 추가 전용 저장 경로로만 기록한다. */
    @Test
    void refusesEditingOrDeletingAuditRecords() {
        assertThrows(CmException.class, () -> service.edit(original));
        assertThrows(CmException.class, () -> service.remove(original));
        verifyNoInteractions(repository);
    }
}
