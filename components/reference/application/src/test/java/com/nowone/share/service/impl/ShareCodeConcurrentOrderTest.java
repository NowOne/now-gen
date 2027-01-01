package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.persistence.jpa.ShareCodeJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareCodeEntity;
import com.nowone.share.persistence.jpa.repository.ShareCodeJPARepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

/** 실제 서비스와 JPA를 사용해 공통 코드 등록 시 반환한 순번과 커밋된 순번을 비교한다. */
class ShareCodeConcurrentOrderTest {
    private static final int WORKERS = 4;
    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    private JdbcTemplate jdbc;
    private TransactionTemplate tx;
    private DefaultShareCodeService service;

    /** 테스트마다 별도 H2 테이블을 만들고 각 요청이 독립 트랜잭션을 사용하도록 구성한다. */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:code_order_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(ShareCodeEntity.class.getName()));
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factory.afterPropertiesSet();
        tx = new TransactionTemplate(new JpaTransactionManager(factory.getObject()));
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory.getObject());
        ShareCodeJPARepository jpa = new JpaRepositoryFactory(em).getRepository(ShareCodeJPARepository.class);
        ShareCodeJPAdapterRepository repository = new ShareCodeJPAdapterRepository(
                jpa, em, new ModelMapper(), () -> UUID.randomUUID().toString());
        service =
                new DefaultShareCodeService(() -> UUID.randomUUID().toString(), repository, mock(EventPublisher.class));
    }

    /** 테스트 종료 시 영속성 팩토리와 인메모리 DB를 함께 해제한다. */
    @AfterEach
    void tearDown() {
        factory.destroy();
        jdbc.execute("SHUTDOWN");
    }

    /** 잠긴 코드의 이름과 비고를 버전 없이 함께 덮으려 하면 원래 이름이 유지된다. */
    @Test
    void preservesOriginalOnUntrustedEdit() {
        ShareCode.DTO saved = fixture();
        CmException error = assertThrows(
                CmException.class,
                () -> tx.execute(status -> service.edit(ShareCode.DTO
                        .builder()
                        .oid(saved.getOid())
                        .codeName("old")
                        .clearCodeNote(true)
                        .build())));
        assertEquals("UPDATE_CONFLICT", error.getErrorId());
        ShareCode.DTO current = tx.execute(status -> service.get(saved.getOid()));
        assertEquals(saved.getCodeName(), current.getCodeName());
        assertEquals(saved.getCodeNote(), current.getCodeNote());
        assertEquals(saved.getUpdateTime(), current.getUpdateTime());
    }

    /** 첫 등록과 기존 7번 이후의 동시 등록 모두 네 요청이 서로 다른 연속 순번을 받아야 한다. */
    @ParameterizedTest(name = "concurrentAddsReturnAndPersistDistinctOrders({index})")
    @ValueSource(longs = {0L, 7L})
    void concurrentAddsReturnAndPersistDistinctOrders(long previous) throws Exception {
        if (previous > 0) {
            tx.executeWithoutResult(status -> add("A", previous));
        }
        CountDownLatch ready = new CountDownLatch(WORKERS);
        List<Long> orders = new ArrayList<>();
        try (ExecutorService workers = Executors.newFixedThreadPool(WORKERS)) {
            List<Future<Long>> writes = new ArrayList<>();
            for (int i = 0; i < WORKERS; i++) {
                writes.add(workers.submit(() -> tx.execute(status -> {
                    ready.countDown();
                    try {
                        assertTrue(ready.await(15, TimeUnit.SECONDS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(e);
                    }
                    return add("A", null);
                })));
            }
            for (Future<Long> write : writes) {
                orders.add(write.get(30, TimeUnit.SECONDS));
            }
        }
        List<Long> expected = List.of(previous + 1, previous + 2, previous + 3, previous + 4);
        assertEquals(expected, orders.stream().sorted().toList());
        assertEquals(
                expected,
                jdbc.queryForList(
                        "SELECT sort_order FROM now_share_code WHERE code_type = 'A' AND sort_order > ? ORDER BY sort_order",
                        Long.class,
                        previous));
    }

    /** 같은 유형의 외부 등록은 커밋까지 보호하고 다른 유형은 독립적으로 첫 순번을 사용한다. */
    @Test
    void holdsTypeThroughCommitAndPreservesExplicitOrder() {
        tx.executeWithoutResult(outer -> {
            assertEquals(8L, add("A", 8L));
            tx.executeWithoutResult(inner -> assertEquals(1L, add("B", null)));
            assertThrows(CannotAcquireLockException.class, () -> tx.executeWithoutResult(inner -> add("A", null)));
            assertEquals(9L, add("A", 0L));
            assertEquals(10L, add("A", -1L));
        });
        tx.executeWithoutResult(status -> assertEquals(11L, add("A", null)));
    }

    /** 취소한 첫 등록의 잠금과 순번을 다음 요청에서 다시 사용할 수 있어야 한다. */
    @Test
    void rollbackReleasesOrder() {
        tx.executeWithoutResult(status -> {
            assertEquals(1L, add("A", null));
            status.setRollbackOnly();
        });
        tx.executeWithoutResult(status -> assertEquals(1L, add("A", null)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_code", Integer.class));
    }

    /** 기존 행의 순번이 비어 있거나 음수만 있어도 자동 순번은 1부터 시작한다. */
    @Test
    void startsAtOneForMissingOrNegativeLegacyOrders() {
        jdbc.update("INSERT INTO now_share_code (oid, code_type, code, code_name, sort_order, item_status) "
                + "VALUES ('missing', 'A', 'missing', 'missing', NULL, 'ENABLED'), "
                + "('negative', 'B', 'negative', 'negative', -2, 'ENABLED')");
        tx.executeWithoutResult(status -> {
            assertEquals(1L, add("A", null));
            assertEquals(1L, add("B", null));
        });
    }

    /** 최대 순번을 초과하면 음수로 되돌아가지 않고 새 행을 저장하기 전에 중단한다. */
    @Test
    void rejectsOrderOverflow() {
        tx.executeWithoutResult(status -> add("A", Long.MAX_VALUE));
        assertThrows(ArithmeticException.class, () -> tx.executeWithoutResult(status -> add("A", null)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_code", Integer.class));
    }

    private ShareCode.DTO fixture() {
        return tx.execute(status -> service.add(ShareCode.DTO
                .builder()
                .codeType("TYPE")
                .code(" A ")
                .codeName(" 표시명 ")
                .codeNote("설명")
                .sortOrder(7L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build()));
    }

    /** 빈 문자열은 이전값을 유지하고 명시한 변경만 저장한다. */
    @Test
    void preservesBlankFieldsAndChecksLength() {
        ShareCode.DTO code = fixture();
        assertEquals("A", code.getCode());
        assertEquals("표시명", code.getCodeName());
        tx.executeWithoutResult(status -> service.edit(ShareCode.Input.builder()
                .oid(code.getOid())
                .updateTime(code.getUpdateTime())
                .codeNote("")
                .codeName(" ")
                .build()
                .toDTO()));
        ShareCode.DTO saved = tx.execute(status -> service.get(code.getOid()));
        assertEquals("표시명", saved.getCodeName());
        assertEquals("설명", saved.getCodeNote());
        for (ShareCode.DTO invalid : List.of(
                code.toBuilder().codeType("x".repeat(21)).build(),
                code.toBuilder().code("x".repeat(201)).build(),
                code.toBuilder().codeName("x".repeat(201)).build(),
                code.toBuilder().codeNote("x".repeat(2001)).build())) {
            CmException error = assertThrows(
                    CmException.class,
                    () -> tx.executeWithoutResult(status -> service.edit(invalid.toBuilder()
                            .updateTime(saved.getUpdateTime())
                            .build())));
            assertEquals("DATA_VALIDATE_ERROR", error.getErrorId());
        }
    }

    /** 두 사용자가 본 버전이 같을 때 나중 저장은 충돌이며 첫 결과를 유지한다. */
    @Test
    void rejectsStaleVersionAndDoesNotOverwrite() {
        ShareCode.DTO code = fixture();
        ShareCode.DTO edited = tx.execute(
                status -> service.edit(code.toBuilder().codeName("첫 저장").build()));
        assertTrue(edited.getUpdateTime() > code.getUpdateTime());
        CmException error = assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status ->
                        service.edit(code.toBuilder().codeName("늦은 저장").build())));
        assertEquals(409, error.getStatusCode());
        assertEquals("UPDATE_CONFLICT", error.getErrorId());
        assertEquals(edited.getUpdateTime().toString(), error.getData("currentUpdateTime"));
        assertEquals("첫 저장", tx.execute(status -> service.get(code.getOid())).getCodeName());
    }

    /** 설정·제거·기본값 복귀를 구분하고 상충하는 명령은 거부한다. */
    @Test
    void appliesClearAndDefaultOnlyToAllowedFields() {
        ShareCode.DTO code = fixture();
        ShareCode.Input patch = ShareCode.Input.builder().oid(code.getOid()).build();
        tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                .updateTime(code.getUpdateTime())
                .codeNote("교체")
                .sortOrder(2L)
                .build()
                .toDTO()));
        ShareCode.DTO set = tx.execute(status -> service.get(code.getOid()));
        assertEquals("교체", set.getCodeNote());
        assertEquals(2L, set.getSortOrder());
        assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                        .updateTime(set.getUpdateTime())
                        .codeNote("상충")
                        .clearCodeNote(true)
                        .build()
                        .toDTO())));
        assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                        .updateTime(set.getUpdateTime())
                        .sortOrder(9L)
                        .defaultSortOrder(true)
                        .build()
                        .toDTO())));
        tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                .updateTime(set.getUpdateTime())
                .clearCodeNote(true)
                .defaultSortOrder(true)
                .build()
                .toDTO()));
        ShareCode.DTO reset = tx.execute(status -> service.get(code.getOid()));
        org.junit.jupiter.api.Assertions.assertNull(reset.getCodeNote());
        assertEquals(0L, reset.getSortOrder());
        assertEquals("표시명", reset.getCodeName());
    }

    /** 코드 값은 서로 다르게 만들어 순번 경합만 검증한다. */
    private long add(String type, Long order) {
        String code = UUID.randomUUID().toString().substring(0, 12);
        return service.add(ShareCode.DTO
                        .builder()
                        .codeType(type)
                        .code(code)
                        .codeName(code)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .sortOrder(order)
                        .build())
                .getSortOrder();
    }
}
