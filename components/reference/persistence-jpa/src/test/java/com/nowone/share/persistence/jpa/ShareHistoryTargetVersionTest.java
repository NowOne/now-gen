package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/** 이력 채번 계약을 실제 JPA 어댑터와 JPQL을 통해 검증한다. */
class ShareHistoryTargetVersionTest {

    private static final String TARGET_TYPE = "ShareConfig";
    private static final String OTHER_TARGET_TYPE = "ShareCode";
    private static final String TARGET_OID = "oid-1";

    private LocalContainerEntityManagerFactoryBean entityManagerFactoryBean;
    private EntityManager entityManager;
    private ShareHistoryJPAdapterRepository shareHistoryJPAdapterRepository;

    @BeforeEach
    void setUp() {
        // 애플리케이션 설정을 읽지 않고 케이스마다 새 H2 인메모리 DB의 기본 스키마에 이력 엔티티만 매핑한다.
        String url = "jdbc:h2:mem:share_history_version_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        entityManagerFactoryBean = new LocalContainerEntityManagerFactoryBean();
        entityManagerFactoryBean.setDataSource(dataSource);
        entityManagerFactoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        entityManagerFactoryBean.setManagedTypes(PersistenceManagedTypes.of(ShareHistoryEntity.class.getName()));
        entityManagerFactoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        entityManagerFactoryBean.afterPropertiesSet();
        EntityManagerFactory entityManagerFactory = entityManagerFactoryBean.getObject();
        entityManager = entityManagerFactory.createEntityManager();

        // 조회는 저장소를 직접 호출하지 않고 Spring Data가 생성한 저장소 프록시를 주입한 실제 어댑터를 거친다.
        JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);
        ShareHistoryJPARepository shareHistoryJPARepository =
                repositoryFactory.getRepository(ShareHistoryJPARepository.class);
        IdGenerator idGenerator = () -> "unused-history-id";
        shareHistoryJPAdapterRepository = new ShareHistoryJPAdapterRepository(
                shareHistoryJPARepository, entityManager, new ModelMapper(), idGenerator);
        entityManager.getTransaction().begin();
    }

    @AfterEach
    void tearDown() {
        try {
            if (entityManager != null) {
                try {
                    if (entityManager.getTransaction().isActive()) {
                        entityManager.getTransaction().rollback();
                    }
                } finally {
                    entityManager.close();
                }
            }
        } finally {
            if (entityManagerFactoryBean != null) {
                entityManagerFactoryBean.destroy();
            }
        }
    }

    @Test
    void incrementsVersionForNullTargetOid() {
        // 이력이 없으면 1부터 시작하고, 같은 유형의 더 높은 식별자 버전은 null 체인에 섞이지 않아야 한다.
        assertEquals(1, shareHistoryJPAdapterRepository.getNextTargetVersion(TARGET_TYPE, null));
        persistHistory("history-null-1", TARGET_TYPE, null, 1);
        persistHistory("history-identified-9", TARGET_TYPE, TARGET_OID, 9);
        flushHistory();

        Integer nextVersion = shareHistoryJPAdapterRepository.getNextTargetVersion(TARGET_TYPE, null);
        assertEquals(2, nextVersion);

        // 한 차례만 2를 반환하는 것이 아니라, 새 이력을 반영하면 3까지 이어지는지 확인한다.
        persistHistory("history-null-2", TARGET_TYPE, null, nextVersion);
        flushHistory();
        assertEquals(3, shareHistoryJPAdapterRepository.getNextTargetVersion(TARGET_TYPE, null));
    }

    @Test
    void preservesVersionForIdentifiedTarget() {
        // 버전 순서와 다른 순서로 저장하고, 같은 유형의 더 높은 null 버전은 집계에서 제외되는지 확인한다.
        persistHistory("history-identified-1", TARGET_TYPE, TARGET_OID, 1);
        persistHistory("history-identified-3", TARGET_TYPE, TARGET_OID, 3);
        persistHistory("history-identified-2", TARGET_TYPE, TARGET_OID, 2);
        persistHistory("history-null-9", TARGET_TYPE, null, 9);
        flushHistory();

        assertEquals(4, shareHistoryJPAdapterRepository.getNextTargetVersion(TARGET_TYPE, TARGET_OID));
    }

    @Test
    void separatesVersionChainsByTargetType() {
        // 다른 유형에만 null 이력이 있으면 조회 대상 유형의 null 체인은 여전히 비어 있다.
        persistHistory("history-null-7", TARGET_TYPE, null, 7);
        // 같은 식별자라도 두 유형의 최대 버전을 다르게 저장해 유형별 집계를 구별한다.
        persistHistory("history-identified-3", TARGET_TYPE, TARGET_OID, 3);
        persistHistory("other-history-identified-1", OTHER_TARGET_TYPE, TARGET_OID, 1);
        flushHistory();

        assertEquals(1, shareHistoryJPAdapterRepository.getNextTargetVersion(OTHER_TARGET_TYPE, null));
        assertEquals(4, shareHistoryJPAdapterRepository.getNextTargetVersion(TARGET_TYPE, TARGET_OID));
        assertEquals(2, shareHistoryJPAdapterRepository.getNextTargetVersion(OTHER_TARGET_TYPE, TARGET_OID));
    }

    /** 엔티티와 DBML의 필수 컬럼을 채우고, 대상 종류·식별자·버전을 지정한 이력 행을 저장한다. */
    private void persistHistory(String oid, String targetType, String targetOid, int targetVersion) {
        ShareHistoryEntity history = new ShareHistoryEntity();
        history.setOid(oid);
        history.setSessionId("history-test-session");
        history.setRequestId("request-" + oid);
        history.setRequestSeq(1);
        history.setClientOid("history-test-client");
        history.setActorUserOid("history-test-actor");
        history.setActionType("ADD");
        history.setTargetType(targetType);
        history.setTargetOid(targetOid);
        history.setTargetVersion(targetVersion);
        history.setHistChecksum("history-test-checksum");
        history.setInsertUser("history-test-actor");
        entityManager.persist(history);
    }

    /** 채번 전에 INSERT를 DB에 반영하고 영속성 컨텍스트를 비워 저장된 행을 기준으로 조회하게 한다. */
    private void flushHistory() {
        entityManager.flush();
        entityManager.clear();
    }
}
