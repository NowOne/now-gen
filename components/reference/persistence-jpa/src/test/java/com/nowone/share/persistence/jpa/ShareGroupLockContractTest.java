package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.jpa.entity.ShareGroupEntity;
import com.nowone.share.persistence.jpa.repository.ShareGroupJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

class ShareGroupLockContractTest {

    private static final int H2_LOCK_TIMEOUT_ERROR = 50200;
    private static final String PARENT_OID = "parent";
    private static final String FIRST_CHILD_OID = "first-child";
    private static final String SECOND_CHILD_OID = "second-child";
    private static final String PARENT_PATH = "/" + PARENT_OID;

    /** 실제 스키마를 전환하지 않고 Hibernate 식별자로 루트 잠금의 충돌 범위와 해제 시점을 확인한다. */
    @Test
    void rootOrderLockIsScopedToSchemaUntilTransactionCompletion() {
        // Hibernate 7의 tenantIdentifier(Object) 오버로드로 스키마 식별자를 전달한다.
        Object alpha = "alpha";
        Object beta = "beta";
        try (SessionFactory factory = new Configuration()
                        .setProperty("hibernate.connection.url", "jdbc:h2:mem:root_order_" + UUID.randomUUID())
                        .buildSessionFactory();
                Session owner = factory.withOptions().tenantIdentifier(alpha).openSession();
                Session same = factory.withOptions().tenantIdentifier(alpha).openSession();
                Session other = factory.withOptions().tenantIdentifier(beta).openSession()) {
            owner.beginTransaction();
            same.beginTransaction();
            other.beginTransaction();
            ShareTransactionLock.acquireGroupRootOrder(owner);
            // 같은 스레드에서 외부 트랜잭션을 기다리면 진행할 수 없으므로 같은 스키마만 즉시 거절한다.
            assertThrows(CannotAcquireLockException.class, () -> ShareTransactionLock.acquireGroupRootOrder(same));
            ShareTransactionLock.acquireGroupRootOrder(other);
            owner.getTransaction().commit();
            ShareTransactionLock.acquireGroupRootOrder(same);
            same.getTransaction().rollback();
            other.getTransaction().commit();
        }
    }

    /** 동일한 부모 행의 경쟁 요청은 커밋까지 차단되고 커밋 후에는 자식 재정렬이 가능하다. */
    @Test
    void rejectsCompetingParentLockUntilCommitAndAllowsSiblingReorderAfterward() {
        // 운영 DB의 동작을 가정하지 않고, 격리된 H2에서 어댑터의 행 잠금만 검증한다.
        String url = "jdbc:h2:mem:share_group_lock_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=500";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        LocalContainerEntityManagerFactoryBean factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(PersistenceManagedTypes.of(ShareGroupEntity.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));

        try {
            factoryBean.afterPropertiesSet();
            EntityManagerFactory entityManagerFactory = factoryBean.getObject();
            seedTree(entityManagerFactory);

            inTransaction(entityManagerFactory, (EntityManager lockOwner) -> {
                ShareGroup.DTO lockedParent = createAdapter(lockOwner).lockByOid(PARENT_OID);
                assertEquals(PARENT_OID, lockedParent.getOid());
                // A가 쓰기 없이 잠금을 획득한 뒤, A의 커밋 전에 별도 컨텍스트의 B를 실행한다.
                assertCompetingLockTimesOut(entityManagerFactory);
            });

            inTransaction(entityManagerFactory, (EntityManager nextOwner) -> {
                // A 커밋 후 새 트랜잭션이 같은 잠금을 얻고, 부모 이동 없이 둘째 자식을 앞으로 보낸다.
                ShareGroupJPAdapterRepository adapter = createAdapter(nextOwner);
                assertEquals(PARENT_OID, adapter.lockByOid(PARENT_OID).getOid());
                adapter.edit(ShareGroup.DTO
                        .builder()
                        .oid(SECOND_CHILD_OID)
                        .sortOrder(5L)
                        .build());
            });

            inTransaction(entityManagerFactory, ShareGroupLockContractTest::assertCommittedTree);
        } finally {
            try {
                factoryBean.destroy();
            } finally {
                new JdbcTemplate(dataSource).execute("SHUTDOWN");
            }
        }
    }

