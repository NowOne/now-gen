package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.RollbackException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

class ShareHistoryConcurrentVersionTest {
    private static final int WORKERS = 4;
    private static final int TIMEOUT_SECONDS = 30;
    private static final String TYPE = "ShareConfig";
    private static final String TARGET = "concurrent-target";

    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    private EntityManagerFactory emf;
    private JdbcTemplate jdbc;

    /** 매번 독립 H2에 DBML의 대상 버전 유일 키를 설정한다. null 대상은 유일 키만으로 보호되지 않는다. */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:history_race_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(ShareHistoryEntity.class.getName()));
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factory.afterPropertiesSet();
        emf = factory.getObject();
        jdbc.execute("ALTER TABLE now_share_history ADD CONSTRAINT uk_share_history_target_version "
                + "UNIQUE (target_type, target_oid, target_version)");
    }

    /** 테스트의 트랜잭션과 DB가 다음 실행에 영향을 주지 않도록 격리한 자원을 종료한다. */
    @AfterEach
    void tearDown() {
        factory.destroy();
        jdbc.execute("SHUTDOWN");
    }

    /** 빈 체인에서 네 요청이 모두 1을 미리 읽어도 일반·null OID 모두 네 건이 충돌 없이 1~4로 커밋돼야 한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = TARGET)
    void concurrentAddsCommitDistinctVersions(String targetOid) throws Exception {
        CountDownLatch previewsRead = new CountDownLatch(WORKERS);
        ExecutorService workers = Executors.newFixedThreadPool(WORKERS);
        try {
            List<Future<Integer>> writes = new ArrayList<>();
            for (int i = 0; i < WORKERS; i++) {
                String oid = "row-" + i;
                writes.add(workers.submit(() -> inTransaction(adapter -> {
                    int preview = adapter.getNextTargetVersion(TYPE, targetOid);
                    previewsRead.countDown();
                    await(previewsRead);
                    assertEquals(1, preview);
                    return adapter.add(history(oid, TYPE, targetOid, preview)).getTargetVersion();
                })));
            }
            List<Integer> assigned = new ArrayList<>();
            for (Future<Integer> write : writes) {
                assigned.add(write.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
            List<Integer> expected = List.of(1, 2, 3, 4);
            assertEquals(expected, assigned.stream().sorted().toList());
            assertEquals(
                    expected,
                    jdbc.queryForList(
                            "SELECT target_version FROM now_share_history ORDER BY target_version", Integer.class));
        } finally {
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        }
    }

    /** 기존 이력이 있는 체인에서 같은 트랜잭션의 반복 저장은 오래된 입력 버전을 무시하고 기존 최댓값에 이어져야 한다. */
    @Test
    void consecutiveAddsUseTheCommittedMaximumAndPendingWrites() {
        jdbc.update(
                "INSERT INTO now_share_history (oid, session_id, request_id, request_seq, action_type, "
                        + "target_type, target_oid, target_version, hist_checksum) VALUES ('seed','s','seed',1,'EDIT',?,?,7,'hash')",
                TYPE,
                TARGET);
        inTransaction(adapter -> {
            assertEquals(8, adapter.add(history("a", TYPE, TARGET, 1)).getTargetVersion());
            assertEquals(9, adapter.add(history("b", TYPE, TARGET, 1)).getTargetVersion());
            return null;
        });
        assertEquals(
                List.of(7, 8, 9),
                jdbc.queryForList(
                        "SELECT target_version FROM now_share_history ORDER BY target_version", Integer.class));
    }

    /** 커밋 전 강제 실패로 취소된 행은 버전을 소비하지 않으며 다음 트랜잭션에서 같은 대상을 다시 저장할 수 있다. */
    @Test
    void rollbackReleasesChainAndDoesNotConsumeVersion() {
        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> inTransaction(adapter -> {
                    adapter.add(history("aborted", TYPE, TARGET, 1));
                    throw new IllegalStateException("abort");
                }));
        assertEquals("abort", failure.getMessage());
        int assigned = inTransaction(
                adapter -> adapter.add(history("retry", TYPE, TARGET, 1)).getTargetVersion());
        assertEquals(1, assigned);
        assertEquals(List.of("retry"), jdbc.queryForList("SELECT oid FROM now_share_history", String.class));
    }

    /** 한 체인을 같은 스레드의 외부 트랜잭션이 보유해도 유형·OID가 다른 독립 트랜잭션은 각각 1부터 시작한다. */
    @Test
    void independentChainsDoNotBlockOneAnother() {
        inTransaction(outer -> {
            outer.add(history("outer", TYPE, null, 1));
            inTransaction(inner -> {
                assertEquals(
                        1, inner.add(history("identified", TYPE, TARGET, 1)).getTargetVersion());
                assertEquals(
                        1,
                        inner.add(history("other-type", "ShareCode", null, 1)).getTargetVersion());
                assertEquals(1, inner.add(history("empty", TYPE, "", 1)).getTargetVersion());
                return null;
            });
            return null;
        });
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_history", Integer.class));
    }

    /** Spring의 같은 스레드에서 시작한 별도 트랜잭션은 외부 트랜잭션의 미커밋 버전을 재사용할 수 없다. */
    @Test
    void springTransactionRetainsOwnershipUntilCompletion() {
        JpaTransactionManager manager = new JpaTransactionManager(emf);
        TransactionTemplate outer = new TransactionTemplate(manager);
        TransactionTemplate independent = new TransactionTemplate(manager);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        EntityManager shared = SharedEntityManagerCreator.createSharedEntityManager(emf);
        ShareHistoryJPARepository jpa = new JpaRepositoryFactory(shared).getRepository(ShareHistoryJPARepository.class);
        ShareHistoryJPAdapterRepository adapter =
                new ShareHistoryJPAdapterRepository(jpa, shared, new ModelMapper(), () -> "unused");

        outer.executeWithoutResult(status -> {
            assertEquals(1, adapter.add(history("first", TYPE, TARGET, 1)).getTargetVersion());
            shared.flush();
            assertThrows(
                    CannotAcquireLockException.class,
                    () -> independent.executeWithoutResult(inner -> adapter.add(history("nested", TYPE, TARGET, 1))));
            assertEquals(2, adapter.add(history("second", TYPE, TARGET, 1)).getTargetVersion());
        });
        outer.executeWithoutResult(status -> {
            assertEquals(3, adapter.add(history("aborted", TYPE, TARGET, 1)).getTargetVersion());
            shared.flush();
            status.setRollbackOnly();
        });
        outer.executeWithoutResult(status ->
                assertEquals(3, adapter.add(history("third", TYPE, TARGET, 1)).getTargetVersion()));
        assertEquals(
                List.of(1, 2, 3),
                jdbc.queryForList(
                        "SELECT target_version FROM now_share_history ORDER BY target_version", Integer.class));
    }

    /** 이미 사용한 PK로 커밋이 실패해도 원인을 숨기지 않고 잠금을 반환해 정상 후속 저장을 허용한다. */
    @Test
    void failedCommitReleasesChainWithoutRetryingOtherConstraints() {
        inTransaction(adapter -> adapter.add(history("original", TYPE, TARGET, 1)));
        assertThrows(
                RollbackException.class,
                () -> inTransaction(adapter -> adapter.add(history("original", TYPE, TARGET, 1))));
        int version = inTransaction(
                adapter -> adapter.add(history("second", TYPE, TARGET, 1)).getTargetVersion());
        assertEquals(2, version);
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_history", Integer.class));
    }

    private <T> T inTransaction(Function<ShareHistoryJPAdapterRepository, T> work) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            try {
                ShareHistoryJPARepository jpa =
                        new JpaRepositoryFactory(em).getRepository(ShareHistoryJPARepository.class);
                T result = work.apply(new ShareHistoryJPAdapterRepository(jpa, em, new ModelMapper(), () -> "unused"));
                em.getTransaction().commit();
                return result;
            } finally {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
            }
        }
    }

    private static ShareHistory.DTO history(String oid, String type, String targetOid, int preview) {
        return ShareHistory.DTO
                .builder()
                .oid(oid)
                .sessionId("session")
                .requestId("request-" + oid)
                .requestSeq(1)
                .actionType("EDIT")
                .targetType(type)
                .targetOid(targetOid)
                .targetVersion(preview)
                .histChecksum("test-checksum")
                .build();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "동시 조회 대기 시간 초과");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
