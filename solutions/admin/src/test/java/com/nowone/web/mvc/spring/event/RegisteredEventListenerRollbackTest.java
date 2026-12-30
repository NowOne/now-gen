package com.nowone.web.mvc.spring.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.impl.StringCmCache;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.common.service.impl.DefaultRollbackEventInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.event.HrUserEventListener;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.util.ShareHistoryChecksum;
import com.nowone.share.inter.RollbackEventInterService;
import com.nowone.share.persistence.jpa.ShareHistoryJPAdapterRepository;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import com.nowone.share.service.ShareHistoryService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerHistoryTest.PersistentHistoryConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.ShareEventJpaConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.SynchronousAsyncConfig;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 이력은 실제 H2에 저장하고 사용자 복원은 HR 저장소 호출까지 확인한다. */
class RegisteredEventListenerRollbackTest {

    private static final String BEFORE = "{\"oid\":\"target\",\"userId\":\"before\"}";

    private final HrUserRepository users = mock(HrUserRepository.class);
    private final EventPublisher restorePublisher = mock(EventPublisher.class);
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private SpringEventPublisher events;
    private TransactionTemplate transaction;
    private ShareHistoryService histories;

    /** ADD 전용 발행 대역 대신 기본 롤백 구현을 주입하고 커밋 후 콜백을 같은 스레드에서 실행한다. */
    @BeforeEach
    void openHarness() {
        context.register(ShareEventJpaConfig.class, SynchronousAsyncConfig.class, PersistentHistoryConfig.class);
        events = spy(new SpringEventPublisher(context));
        context.registerBean(
                "realRollbackPublisher",
                RollbackEventInterService.class,
                () -> new DefaultRollbackEventInterService(events),
                definition -> definition.setPrimary(true));
        context.registerBean(
                HrUserEventListener.class,
                () -> new HrUserEventListener(
                        context.getBean(EventHistoryService.class),
                        restorePublisher,
                        users,
                        mock(),
                        mock(StringCmCache.class)));
        context.refresh();
        transaction = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
        histories = context.getBean(ShareHistoryService.class);
    }

    /** 테스트별 인메모리 데이터베이스와 이벤트 리스너를 정리한다. */
    @AfterEach
    void closeHarness() {
        context.close();
    }

    /** 사용자 수정 이력은 커밋 전에 원본 OID와 변경 전 값을 발행하고 커밋 후 한 번만 수정을 요청한다. */
    @Test
    void restoresUserAfterHistoryCommit() {
        HrUser.DTO saved = HrUser.DTO
                .builder()
                .oid("target")
                .userId("before")
                .userStatus("LEAVE")
                .build();
        when(users.edit(any(HrUser.DTO.class))).thenReturn(saved);
        saveOriginal("HrUser");
        transaction.executeWithoutResult(status -> {
            ShareHistory.DTO original = histories.rollback("original", "복원");
            assertThat(original.getOid()).isEqualTo("original");
            ArgumentCaptor<HrUser.Event> event = ArgumentCaptor.forClass(HrUser.Event.class);
            verify(events).publish(event.capture());
            assertThat(event.getValue().getEventType()).isEqualTo(HrUser.Event.ROLLBACK);
            assertThat(event.getValue().getParams()).containsEntry("historyOid", "original");
            verifyNoInteractions(users);
        });

        ArgumentCaptor<HrUser.DTO> user = ArgumentCaptor.forClass(HrUser.DTO.class);
        verify(users).edit(user.capture());
        assertThat(user.getValue().getOid()).isEqualTo("target");
        assertThat(user.getValue().getUserId()).isEqualTo("before");
        ArgumentCaptor<HrUser.Event> restored = ArgumentCaptor.forClass(HrUser.Event.class);
        verify(restorePublisher).publish(restored.capture());
        assertThat(restored.getValue().getEventType()).isEqualTo(HrUser.Event.EDIT);
        assertThat(restored.getValue().getParams()).containsEntry("restoreApplied", true);
        assertThat(restored.getValue().getDto()).isSameAs(saved);
        verifyNoMoreInteractions(users, events, restorePublisher);
        assertRollbackRow("HrUser");
    }

