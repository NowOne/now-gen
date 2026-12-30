package com.nowone.web.mvc.spring.event;

import static com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.shareGroupAdded;
import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.common.service.impl.DefaultEventHistoryService;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.inter.RollbackEventInterService;
import com.nowone.share.inter.impl.DefaultShareEventHistoryInterService;
import com.nowone.share.persistence.jpa.ShareHistoryJPAdapterRepository;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import com.nowone.share.service.impl.DefaultShareHistoryService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.ShareEventJpaConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.SynchronousAsyncConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** S6: 실제 이력 저장 체인이 커밋된 H2 행을 남기는지 동기 실행기로 확인한다. */
class RegisteredEventListenerHistoryTest {

    private static final String TARGET_OID = "stage4-history-group";

    private AnnotationConfigApplicationContext context;
    private SpringEventPublisher publisher;
    private TransactionTemplate transaction;
    private JdbcTemplate jdbc;

    @BeforeEach
    void openHarness() {
        // 케이스별로 빈 DB를 생성한다. 행 저장 확인은 S5 워커 스케줄링과 분리한다.
        context = new AnnotationConfigApplicationContext(
                ShareEventJpaConfig.class, SynchronousAsyncConfig.class, PersistentHistoryConfig.class);
        publisher = context.getBean(SpringEventPublisher.class);
        transaction = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        assertThat(readRows()).isEmpty();
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
    }

    @AfterEach
    void closeHarness() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void s6PersistsBoundRequestHistoryAfterCommit() {
        CmRequestContext requestContext = new CmRequestContext("s6-request", "s6-session", "comp-1");
        ScopedValue.where(CmScopedHelper.CTX, requestContext).run(() -> publishInTransaction(false));
        assertPersistedRow("바인딩 커밋", "s6-session", "s6-request");
    }

    @Test
    void s6PersistsSyntheticIdsAfterUnboundCommit() {
        publishInTransaction(false);
        assertPersistedRow("미바인딩 커밋", "NO-SESSION", "NO-REQUEST");
    }

    @Test
    void s6DoesNotPersistHistoryAfterPublisherRollback() {
        publishInTransaction(true);
        List<HistoryRow> rows = readRows();
        assertThat(rows).isEmpty();
        System.out.printf("S6 발행 롤백: rows=%d%n", rows.size());
    }

    private void publishInTransaction(boolean rollBack) {
        ShareGroup.Event event = shareGroupAdded(TARGET_OID);
        transaction.executeWithoutResult(status -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                    .isTrue();
            publisher.publish(event);
            if (rollBack) {
                // 이력 서비스의 롤백 기능이 아니라 발행 트랜잭션 자체를 롤백한다.
                status.setRollbackOnly();
            }
        });
    }

    private void assertPersistedRow(String scenario, String sessionId, String requestId) {
        List<HistoryRow> rows = readRows();
        assertThat(rows).hasSize(1);
        HistoryRow row = rows.getFirst();
        assertThat(row.oid()).isEqualTo("stage4-history-1").isNotEqualTo(TARGET_OID);
        assertThat(row.actionType()).isEqualTo(ShareGroup.Event.ADD);
        assertThat(row.targetType()).isEqualTo(ShareGroup.Event.TYPE);
        assertThat(row.targetOid()).isEqualTo(TARGET_OID);
        assertThat(row.sessionId()).isEqualTo(sessionId);
        assertThat(row.requestId()).isEqualTo(requestId);
        assertThat(row.requestSeq()).isEqualTo(1);
        assertThat(row.targetVersion()).isEqualTo(1);
        assertThat(row.checksum()).isNotBlank();
        System.out.printf("S6 %s: rows=%d, row=%s%n", scenario, rows.size(), row);
    }

    private List<HistoryRow> readRows() {
        // 발행 완료 후 독립 JDBC 조회로 확인한다. JPA 영속성 컨텍스트나 서비스 반환값은 증거로 쓰지 않는다.
        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                .isFalse();
        return jdbc.query(
                """
                SELECT oid, action_type, target_type, target_oid, session_id, request_id,
                       request_seq, target_version, hist_checksum
                FROM PUBLIC.now_share_history
                """,
                (resultSet, rowNumber) -> new HistoryRow(
                        resultSet.getString("oid"),
                        resultSet.getString("action_type"),
                        resultSet.getString("target_type"),
                        resultSet.getString("target_oid"),
                        resultSet.getString("session_id"),
                        resultSet.getString("request_id"),
                        resultSet.getObject("request_seq", Integer.class),
                        resultSet.getObject("target_version", Integer.class),
                        resultSet.getString("hist_checksum")));
    }

    private record HistoryRow(
            String oid,
            String actionType,
            String targetType,
            String targetOid,
            String sessionId,
            String requestId,
            Integer requestSeq,
            Integer targetVersion,
            String checksum) {}

    @Configuration(proxyBeanMethods = false)
    @Import({
        DefaultEventHistoryService.class,
        DefaultShareEventHistoryInterService.class,
        DefaultShareHistoryService.class,
        ShareHistoryJPAdapterRepository.class
    })
    static class PersistentHistoryConfig {

        @Bean(destroyMethod = "")
        @Primary
        EntityManager historyEntityManager(EntityManagerFactory entityManagerFactory) {
            // EMF 프록시도 EntityManager 후보로 노출되므로 실제 어댑터에 공유 프록시를 우선 주입한다.
            // 어댑터와 실제 Spring Data 저장소가 동일한 트랜잭션의 EntityManager를 사용한다.
            return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        }

        @Bean
        ShareHistoryJPARepository shareHistoryJPARepository(EntityManager historyEntityManager) {
            // 저장소 스캔 없이 이력 저장소 하나만 구현한다. 버전 쿼리와 저장은 실제 JPA에 위임한다.
            return new JpaRepositoryFactory(historyEntityManager).getRepository(ShareHistoryJPARepository.class);
        }

        @Bean
        ModelMapper modelMapper() {
            return new ModelMapper();
        }

        @Bean
        IdGenerator idGenerator() {
            // 운영 ID 생성 인프라를 띄우지 않고 이력 OID 할당 결과를 직접 확인할 수 있게 한다.
            AtomicInteger sequence = new AtomicInteger();
            return () -> "stage4-history-" + sequence.incrementAndGet();
        }

        @Bean
        RollbackEventInterService rollbackEventInterService() {
            // 생성자 의존성이지만 ADD 경로에서는 호출되면 안 된다.
            return dto -> {
                throw new AssertionError("S6 ADD 검증에서는 보상 롤백 이벤트를 발행하지 않습니다.");
            };
        }
    }
}