    /** 다른 트랜잭션의 부모 잠금 시도가 H2 제한 시간에 걸려야 한다. */
    private static void assertCompetingLockTimesOut(EntityManagerFactory entityManagerFactory) {
        try (EntityManager contender = entityManagerFactory.createEntityManager()) {
            EntityTransaction transaction = contender.getTransaction();
            try {
                transaction.begin();
                ShareGroupJPAdapterRepository adapter = createAdapter(contender);
                RuntimeException failure = assertThrows(RuntimeException.class, () -> adapter.lockByOid(PARENT_OID));
                // JPA 예외의 래핑은 허용하되, H2의 잠금 타임아웃만 경합의 증거로 인정한다.
                for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                    if (cause instanceof SQLException sqlException
                            && sqlException.getErrorCode() == H2_LOCK_TIMEOUT_ERROR) {
                        return;
                    }
                }
                throw new AssertionError("동일 부모에 대한 H2 잠금 타임아웃이 발생하지 않음", failure);
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }
    }

    /** 부모와 재정렬할 형제 두 건을 커밋한다. */
    private static void seedTree(EntityManagerFactory entityManagerFactory) {
        inTransaction(entityManagerFactory, (EntityManager entityManager) -> {
            ShareGroupEntity parent = newGroup(PARENT_OID, null, PARENT_PATH, 0, 1L);
            entityManager.persist(parent);
            entityManager.persist(newGroup(FIRST_CHILD_OID, PARENT_OID, PARENT_PATH + "/" + FIRST_CHILD_OID, 1, 10L));
            entityManager.persist(newGroup(SECOND_CHILD_OID, PARENT_OID, PARENT_PATH + "/" + SECOND_CHILD_OID, 1, 20L));
        });
    }

    /** 지정한 구조와 순번을 가진 테스트 그룹을 만든다. */
    private static ShareGroupEntity newGroup(String oid, String parentOid, String fullPath, int depth, long sortOrder) {
        ShareGroupEntity entity = new ShareGroupEntity();
        entity.setOid(oid);
        entity.setParentOid(parentOid);
        entity.setFullPath(fullPath);
        entity.setNodeDepth(depth);
        entity.setSortOrder(sortOrder);
        entity.setGroupType("ROLE_GROUP");
        entity.setGroupName(oid);
        return entity;
    }

    /** 커밋된 형제 순서와 부모·경로·깊이를 다시 확인한다. */
    private static void assertCommittedTree(EntityManager entityManager) {
        // 갱신에 사용한 컨텍스트를 재사용하지 않고 정렬 순서와 기존 트리 구조를 다시 조회한다.
        ShareGroupEntity parent = entityManager.find(ShareGroupEntity.class, PARENT_OID);
        assertNotNull(parent);
        assertNull(parent.getParentOid());
        assertEquals(PARENT_PATH, parent.getFullPath());
        assertEquals(0, parent.getNodeDepth());

        List<ShareGroupEntity> children = entityManager
                .createQuery(
                        "select g from ShareGroupEntity g where g.parentOid = :parentOid order by g.sortOrder",
                        ShareGroupEntity.class)
                .setParameter("parentOid", PARENT_OID)
                .getResultList();
        List<String> childOids = children.stream().map(ShareGroupEntity::getOid).toList();
        assertEquals(List.of(SECOND_CHILD_OID, FIRST_CHILD_OID), childOids);
        assertEquals(
                List.of(5L, 10L),
                children.stream().map(ShareGroupEntity::getSortOrder).toList());
        for (ShareGroupEntity child : children) {
            assertEquals(PARENT_OID, child.getParentOid());
            assertEquals(PARENT_PATH + "/" + child.getOid(), child.getFullPath());
            assertEquals(1, child.getNodeDepth());
        }
    }

    /** 현재 영속성 컨텍스트에 그룹 JPA 어댑터를 연결한다. */
    private static ShareGroupJPAdapterRepository createAdapter(EntityManager entityManager) {
        ShareGroupJPARepository shareGroupJPARepository =
                new JpaRepositoryFactory(entityManager).getRepository(ShareGroupJPARepository.class);
        // 이 경로에서 사용하지 않는 선택적 트리 쿼리 템플릿은 비워 둔다.
        return new ShareGroupJPAdapterRepository(
                shareGroupJPARepository, entityManager, new ModelMapper(), () -> "unused", "", "", "", "");
    }

    /** 독립 트랜잭션에서 작업을 실행하고 실패 시 롤백한다. */
    private static void inTransaction(EntityManagerFactory entityManagerFactory, Consumer<EntityManager> action) {
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            EntityTransaction transaction = entityManager.getTransaction();
            try {
                transaction.begin();
                action.accept(entityManager);
                transaction.commit();
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }
    }
}