    /** 커밋 후 콜백을 등록한 직후 발행이 실패해도 이력과 콜백이 취소되고 같은 원본으로 재시도할 수 있다. */
    @Test
    void abortsHistoryAndAllowsRetryWhenPublicationFails() {
        saveOriginal("HrUser");
        IllegalStateException failure = new IllegalStateException("publish failed");
        doAnswer(invocation -> {
                    invocation.callRealMethod();
                    throw failure;
                })
                .doCallRealMethod()
                .when(events)
                .publish(any(HrUser.Event.class));

        assertThat(assertThrows(IllegalStateException.class, () -> histories.rollback("original", "발행 실패")))
                .isSameAs(failure);
        assertThat(context.getBean(ShareHistoryJPARepository.class).count()).isEqualTo(1);
        verifyNoInteractions(users);

        histories.rollback("original", "재시도");
        assertRollbackRow("HrUser");
        verify(users).edit(any(HrUser.DTO.class));
        verifyNoMoreInteractions(users);
    }

    /** 커밋 후 HR 저장소에서 수정이 실패해도 이력은 남으며 같은 원본으로 복원 요청을 중복 발행하지 않는다. */
    @Test
    void keepsCommittedHistoryWhenUserRestoreFails() {
        saveOriginal("HrUser");
        doThrow(new IllegalStateException("restore failed")).when(users).edit(any(HrUser.DTO.class));

        assertThat(histories.rollback("original", "복원").getOid()).isEqualTo("original");
        CmException failure = assertThrows(CmException.class, () -> histories.rollback("original", "재요청"));
        assertThat(failure.getErrorId()).isEqualTo(CmErrorCode.INVALID_STATUS.getErrorId());
        assertSingleRestore();
    }

    /** 이력 트랜잭션이 취소되면 사용자 수정 이벤트를 발행했어도 복원하지 않고 원본 이력만 남긴다. */
    @Test
    void skipsUserRestoreWhenHistoryTransactionRollsBack() {
        saveOriginal("HrUser");
        transaction.executeWithoutResult(status -> {
            histories.rollback("original", "취소");
            status.setRollbackOnly();
        });

        verifyNoInteractions(users);
        assertThat(context.getBean(ShareHistoryJPARepository.class).count()).isEqualTo(1);
    }

    /** 이력 저장을 취소한 뒤에는 같은 원본으로 재시도할 수 있고 커밋된 요청만 사용자 수정을 수행한다. */
    @Test
    void permitsRetryAfterAbortedRollback() {
        saveOriginal("HrUser");
        transaction.executeWithoutResult(status -> {
            histories.rollback("original", "취소");
            status.setRollbackOnly();
        });
        verifyNoInteractions(users);

        histories.rollback("original", "재시도");

        assertRollbackRow("HrUser");
        verify(users).edit(any(HrUser.DTO.class));
        verifyNoMoreInteractions(users);
    }

    /** 지원하지 않는 대상은 사용자 정보와 모양이 같은 변경 전 값이 있어도 이력과 이벤트를 만들지 않는다. */
    @ParameterizedTest
    @ValueSource(strings = {"ShareConfig", "ShareCode", "ShareGroup", "Unknown", "hruser"})
    void rejectsUnsupportedTarget(String targetType) {
        saveOriginal(targetType);
        assertRejected("original", CmErrorCode.UNSUPPORTED_OPERATION);
    }

