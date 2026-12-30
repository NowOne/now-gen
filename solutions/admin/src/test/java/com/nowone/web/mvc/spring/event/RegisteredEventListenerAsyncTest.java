package com.nowone.web.mvc.spring.event;

import static com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.shareGroupAdded;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.common.service.impl.DefaultEventHistoryService;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.web.mvc.spring.config.AsyncConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.ShareEventJpaConfig;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** S5: 운영 실행기와 데코레이터로 대표 ADD 리스너의 워커 컨텍스트 전파를 검증한다. */
class RegisteredEventListenerAsyncTest {

    private static final long TIMEOUT_SECONDS = 5;
    private static final String TARGET_OID = "stage4-async-group";

    @Test
    void s5PropagatesBoundContextToWorker() throws InterruptedException {
        assertWorkerHistory(
                "바인딩", new CmRequestContext("s5-request", "s5-session", "comp-1"), "s5-session", "s5-request");
    }

    @Test
    void s5UsesSyntheticIdsOnWorkerWithoutBinding() throws InterruptedException {
        assertWorkerHistory("미바인딩", null, "NO-SESSION", "NO-REQUEST");
    }

    private static void assertWorkerHistory(
            String scenario, CmRequestContext requestContext, String sessionId, String requestId)
            throws InterruptedException {
        // 동기 설정 대신 운영 AsyncConfig를 직접 등록한다. 리스너나 실행기의 구현을 재정의하지 않는다.
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
                ShareEventJpaConfig.class, AsyncConfig.class, AsyncHistoryConfig.class)) {
            ThreadPoolExecutor pool = context.getBean("taskExecutor", ThreadPoolTaskExecutor.class)
                    .getThreadPoolExecutor();
            WorkerHistoryPort port = context.getBean(WorkerHistoryPort.class);
            SpringEventPublisher publisher = context.getBean(SpringEventPublisher.class);
            TransactionTemplate transaction = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
            ShareGroup.Event event = shareGroupAdded(TARGET_OID);
            String submittingThread = Thread.currentThread().getName();
            Runnable commit = () -> transaction.executeWithoutResult(status -> {
                assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                        .isTrue();
                publisher.publish(event);
            });

            assertThat(CmScopedHelper.CTX.isBound()).isFalse();
            if (requestContext == null) {
                commit.run();
            } else {
                // 발행뿐 아니라 AFTER_COMMIT 콜백의 실행기 제출까지 바인딩 범위에 둔다.
                ScopedValue.where(CmScopedHelper.CTX, requestContext).run(commit);
            }
            assertThat(CmScopedHelper.CTX.isBound()).isFalse();

            boolean observed = port.historyRecorded.await(TIMEOUT_SECONDS, SECONDS);
            assertThat(observed)
                    .as(
                            "S5 %s DTO 관측: %d초 내 미수신 시 워커 로그 확인 (active=%d, queued=%d, completed=%d)",
                            scenario,
                            TIMEOUT_SECONDS,
                            pool.getActiveCount(),
                            pool.getQueue().size(),
                            pool.getCompletedTaskCount())
                    .isTrue();

            // 래치는 DTO 관측을 알린다. 발행은 이미 끝났으므로 풀을 정상 종료해 모든 제출 작업이
            // 반환한 뒤 횟수를 단언한다. 첫 콜백 직후에 읽어 지연된 중복 호출을 놓치지 않는다.
            pool.shutdown();
            assertThat(pool.awaitTermination(TIMEOUT_SECONDS, SECONDS))
                    .as("S5 %s 리스너 작업 종료 (%d초)", scenario, TIMEOUT_SECONDS)
                    .isTrue();
            assertThat(port.observations).hasSize(1);
            WorkerObservation observation = port.observations.element();
            assertThat(observation.threadName()).startsWith("CmAsync-").isNotEqualTo(submittingThread);
            if (requestContext == null) {
                assertThat(observation.requestContext()).isNull();
            } else {
                assertThat(observation.requestContext()).isSameAs(requestContext);
            }
            ShareHistory.DTO dto = observation.dto();
            assertThat(dto.getActionType()).isEqualTo(ShareGroup.Event.ADD);
            assertThat(dto.getTargetType()).isEqualTo(ShareGroup.Event.TYPE);
            assertThat(dto.getTargetOid()).isEqualTo(TARGET_OID);
            assertThat(dto.getSessionId()).isEqualTo(sessionId);
            assertThat(dto.getRequestId()).isEqualTo(requestId);
            assertThat(dto.getRequestSeq()).isEqualTo(1);
            System.out.printf(
                    "S5 %s: calls=%d, session=%s, request=%s, seq=%d, submitter=%s, worker=%s, workerBound=%s%n",
                    scenario,
                    port.observations.size(),
                    dto.getSessionId(),
                    dto.getRequestId(),
                    dto.getRequestSeq(),
                    submittingThread,
                    observation.threadName(),
                    observation.requestContext() != null);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class AsyncHistoryConfig {

        @Bean
        WorkerHistoryPort workerHistoryPort() {
            return new WorkerHistoryPort();
        }

        @Bean
        DefaultEventHistoryService eventHistoryService(WorkerHistoryPort workerHistoryPort) {
            // 실제 이력 서비스가 ID와 순번을 만든다. 이 슬라이스에서는 DB 저장만 관측 포트로 대체한다.
            return new DefaultEventHistoryService(workerHistoryPort);
        }
    }

    private record WorkerObservation(String threadName, CmRequestContext requestContext, ShareHistory.DTO dto) {}

    static final class WorkerHistoryPort implements ShareEventHistoryInterService {

        private final CountDownLatch historyRecorded = new CountDownLatch(1);
        private final Queue<WorkerObservation> observations = new ConcurrentLinkedQueue<>();

        /** 저장소와 분리해 첫 ADD 이력의 버전을 사용한다. */
        @Override
        public Integer getNextTargetVersion(String targetType, String targetOid) {
            return 1;
        }

        /** DTO, 합성 객체와 별개인 워커의 실제 바인딩, 실행 스레드를 기록한 후 대기자를 깨운다. */
        @Override
        public void addEvent(ShareHistory.DTO dto) {
            observations.add(new WorkerObservation(Thread.currentThread().getName(), CmScopedHelper.ctx(), dto));
            historyRecorded.countDown();
        }

        /** S5는 이력 조회를 사용하지 않는다. */
        @Override
        public List<ShareHistory.DTO> listEvent(String targetType, String targetOid, String actionType) {
            throw new UnsupportedOperationException("S5에서는 이력 조회를 호출하지 않습니다.");
        }
    }
}
