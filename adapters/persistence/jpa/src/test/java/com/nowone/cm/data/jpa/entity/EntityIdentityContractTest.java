package com.nowone.cm.data.jpa.entity;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Table;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/**
 * 공통 JPA 상위 엔티티({@link AbstractTreeEntity}, {@link AbstractSolidCacheEntity})의
 * <strong>동등성(equals)·해시(hashCode) 계약</strong>을 검증한다.
 *
 * <p>검증 축은 세 가지다.</p>
 * <ol>
 *   <li><strong>엔티티 타입 경계</strong> — 서로 다른 테이블을 쓰는 형제 타입은 ID 값이 같아도 동등하지 않아야 한다.</li>
 *   <li><strong>프록시 대칭성</strong> — JPA 지연 로딩 프록시와 실제 엔티티는 양방향으로 동등해야 한다.</li>
 *   <li><strong>ID 할당 전후 해시 안정성</strong> — ID가 할당되어도 해시가 바뀌지 않아야 해시 집합 조회가 유지된다.</li>
 * </ol>
 *
 * <p>테스트 소유 미러 엔티티는 같은 파일의 중첩 정적 클래스로 두며, 프로덕션 엔티티·의존성·빌드 설정은
 * 변경하지 않는다. 격리는 매 테스트마다 새로 만드는 인메모리 H2로 수행하고 운영·공유 DB는 사용하지 않는다.</p>
 *
 * <p>Stage 1에서 관찰한 결함(형제 타입 간 동등성, ID 할당 전후 해시 변화, 프록시와의 비대칭 동등성)을
 * 승인된 계약 단언으로 교체한 것이 이 파일의 현재 상태다.</p>
 */
class EntityIdentityContractTest {

    /** 트리 미러 A의 테이블명. */
    private static final String TREE_TABLE_A = "test_tree_mirror_a";

    /** 트리 미러 B의 테이블명. */
    private static final String TREE_TABLE_B = "test_tree_mirror_b";

    /** 캐시 미러 A의 테이블명. */
    private static final String CACHE_TABLE_A = "test_cache_mirror_a";

    /** 캐시 미러 B의 테이블명. */
    private static final String CACHE_TABLE_B = "test_cache_mirror_b";

    /** 트리 미러 A에 저장할 식별자. */
    private static final String TREE_OID = "TREE-OID-0001";

    private DriverManagerDataSource dataSource;
    private LocalContainerEntityManagerFactoryBean factoryBean;
    private EntityManagerFactory entityManagerFactory;