    /** 등록·삭제·롤백은 수정의 역연산으로 처리할 수 없으므로 유효한 사용자 정보가 있어도 거부한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ADD", "REMOVE", "ROLLBACK", "UNKNOWN"})
    void rejectsUnsupportedAction(String actionType) {
        saveOriginal("HrUser", actionType, BEFORE);
        assertRejected("original", CmErrorCode.INVALID_STATUS);
    }

    /** 변경 전 정보가 없거나 다른 사용자를 가리키면 사용자 수정과 새 이력을 모두 차단한다. */
    @ParameterizedTest(name = "rejectsInvalidBefore({index})")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "null", "{}", "{\"oid\":\"other\"}"})
    void rejectsInvalidBefore(String before) {
        saveOriginal("HrUser", "EDIT", before);
        assertRejected("original", CmErrorCode.DATA_VALIDATE_ERROR);
    }

    /** 손상된 사용자 JSON은 기존 구문 오류로 전달하고 변경 사항을 남기지 않는다. */
    @Test
    void rejectsMalformedBefore() {
        saveOriginal("HrUser", "EDIT", "{");
        assertRejected("original", CmErrorCode.JSON_SYNTAX_ERROR);
    }

    /** 이력 OID와 업무 대상 OID를 혼동한 요청은 원본 부재로 거부한다. */
    @Test
    void rejectsMissingHistory() {
        saveOriginal("HrUser");
        assertRejected("target", CmErrorCode.DATA_NOT_FOUND);
    }

    /** 같은 원본으로 재요청하거나 생성된 롤백 이력을 재사용해도 최초 한 번만 복원을 요청한다. */
    @Test
    void rejectsRepeatedRollbackAndRollbackOfRollback() {
        saveOriginal("HrUser");
        histories.rollback("original", null);
        String rollbackOid = context.getBean(ShareHistoryJPARepository.class).findAll().stream()
                .filter(row -> "original".equals(row.getRollbackOid()))
                .findFirst()
                .orElseThrow()
                .getOid();
        for (String oid : new String[] {"original", rollbackOid}) {
            CmException failure = assertThrows(CmException.class, () -> histories.rollback(oid, "중복"));
            assertThat(failure.getErrorId()).isEqualTo(CmErrorCode.INVALID_STATUS.getErrorId());
        }
        assertSingleRestore();
    }

    /** 같은 원본을 동시에 요청한 두 트랜잭션 중 하나만 커밋되고 다른 하나는 중복으로 거부된다. */
    @Test
    void serializesConcurrentRollbacks() throws Exception {
        saveOriginal("HrUser");
        CyclicBarrier start = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<String> first = pool.submit(() -> rollbackTogether(start));
            Future<String> second = pool.submit(() -> rollbackTogether(start));
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("original", CmErrorCode.INVALID_STATUS.getErrorId());
        }
        assertSingleRestore();
    }

    private String rollbackTogether(CyclicBarrier start) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            return histories.rollback("original", "동시 요청").getOid();
        } catch (CmException failure) {
            return failure.getErrorId();
        }
    }

    private void assertSingleRestore() {
        assertRollbackRow("HrUser");
        verify(events).publish(any(HrUser.Event.class));
        verify(users).edit(any(HrUser.DTO.class));
        verifyNoMoreInteractions(events, users);
    }

    private void assertRejected(String oid, CmErrorCode expected) {
        assertRejectedWithoutWrites(oid, expected, 1);
    }

    private void assertRejectedWithoutWrites(String oid, CmErrorCode expected, long count) {
        CmException failure = assertThrows(CmException.class, () -> histories.rollback(oid, "확인"));
        assertThat(failure.getErrorId()).isEqualTo(expected.getErrorId());
        assertThat(context.getBean(ShareHistoryJPARepository.class).count()).isEqualTo(count);
        verifyNoInteractions(events, users);
    }

    /** 이벤트 시각이 더 늦더라도 같은 대상의 상위 버전이 존재하면 원본을 되돌릴 수 없다. */
    @Test
    void rejectsOlderVersionEvenWithLaterTimestamp() {
        saveOriginal("HrUser");
        saveEdit("newer", "HrUser", "target");
        assertRejectedWithoutWrites("original", CmErrorCode.INVALID_STATUS, 2);
    }

    /** 동일 대상의 최고 버전이 둘인 비정상 자료는 어느 원본도 안전하게 선택할 수 없다. */
    @Test
    void rejectsAmbiguousLatestVersion() {
        saveOriginal("HrUser");
        saveEdit("duplicate", "HrUser", "target");
        jdbc().update("update now_share_history set target_version = 1 where oid = 'duplicate'");
        assertRejectedWithoutWrites("original", CmErrorCode.INVALID_STATUS, 2);
    }

    /** 다른 대상과 유형의 버전은 무시하고 같은 사용자의 최신 수정 이력만 복원한다. */
    @Test
    void acceptsLatestVersionWithinTargetTypeAndOid() {
        saveOriginal("HrUser");
        saveEdit("latest", "HrUser", "target");
        for (int i = 0; i < 3; i++) {
            saveEdit("other-" + i, "HrUser", "other");
            saveEdit("group-" + i, "ShareGroup", "target");
        }

        assertThat(histories.rollback("latest", "최신 복원").getOid()).isEqualTo("latest");
        assertThat(jdbc().queryForObject(
                                "select target_version from now_share_history where rollback_oid = 'latest'",
                                Integer.class))
                .isEqualTo(3);
        verify(users).edit(any(HrUser.DTO.class));
    }

    /** 변경 전 값이 정상 JSON이어도 저장 뒤 내용만 바뀌었다면 복원 데이터로 사용하지 않는다. */
    @Test
    void rejectsTamperedSnapshot() {
        saveOriginal("HrUser");
        jdbc().update(
                        "update now_share_history set hist_before = ? where oid = 'original'",
                        "{\"oid\":\"target\",\"userId\":\"changed\"}");
        assertRejected("original", CmErrorCode.HASH_CODE_NOT_EQUAL);
    }

    /** 앞선 일반 이력의 커밋을 기다린 뒤 최신 버전을 판정해 오래된 원본의 복원을 막는다. */
    @Test
    void rechecksLatestAfterConcurrentInsert() throws Exception {
        saveOriginal("HrUser");
        CountDownLatch inserted = new CountDownLatch(1);
        CountDownLatch commit = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> writer = pool.submit(() -> transaction.executeWithoutResult(status -> {
                saveEdit("newer", "HrUser", "target");
                inserted.countDown();
                try {
                    assertThat(commit.await(8, TimeUnit.SECONDS)).isTrue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
            }));
            assertThat(inserted.await(5, TimeUnit.SECONDS)).isTrue();
            CountDownLatch started = new CountDownLatch(1);
            Future<?> rollback = pool.submit(() -> {
                started.countDown();
                assertRejectedWithoutWrites("original", CmErrorCode.INVALID_STATUS, 2);
            });
            try {
                assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
                assertThrows(TimeoutException.class, () -> rollback.get(250, TimeUnit.MILLISECONDS));
            } finally {
                commit.countDown();
            }
            writer.get(10, TimeUnit.SECONDS);
            rollback.get(10, TimeUnit.SECONDS);
        }
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(context.getBean(DataSource.class));
    }

    private void saveEdit(String oid, String type, String targetOid) {
        ShareHistory.DTO edit = histories.get("original").toBuilder()
                .oid(oid)
                .requestId(oid)
                .targetType(type)
                .targetOid(targetOid)
                .eventTime(50L)
                .histBefore("{\"oid\":\"" + targetOid + "\",\"userId\":\"before\"}")
                .build();
        histories.add(edit.toBuilder()
                .histChecksum(ShareHistoryChecksum.calculate(edit))
                .build());
    }

    private void saveOriginal(String targetType) {
        saveOriginal(targetType, "EDIT", BEFORE);
    }

    /** 판정할 조건만 다르게 설정한 원본 이력과 해당 체크섬을 저장한다. */
    private void saveOriginal(String targetType, String actionType, String before) {
        ShareHistory.DTO original = ShareHistory.DTO
                .builder()
                .oid("original")
                .sessionId("session")
                .requestId("request")
                .requestSeq(1)
                .actionType(actionType)
                .targetType(targetType)
                .targetOid("target")
                .histBefore(before)
                .histAfter("{\"oid\":\"target\",\"userId\":\"after\"}")
                .eventTime(100L)
                .build();
        transaction.executeWithoutResult(status -> context.getBean(ShareHistoryJPAdapterRepository.class)
                .add(original.toBuilder()
                        .histChecksum(ShareHistoryChecksum.calculate(original))
                        .build()));
    }

    /** 새 이력의 원본 참조와 업무 대상 OID가 구분돼 저장됐는지 확인한다. */
    private void assertRollbackRow(String targetType) {
        assertThat(context.getBean(ShareHistoryJPARepository.class).findAll())
                .hasSize(2)
                .filteredOn(row -> "ROLLBACK".equals(row.getActionType()))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getRollbackOid()).isEqualTo("original");
                    assertThat(row.getTargetType()).isEqualTo(targetType);
                    assertThat(row.getTargetOid()).isEqualTo("target");
                });
    }
}
