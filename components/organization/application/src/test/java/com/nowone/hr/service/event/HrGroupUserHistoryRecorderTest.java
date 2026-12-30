package com.nowone.hr.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

class HrGroupUserHistoryRecorderTest {

    private final ShareEventHistoryInterService history = mock(ShareEventHistoryInterService.class);
    private final HrGroupUserEventListener handler =
            new HrGroupUserEventListener(new HrGroupUserHistoryRecorder(history));

    /** 저장소 구현을 바꾸거나 JDK 트랜잭션 프록시로 감싸도 리스너가 계약만 받아야 한다. */
    @Test
    void dependsOnHistoryContract() {
        Class<?> dependency =
                HrGroupUserEventListener.class.getConstructors()[0].getParameterTypes()[0];
        assertThat(dependency.isInterface()).isTrue();
        assertThat(dependency.isAssignableFrom(HrGroupUserHistoryRecorder.class))
                .isTrue();
    }

    /** 최초 저장만 실패하면 같은 이력과 요청 순번으로 한 번 더 저장한 뒤 멈춘다. */
    @Test
    void retriesOnceAfterTransientFailure() {
        doThrow(new IllegalStateException("일시 장애")).doNothing().when(history).addEvent(any());

        commit();

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(2)).addEvent(captor.capture());
        assertThat(captor.getAllValues().getLast())
                .isSameAs(captor.getAllValues().getFirst());
    }

    /** 마지막 저장에서 응답이 끊겨도 이미 커밋한 동일 사건을 확인하면 오류를 남기지 않는다. */
    @Test
    void confirmsLostResponseOnLastAttempt() {
        AtomicReference<ShareHistory.DTO> stored = new AtomicReference<>();
        doThrow(new IllegalStateException("1차"), new IllegalStateException("2차"))
                .doAnswer(call -> {
                    stored.set(call.getArgument(0));
                    throw new IllegalStateException("응답 유실");
                })
                .when(history)
                .addEvent(any());
        when(history.listEvent("HrGroupUser", "u1", "REPRESENTATIVE_DEPT_CHANGE"))
                .thenAnswer(call -> stored.get() == null ? List.of() : List.of(stored.get()));

        assertThat(errorsDuringCommit()).isEmpty();
        verify(history, times(3)).addEvent(any());
        verify(history, times(3)).listEvent("HrGroupUser", "u1", "REPRESENTATIVE_DEPT_CHANGE");
    }

    /** 요청 키가 같아도 처리자가 다른 사건은 성공으로 오인하지 않고 원래 이력을 다시 시도한다. */
    @Test
    void rejectsDifferentActorOnCollision() {
        AtomicReference<ShareHistory.DTO> other = new AtomicReference<>();
        doAnswer(call -> {
                    ShareHistory.DTO row = call.getArgument(0);
                    other.set(row.toBuilder().actorUserOid("other").build());
                    throw new IllegalStateException("충돌");
                })
                .when(history)
                .addEvent(any());
        when(history.listEvent(any(), any(), any())).thenAnswer(call -> List.of(other.get()));

        assertThat(errorsDuringCommit()).hasSize(1);
        verify(history, times(3)).addEvent(any());
    }

    /** 저장과 확인 조회가 모두 실패해도 3회로 끝내고 개인정보와 예외 원문은 출력하지 않는다. */
    @Test
    void logsOnlyIncidentFields() {
        doThrow(new IllegalStateException("private-data")).when(history).addEvent(any());
        when(history.listEvent(any(), any(), any())).thenThrow(new UnsupportedOperationException("private-query"));

        List<ILoggingEvent> errors = errorsDuringCommit();

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(3)).addEvent(captor.capture());
        ShareHistory.DTO row = captor.getValue();
        assertThat(errors).singleElement().satisfies(error -> {
            assertThat(error.getFormattedMessage())
                    .contains("historyOid=" + row.getOid(), "action=REPRESENTATIVE_DEPT_CHANGE", "attempts=3")
                    .contains("saveError=IllegalStateException", "confirmation=UnsupportedOperationException")
                    .doesNotContain("private-", "actor", row.getSessionId(), row.getRequestId());
            assertThat(error.getThrowableProxy()).isNull();
        });
    }

    private List<ILoggingEvent> errorsDuringCommit() {
        Logger logger = (Logger) LoggerFactory.getLogger(HrGroupUserEventListener.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            commit();
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
        return appender.list.stream()
                .filter(entry -> entry.getLevel() == Level.ERROR)
                .toList();
    }

    private void commit() {
        HrGroupUser.DTO before =
                HrGroupUser.DTO.builder().userOid("u1").groupOid("a").build();
        // 동기 수신과 커밋 통지를 분리해 재시도가 커밋 후에만 일어나도록 한다.
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            handler.on(new HrGroupUser.Event(
                    HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                    before.toBuilder().groupOid("b").build(),
                    before,
                    Map.of("actorUserOid", "actor", "sourceType", "SERVICE", "changeReason", "private-reason")));
            TransactionSynchronizationUtils.triggerAfterCommit();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }
}
