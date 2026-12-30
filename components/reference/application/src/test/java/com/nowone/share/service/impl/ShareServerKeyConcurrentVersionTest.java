package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.persistence.jpa.ShareServerKeyJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareServerKeyEntity;
import com.nowone.share.persistence.jpa.repository.ShareServerKeyJPARepository;
import jakarta.persistence.EntityManager;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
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

/** 키 생성과 변환만 대체하고 실제 서비스와 JPA 저장소를 독립된 Spring 트랜잭션에서 실행한다. */
class ShareServerKeyConcurrentVersionTest {
    private static final int WORKERS = 4;
    private static final int TIMEOUT_SECONDS = 30;
    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    private JdbcTemplate jdbc;
    private TransactionTemplate transaction;
    private DefaultShareServerKeyService service;

    /** 격리 H2에 DBML의 유형별 버전 유일 키를 적용해 중복 채번을 커밋 단계에서도 검출한다. */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:server_key_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(ShareServerKeyEntity.class.getName()));
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factory.afterPropertiesSet();
        jdbc.execute(
                "ALTER TABLE now_share_server_key ADD CONSTRAINT uk_share_server_key_version UNIQUE (key_type, key_version)");

        transaction = new TransactionTemplate(new JpaTransactionManager(factory.getObject()));
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory.getObject());
        ShareServerKeyJPARepository jpa = new JpaRepositoryFactory(em).getRepository(ShareServerKeyJPARepository.class);
        ShareServerKeyJPAdapterRepository repository = new ShareServerKeyJPAdapterRepository(
                jpa, em, new ModelMapper(), () -> UUID.randomUUID().toString());
        CryptoService crypto = mock(CryptoService.class);
        KeyPairCryptor cryptor = mock(KeyPairCryptor.class);
        KeyPair pair = new KeyPair(mock(PublicKey.class), mock(PrivateKey.class));
        when(crypto.generateKeyPair()).thenReturn(pair);
        when(cryptor.toStr(pair.getPublic())).thenReturn("test-public");
        when(cryptor.toStr(pair.getPrivate())).thenReturn("test-private");
        service = new DefaultShareServerKeyService(() -> UUID.randomUUID().toString(), repository, crypto, cryptor);
    }

    /** 테스트별로 생성한 영속성 팩토리와 인메모리 DB를 닫는다. */
    @AfterEach
    void tearDown() {
        factory.destroy();
        jdbc.execute("SHUTDOWN");
    }

    /** 첫 발급과 기존 7번 이후 발급 모두 네 트랜잭션이 동시에 시작해도 저장 결과와 반환 버전이 일치한다. */
    @ParameterizedTest
    @ValueSource(ints = {0, 7})
    void simultaneousIssuesCommitDistinctVersions(int previous) throws Exception {
        if (previous > 0) {
            seed(previous);
        }
        CountDownLatch ready = new CountDownLatch(WORKERS);
        ExecutorService workers = Executors.newFixedThreadPool(WORKERS);
        try {
            List<Future<Integer>> writes = new ArrayList<>();
            for (int i = 0; i < WORKERS; i++) {
                writes.add(workers.submit(() -> transaction.execute(status -> {
                    ready.countDown();
                    await(ready);
                    return issue("SIGN");
                })));
            }
            List<Integer> versions = new ArrayList<>();
            for (Future<Integer> write : writes) {
                versions.add(write.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
            List<Integer> expected = List.of(previous + 1, previous + 2, previous + 3, previous + 4);
            assertEquals(expected, versions.stream().sorted().toList());
            assertEquals(
                    expected,
                    jdbc.queryForList(
                            "SELECT key_version FROM now_share_server_key WHERE key_type = 'SIGN' AND oid <> 'seed' ORDER BY key_version",
                            Integer.class));
        } finally {
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        }
    }

    /** 외부 트랜잭션의 채번 권한은 커밋까지 유지되며 다른 유형은 독립적이고 같은 트랜잭션에서는 연속 발급할 수 있다. */
    @Test
    void retainsOwnershipUntilCommitAndSeparatesTypes() {
        transaction.executeWithoutResult(outer -> {
            assertEquals(1, issue("SIGN"));
            transaction.executeWithoutResult(inner -> assertEquals(1, issue("ENCRYPT")));
            assertThrows(
                    CannotAcquireLockException.class, () -> transaction.executeWithoutResult(inner -> issue("SIGN")));
            assertEquals(2, issue("SIGN"));
        });
        transaction.executeWithoutResult(status -> assertEquals(3, issue("SIGN")));
        transaction.executeWithoutResult(status -> assertEquals(2, issue("ENCRYPT")));
    }

    /** 취소된 첫 발급은 다음 트랜잭션을 막지 않고 버전 1도 소비하지 않는다. */
    @Test
    void rollbackReleasesVersion() {
        transaction.executeWithoutResult(status -> {
            assertEquals(1, issue("SIGN"));
            status.setRollbackOnly();
        });
        transaction.executeWithoutResult(status -> assertEquals(1, issue("SIGN")));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_server_key", Integer.class));
    }

    /** 이전 버전이 null인 레거시 행은 최대 버전에 포함하지 않아 첫 유효 버전을 1로 부여한다. */
    @Test
    void ignoresMissingLegacyVersion() {
        seed(null);
        transaction.executeWithoutResult(status -> assertEquals(1, issue("SIGN")));
    }

    /** 최대 정수 버전에 도달하면 음수로 순환하지 않고 새 행을 저장하기 전에 중단한다. */
    @Test
    void rejectsVersionOverflow() {
        seed(Integer.MAX_VALUE);
        assertThrows(ArithmeticException.class, () -> transaction.executeWithoutResult(status -> issue("SIGN")));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_server_key", Integer.class));
    }

    /** 외부 입력 버전은 무시하며 활성화되지 않은 상태로 신규 발급한다. */
    private int issue(String type) {
        ShareServerKey.DTO issued = service.add(
                ShareServerKey.DTO.builder().keyType(type).keyVersion(99).build());
        assertEquals(CmConst.ItemStatus.DISABLED, issued.getItemStatus());
        return issued.getKeyVersion();
    }

    /** 기존 유형별 최대 버전이 정해진 상태를 만든다. */
    private void seed(Integer version) {
        jdbc.update(
                "INSERT INTO now_share_server_key (oid, key_type, key_version, public_key, private_key, item_status) "
                        + "VALUES ('seed', 'SIGN', ?, 'test-public', 'test-private', 'DISABLED')",
                version);
    }

    /** 네 트랜잭션의 시작을 맞추고 실패한 실행에서는 대기 시간을 제한한다. */
    private static void await(CountDownLatch ready) {
        try {
            assertTrue(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