    /**
     * 테스트마다 새로 만드는 격리 인메모리 H2와 테스트 소유 미러 엔티티 스키마를 준비한다.
     */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:entity_identity_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(PersistenceManagedTypes.of(
                TreeMirrorEntityA.class.getName(),
                TreeMirrorEntityB.class.getName(),
                CacheMirrorEntityA.class.getName(),
                CacheMirrorEntityB.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factoryBean.afterPropertiesSet();
        entityManagerFactory = factoryBean.getObject();
    }

    /** 테스트가 끝나면 세션 팩토리를 정리한다. */
    @AfterEach
    void tearDown() {
        if (factoryBean != null) {
            factoryBean.destroy();
        }
    }

    /**
     * 형제 트리 미러(서로 다른 테이블)는 같은 {@code oid}를 가져도 동등하지 않다.
     *
     * <p>{@code oid}는 테이블별로만 유일하므로 값이 겹칠 수 있다. 이 계약이 없으면 두 테이블의 행이
     * 해시 집합에서 하나로 취급된다.</p>
     */
    @Test
    void treeSiblingEntitiesWithSameOidAreNotEqual() {
        TreeMirrorEntityA first = new TreeMirrorEntityA();
        first.setOid(TREE_OID);
        TreeMirrorEntityB second = new TreeMirrorEntityB();
        second.setOid(TREE_OID);

        assertThat(first).isNotEqualTo(second);
    }

    /**
     * 형제 트리 미러 두 개는 같은 해시 집합에 함께 담을 수 있다.
     */
    @Test
    void treeSiblingEntitiesWithSameOidCoexistInHashSet() {
        TreeMirrorEntityA first = new TreeMirrorEntityA();
        first.setOid(TREE_OID);
        TreeMirrorEntityB second = new TreeMirrorEntityB();
        second.setOid(TREE_OID);

        Set<AbstractTreeEntity> entities = new HashSet<>();
        entities.add(first);
        entities.add(second);

        assertThat(entities).hasSize(2);
        assertThat(entities.contains(first)).isTrue();
        assertThat(entities.contains(second)).isTrue();
    }

    /**
     * 같은 타입이고 {@code oid}가 같은 트리 미러 두 개는 동등하다.
     */
    @Test
    void treeEntitiesOfSameTypeWithSameOidAreEqual() {
        TreeMirrorEntityA first = new TreeMirrorEntityA();
        first.setOid(TREE_OID);
        TreeMirrorEntityA second = new TreeMirrorEntityA();
        second.setOid(TREE_OID);

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    /**
     * 형제 캐시 미러(서로 다른 테이블)는 같은 {@code cache_id}를 가져도 동등하지 않다.
     */
    @Test
    void cacheSiblingEntitiesWithSameCacheIdAreNotEqual() {
        CacheMirrorEntityA first = new CacheMirrorEntityA();
        first.setCacheId(cacheId(1L));
        CacheMirrorEntityB second = new CacheMirrorEntityB();
        second.setCacheId(cacheId(1L));

        assertThat(first).isNotEqualTo(second);
    }

    /**
     * 같은 타입이고 {@code cache_id}가 같은 캐시 미러 두 개는 동등하다.
     */
    @Test
    void cacheEntitiesOfSameTypeWithSameCacheIdAreEqual() {
        CacheMirrorEntityA first = new CacheMirrorEntityA();
        first.setCacheId(cacheId(1L));
        CacheMirrorEntityA second = new CacheMirrorEntityA();
        second.setCacheId(cacheId(1L));

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    /**
     * 트리 엔티티의 해시는 {@code oid} 할당 전후에 같다.
     */
    @Test
    void treeHashCodeIsStableAcrossOidAssignment() {
        TreeMirrorEntityA entity = new TreeMirrorEntityA();
        int hashBeforeAssignment = entity.hashCode();

        entity.setOid(TREE_OID);

        assertThat(entity.hashCode()).isEqualTo(hashBeforeAssignment);
    }

    /**
     * 캐시 엔티티의 해시는 {@code cache_id} 할당 전후에 같다.
     */
    @Test
    void cacheHashCodeIsStableAcrossCacheIdAssignment() {
        CacheMirrorEntityA entity = new CacheMirrorEntityA();
        int hashBeforeAssignment = entity.hashCode();

        entity.setCacheId(cacheId(2L));

        assertThat(entity.hashCode()).isEqualTo(hashBeforeAssignment);
    }

    /**
     * 해시 집합에 담은 뒤 ID를 배정받아도 조회가 유지된다.
     */
    @Test
    void hashSetLookupSurvivesIdAssignment() {
        TreeMirrorEntityA entity = new TreeMirrorEntityA();
        Set<TreeMirrorEntityA> entities = new HashSet<>();
        entities.add(entity);

        entity.setOid(TREE_OID);

        assertThat(entities.contains(entity)).isTrue();
    }

    /**
     * ID가 아직 할당되지 않은 두 엔티티는 동등하지 않다.
     */
    @Test
    void entitiesWithoutIdAreNotEqual() {
        TreeMirrorEntityA first = new TreeMirrorEntityA();
        TreeMirrorEntityB second = new TreeMirrorEntityB();

        assertThat(first).isNotEqualTo(second);

        CacheMirrorEntityA cacheFirst = new CacheMirrorEntityA();
        CacheMirrorEntityB cacheSecond = new CacheMirrorEntityB();

        assertThat(cacheFirst).isNotEqualTo(cacheSecond);
    }

    /**
     * 프록시와 실제 엔티티는 양방향으로 동등하다.
     *
     * <p>Hibernate은 프록시 {@code equals}를 대상 엔티티로 위임하므로 {@code proxy.equals(entity)}는 참이다.
     * {@code entity.equals(proxy)}도 참이어야 프록시 대칭성이 성립한다.</p>
     */
    @Test
    void proxyAndEntityAreMutuallyEqual() {
        persistTreeMirror(TREE_OID);

        EntityManager proxyManager = entityManagerFactory.createEntityManager();
        proxyManager.getTransaction().begin();
        TreeMirrorEntityA proxy = proxyManager.getReference(TreeMirrorEntityA.class, TREE_OID);

        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        TreeMirrorEntityA loaded = entityManager.find(TreeMirrorEntityA.class, TREE_OID);

        assertThat(loaded).isNotNull();
        assertThat(proxy.equals(loaded)).isTrue();
        assertThat(loaded.equals(proxy)).isTrue();

        proxyManager.getTransaction().rollback();
        proxyManager.close();
        entityManager.getTransaction().rollback();
        entityManager.close();
    }

    /**
     * 프록시와 실제 엔티티의 해시는 같다.
     */
    @Test
    void proxyHashCodeMatchesEntityHashCode() {
        persistTreeMirror(TREE_OID);

        EntityManager proxyManager = entityManagerFactory.createEntityManager();
        proxyManager.getTransaction().begin();
        TreeMirrorEntityA proxy = proxyManager.getReference(TreeMirrorEntityA.class, TREE_OID);

        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        TreeMirrorEntityA loaded = entityManager.find(TreeMirrorEntityA.class, TREE_OID);

        assertThat(loaded).isNotNull();
        assertThat(proxy.hashCode()).isEqualTo(loaded.hashCode());

        proxyManager.getTransaction().rollback();
        proxyManager.close();
        entityManager.getTransaction().rollback();
        entityManager.close();
    }

    /**
     * Hibernate 프록시는 엔티티 클래스의 직접 서브클래스이며, 타입 판별은 프록시를 초기화하지 않는다.
     */
    @Test
    void hibernateProxyIsDirectSubclassOfEntityAndTypeInspectionDoesNotInitialize() {
        persistTreeMirror(TREE_OID);

        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        TreeMirrorEntityA proxy = entityManager.getReference(TreeMirrorEntityA.class, TREE_OID);

        assertThat(proxy.getClass()).isNotEqualTo(TreeMirrorEntityA.class);
        assertThat(proxy.getClass().getSuperclass()).isEqualTo(TreeMirrorEntityA.class);
        assertThat(proxy.getClass().getSuperclass().getSuperclass()).isEqualTo(AbstractTreeEntity.class);
        assertThat(Hibernate.isInitialized(proxy)).isFalse();

        entityManager.getTransaction().rollback();
        entityManager.close();
    }

    /**
     * 미초기화 프록시의 식별자 getter는 프록시를 초기화하지 않고 식별자를 반환한다.
     */
    @Test
    void identifierGetterOnUninitializedProxyDoesNotInitialize() {
        persistTreeMirror(TREE_OID);

        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        TreeMirrorEntityA proxy = entityManager.getReference(TreeMirrorEntityA.class, TREE_OID);

        assertThat(Hibernate.isInitialized(proxy)).isFalse();

        String oidThroughGetter = proxy.getOid();

        assertThat(oidThroughGetter).isEqualTo(TREE_OID);
        assertThat(Hibernate.isInitialized(proxy)).isFalse();

        entityManager.getTransaction().rollback();
        entityManager.close();
    }

    /**
     * 미러 트리 엔티티를 H2에 저장한다.
     *
     * @param oid 저장할 식별자
     */
    private void persistTreeMirror(String oid) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        TreeMirrorEntityA entity = new TreeMirrorEntityA();
        entity.setOid(oid);
        entityManager.persist(entity);
        entityManager.getTransaction().commit();
        entityManager.close();
    }

    /**
     * 16바이트 식별자 바이트 배열을 만든다.
     *
     * @param value 식별자 값
     * @return 16바이트 배열
     */
    private static byte[] cacheId(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.putLong(value);
        return buffer.array();
    }

    /**
     * 트리 상위 엔티티의 테스트 소유 미러. {@code test_tree_mirror_a} 테이블을 사용한다.
     */
    @Entity(name = "TreeMirrorEntityA")
    @Table(name = TREE_TABLE_A)
    public static class TreeMirrorEntityA extends AbstractTreeEntity {

        private static final long serialVersionUID = 1L;

        /** JPA가 요구하는 기본 생성자. */
        protected TreeMirrorEntityA() {}
    }

    /**
     * 트리 상위 엔티티의 형제 미러. {@code test_tree_mirror_b} 테이블을 사용한다.
     */
    @Entity(name = "TreeMirrorEntityB")
    @Table(name = TREE_TABLE_B)
    public static class TreeMirrorEntityB extends AbstractTreeEntity {

        private static final long serialVersionUID = 1L;

        /** JPA가 요구하는 기본 생성자. */
        protected TreeMirrorEntityB() {}
    }

    /**
     * 캐시 상위 엔티티의 테스트 소유 미러. {@code test_cache_mirror_a} 테이블을 사용한다.
     */
    @Entity(name = "CacheMirrorEntityA")
    @Table(name = CACHE_TABLE_A)
    public static class CacheMirrorEntityA extends AbstractSolidCacheEntity {

        private static final long serialVersionUID = 1L;

        /** JPA가 요구하는 기본 생성자. */
        protected CacheMirrorEntityA() {}
    }

    /**
     * 캐시 상위 엔티티의 형제 미러. {@code test_cache_mirror_b} 테이블을 사용한다.
     */
    @Entity(name = "CacheMirrorEntityB")
    @Table(name = CACHE_TABLE_B)
    public static class CacheMirrorEntityB extends AbstractSolidCacheEntity {

        private static final long serialVersionUID = 1L;

        /** JPA가 요구하는 기본 생성자. */
        protected CacheMirrorEntityB() {}
    }
}
