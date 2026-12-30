package com.nowone.hr.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.cm.cache.CmCache;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

@ExtendWith(MockitoExtension.class)
class HrUserRollbackFailureTest {

    @Mock
    private EventHistoryService history;

    @Mock
    private EventPublisher publisher;

    @Mock
    private HrUserRepository users;

    @Mock
    private CmCache<HrUser.DTO> userCache;

    @Mock
    private CmCache<String> idCache;

    private final Logger logger = (Logger) LoggerFactory.getLogger(HrUserEventListener.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final HrUser.DTO user =
            HrUser.DTO.builder().oid("private-oid").userId("private-id").build();
    private final HrUser.Event rollback = new HrUser.Event(
            HrUser.Event.ROLLBACK, user, null, Map.of("historyOid", "original", "reason", "private-reason"));
    private final RuntimeException failure = new IllegalStateException("private-message");
    private HrUserEventListener listener;

    /** 커밋 후 실행되는 HR 트랜잭션의 종료 콜백과 리스너 전용 로그를 관찰한다. */
    @BeforeEach
    void setUp() {
        listener = new HrUserEventListener(history, publisher, users, userCache, idCache);
        logs.start();
        logger.addAppender(logs);
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    /** 개별 테스트가 다른 트랜잭션이나 로그 수집에 영향을 주지 않게 정리한다. */
    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
        logger.detachAppender(logs);
        logs.stop();
    }

    /** 사용자 수정 실패는 동일 예외를 전파하며 캐시와 이력을 건드리지 않고 원본 이력으로 한 번만 추적한다. */
    @Test
    void editFailureSkipsCachesAndPreservesCause() {
        doThrow(failure).when(users).edit(user);

        assertThatThrownBy(() -> listener.on(rollback)).isSameAs(failure);
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(users).edit(user);
        verifyNoMoreInteractions(users);
        verifyNoInteractions(history, userCache, idCache, publisher);
        assertFailure("historyOid=original stage=USER_EDIT exception=java.lang.IllegalStateException");
    }

    /** 캐시가 일부만 삭제된 경우도 사용자 수정과 구분하고 비공개 값이나 예외 원문을 남기지 않는다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void cacheFailureIsLoggedOnce(boolean secondCache) {
        if (secondCache) {
            doThrow(failure).when(idCache).remove("USER:private-id");
        } else {
            doThrow(failure).when(userCache).remove("private-oid");
        }

        assertThatThrownBy(() -> listener.on(rollback)).isSameAs(failure);
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(users).edit(user);
        verify(userCache).remove("private-oid");
        if (secondCache) {
            verify(idCache).remove("USER:private-id");
        }
        verifyNoMoreInteractions(users, userCache, idCache, history, publisher);
        assertFailure("historyOid=original stage=CACHE_INVALIDATION exception=java.lang.IllegalStateException");
    }

    /** 이벤트 부가 정보가 없는 기존 호출도 누락된 원본 OID 때문에 복원 예외가 바뀌지 않는다. */
    @Test
    void missingHistoryOidDoesNotMaskFailure() {
        doThrow(failure).when(users).edit(user);

        assertThatThrownBy(() -> listener.on(new HrUser.Event(HrUser.Event.ROLLBACK, user)))
                .isSameAs(failure);

        assertFailure("historyOid=UNKNOWN stage=USER_EDIT exception=java.lang.IllegalStateException");
    }

    /** 제어 문자가 섞인 식별자는 로그 줄을 오염시키지 않도록 식별 불가로 처리한다. */
    @Test
    void malformedHistoryOidIsExcluded() {
        doThrow(failure).when(users).edit(user);
        HrUser.Event event = new HrUser.Event(HrUser.Event.ROLLBACK, user, null, Map.of("historyOid", "fake\nprivate"));

        assertThatThrownBy(() -> listener.on(event)).isSameAs(failure);

        assertFailure("historyOid=UNKNOWN stage=USER_EDIT exception=java.lang.IllegalStateException");
    }

    /** 본문이 성공한 뒤 실제 트랜잭션이 취소되거나 결과가 불명확하면 두 상태를 구분한다. */
    @ParameterizedTest
    @ValueSource(ints = {TransactionSynchronization.STATUS_ROLLED_BACK, TransactionSynchronization.STATUS_UNKNOWN})
    void unsuccessfulTransactionCompletionIsReported(int status) {
        listener.on(rollback);
        assertThat(logs.list).isEmpty();
        TransactionSynchronizationUtils.triggerAfterCompletion(status);

        String outcome = status == TransactionSynchronization.STATUS_ROLLED_BACK ? "ROLLED_BACK" : "UNKNOWN";
        assertFailure("historyOid=original stage=TRANSACTION status=" + outcome);
    }

    /** 정상적으로 복원이 커밋되면 실패 신호나 추가 이력을 남기지 않는다. */
    @Test
    void committedRestoreDoesNotReportFailure() {
        when(users.edit(user)).thenReturn(user);
        listener.on(rollback);
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_COMMITTED);

        assertThat(logs.list).isEmpty();
        verifyNoInteractions(history);
        verify(publisher)
                .publish(argThat(event -> HrUser.Event.EDIT.equals(event.getEventType())
                        && Boolean.TRUE.equals(event.getParams().get("restoreApplied"))
                        && event.getDto() == user));
    }

    /** 추적에 허용한 필드만 한 번 기록하고 원인 예외와 스택은 로그에 첨부하지 않는다. */
    private void assertFailure(String fields) {
        assertThat(logs.list).singleElement().satisfies(entry -> {
            assertThat(entry.getLevel()).isEqualTo(Level.ERROR);
            assertThat(entry.getFormattedMessage()).isEqualTo("롤백 커밋 후 사용자 복원 확인 필요 " + fields);
            assertThat(entry.getThrowableProxy()).isNull();
        });
    }
}
