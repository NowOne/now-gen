package com.nowone.web.mvc.spring.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.common.service.impl.DefaultEventHistoryService;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.RegistrationOnlyEventHistoryService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.ShareEventJpaConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.SynchronousAsyncConfig;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 실제 SHARE 리스너 등록·발행 경로에서 커밋 조건과 요청 컨텍스트 계약을 검증한다. */
class RegisteredEventListenerTransactionTest {

    private static final String GROUP_OID = "stage3-group";

    private AnnotationConfigApplicationContext context;
    private SpringEventPublisher springEventPublisher;
    private TransactionTemplate transactionTemplate;
    private RegistrationOnlyEventHistoryService historyService;
    private RecordingHistoryPort historyPort;

    @BeforeEach
    void openHarness() {
        // 테스트마다 별도 H2와 호출 기록을 사용한다. S0 목록용 구성과 운영 비동기 설정은 가져오지 않는다.
        context = new AnnotationConfigApplicationContext(
                ShareEventJpaConfig.class, SynchronousAsyncConfig.class, RecordingHistoryConfig.class);
        springEventPublisher = context.getBean(SpringEventPublisher.class);
        transactionTemplate = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
        historyService = context.getBean(RegistrationOnlyEventHistoryService.class);
        historyPort = context.getBean(RecordingHistoryPort.class);
    }

    @AfterEach
    void closeHarness() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void s1InvokesListenerExactlyOnceAfterCommit() {
        ShareHistory.DTO history = commitAndObserve();
        System.out.printf(
                "S1 커밋 전 0회, 커밋 후 %d회: action=%s, target=%s/%s%n",
                historyService.addedEvents().size(),
                history.getActionType(),
                history.getTargetType(),
                history.getTargetOid());
    }

    @Test
    void s2DoesNotInvokeListenerOnRollback() {
        transactionTemplate.executeWithoutResult(status -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                    .isTrue();
            springEventPublisher.publish(addEvent());
            assertNoHistory();
            // 예외로 흐름을 끊지 않고 실제 발행 트랜잭션을 명시적으로 롤백한다.
            status.setRollbackOnly();
        });

        assertNoHistory();
        System.out.printf("S2 롤백 후 %d회%n", historyService.addedEvents().size());
    }

    @Test
    void s3DoesNotInvokeListenerOutsideTransaction() {
        // 활성 트랜잭션과 동기화가 모두 없어 AFTER_COMMIT 콜백이 등록될 수 없는 경계다.
        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                .isFalse();
        assertThat(TransactionSynchronizationManager.isSynchronizationActive()).isFalse();
        springEventPublisher.publish(addEvent());

        assertNoHistory();
        System.out.printf("S3 무트랜잭션 발행 후 %d회%n", historyService.addedEvents().size());
    }

    @Test
    void s4UsesBoundRequestContextThroughCommit() {
        CmRequestContext ctx = new CmRequestContext("request-1", "session-1", "comp-1");

        // 발행뿐 아니라 커밋 콜백까지 스코프 안에서 끝내야 동기 리스너가 같은 요청을 읽는다.
        ScopedValue.where(CmScopedHelper.CTX, ctx).run(() -> {
            assertThat(CmScopedHelper.CTX.get()).isSameAs(ctx);
            assertRequestHistory("바인딩", commitAndObserve(), "session-1", "request-1");
        });
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
    }

    @Test
    void s4UsesSyntheticRequestContextWhenUnbound() {
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
        assertRequestHistory("미바인딩", commitAndObserve(), "NO-SESSION", "NO-REQUEST");
        // 합성 컨텍스트 사용은 호출 스레드에 새로운 요청 스코프를 남기지 않는다.
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
    }

    private ShareHistory.DTO commitAndObserve() {
        ShareGroup.Event event = addEvent();
        transactionTemplate.executeWithoutResult(status -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                    .isTrue();
            springEventPublisher.publish(event);
            // 발행은 끝났지만 아직 커밋 전이다. 즉시 처리로 바뀌는 회귀를 여기서 검출한다.
            assertNoHistory();
        });

        // 정상 콜백 반환은 커밋을 요청한다. 동기 실행기이므로 반환 뒤 별도 대기 없이 결과를 판정한다.
        // 현재 ADD 분기는 on 한 번당 add를 한 번 호출한다. 하류 DTO와 별개로 원본 이벤트도 센다.
        assertThat(historyService.addedEvents()).singleElement().isSameAs(event);
        assertThat(historyPort.addedHistory).hasSize(1);
        ShareHistory.DTO history = historyPort.addedHistory.getFirst();
        assertThat(history.getActionType()).isEqualTo(ShareGroup.Event.ADD);
        assertThat(history.getTargetType()).isEqualTo(ShareGroup.Event.TYPE);
        assertThat(history.getTargetOid()).isEqualTo(GROUP_OID);
        return history;
    }

    private void assertNoHistory() {
        assertThat(historyService.addedEvents()).isEmpty();
        assertThat(historyPort.addedHistory).isEmpty();
    }

    private void assertRequestHistory(String scenario, ShareHistory.DTO history, String sessionId, String requestId) {
        assertThat(history.getSessionId()).isEqualTo(sessionId);
        assertThat(history.getRequestId()).isEqualTo(requestId);
        assertThat(history.getRequestSeq()).isEqualTo(1);
        System.out.printf(
                "S4 %s %d회: session=%s, request=%s, seq=%d%n",
                scenario,
                historyService.addedEvents().size(),
                history.getSessionId(),
                history.getRequestId(),
                history.getRequestSeq());
    }

    private static ShareGroup.Event addEvent() {
        ShareGroup.DTO dto = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .groupType("stage3")
                .compOid("comp-1")
                .groupName("Stage 3 group")
                .build();
        ShareGroup.DTO beforeDTO = dto.toBuilder().groupName("Before ADD").build();
        ShareGroup.Event event = ShareGroup.Event.builder()
                .eventType(ShareGroup.Event.ADD)
                .dto(dto)
                .beforeDTO(beforeDTO)
                .build();
        // 잘못된 대상 때문에 이력 처리가 스킵된 결과를 미호출로 오인하지 않는다.
        assertThat(event.hasValidTarget()).isTrue();
        return event;
    }

    @Configuration(proxyBeanMethods = false)
    static class RecordingHistoryConfig {

        @Bean
        RecordingHistoryPort historyPort() {
            return new RecordingHistoryPort();
        }

        @Bean
        RegistrationOnlyEventHistoryService eventHistoryService(RecordingHistoryPort historyPort) {
            // 요청 ID와 센티넬은 대역이 만들지 않는다. 실제 #183 구현이 만든 DTO를 하류에서 관찰한다.
            return new RegistrationOnlyEventHistoryService(new DefaultEventHistoryService(historyPort));
        }
    }

    /** 이력 쓰기 대신 최종 DTO만 보관한다. 실제 H2 이력 행 검증은 S6에서 수행한다. */
    static final class RecordingHistoryPort implements ShareEventHistoryInterService {

        private final List<ShareHistory.DTO> addedHistory = new ArrayList<>();

        @Override
        public Integer getNextTargetVersion(String targetType, String targetOid) {
            return 1;
        }

        @Override
        public void addEvent(ShareHistory.DTO dto) {
            addedHistory.add(dto);
        }

        @Override
        public List<ShareHistory.DTO> listEvent(String targetType, String targetOid, String actionType) {
            throw new UnsupportedOperationException("Stage 3에서는 이력 조회를 실행하지 않는다.");
        }
    }
}
