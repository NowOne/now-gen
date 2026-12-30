package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareDbCacheJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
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

/**
 * 실제 {@link ShareDbCacheEntity} 매핑을 격리 인메모리 H2로 검증하는 그룹 조회 계약 테스트.
 *
 * <p>검증 축은 세 가지다.</p>
 * <ol>
 *   <li>검색 컬럼명이 엔티티의 실제 속성명과 일치하는가 — {@code cacheGroup}이 실제 속성이다.</li>
 *   <li>그룹 조회가 해당 그룹 행만 반환하는가 — 다른 그룹 행이 섞이지 않는가.</li>
 *   <li>그룹 태그가 원본 그룹 식별자로 저장되고, 그룹 기준 삭제가 그 태그만 지우는가.</li>
 * </ol>
 *
 * <p>운영·공유 DB와 운영 DDL은 사용하지 않는다. Spring 컨텍스트 전체를 만들지 않고
 * {@code LocalContainerEntityManagerFactoryBean} + {@code create-drop} 으로 격리 스키마만 만든다.</p>
 */
class ShareDbCacheGroupQueryTest {

    /** 그룹 {@code abc} 의 캐시 키. */
    private static final String KEY_ABC = "abc:x";

    /** 그룹 {@code abcd} 의 캐시 키. */
    private static final String KEY_ABCD = "abcd:y";

    /**
     * 어댑터 생성자에 필요한 upsert 쿼리 템플릿.
     *
     * <p>운영 쿼리({@code db.query.common.xml}의 {@code query.solid.cache.upsert})와 같은
     * {@code [solid_cache_name]} 치환 규칙을 사용한다. 이 테스트는 그룹 조회만 다루므로
     * **실행되지 않는다.**</p>
     */
    private static final String UPSERT_QUERY_TEMPLATE =
            "MERGE INTO [solid_cache_name] AS target USING (VALUES (CAST(:cacheId AS BINARY(16)))) AS source "
                    + "(cache_id) ON target.cache_id = source.cache_id";

    private DriverManagerDataSource dataSource;
    private LocalContainerEntityManagerFactoryBean factoryBean;
    private EntityManagerFactory entityManagerFactory;
    private EntityManager entityManager;
    private ShareDbCacheJPAdapterRepository adapter;

    /**
     * 테스트마다 새로 만드는 격리 인메모리 H2와 실제 {@link ShareDbCacheEntity} 스키마를 준비한다.
     */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:share_db_cache_group_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(PersistenceManagedTypes.of(ShareDbCacheEntity.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factoryBean.afterPropertiesSet();
        entityManagerFactory = factoryBean.getObject();

        entityManager = entityManagerFactory.createEntityManager();

        JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);
        ShareDbCacheJPARepository jpaRepository = repositoryFactory.getRepository(ShareDbCacheJPARepository.class);
        IdGenerator idGenerator = () -> "test-id";
        adapter = new ShareDbCacheJPAdapterRepository(
                jpaRepository, entityManager, new ModelMapper(), idGenerator, UPSERT_QUERY_TEMPLATE);
    }

    /** 테스트가 끝나면 세션 팩토리를 정리한다. */
    @AfterEach
    void tearDown() {
        if (factoryBean != null) {
            factoryBean.destroy();
        }
    }

    /**
     * 접두사가 비슷한 다른 그룹의 행은 섞이지 않는다.
     *
     * <p>그룹 {@code abc} 조회에 그룹 {@code abcd} 의 행이 들어오지 않아야 한다.</p>
     */
    @Test
    void groupQueryDoesNotLeakPrefixSimilarGroup() {
        persistCache(KEY_ABC, "abc");
        persistCache(KEY_ABCD, "abcd");

        SearchParam searchParam =
                SearchParam.builder().addColumn("cacheGroup", "abc").build();

        List<ShareDbCache.DTO> list = adapter.list(searchParam);

        assertEquals(1, list.size());
        assertEquals(KEY_ABC, list.get(0).getCacheKey());
    }

    /**
     * 실제 매핑 속성({@code cacheGroup})으로 조회하면 해당 그룹 행만 반환한다.
     */
    @Test
    void groupQueryWithCacheGroupColumnReturnsOnlyThatGroup() {
        persistCache(KEY_ABC, "abc");
        persistCache(KEY_ABCD, "abcd");

        SearchParam searchParam =
                SearchParam.builder().addColumn("cacheGroup", "abc").build();

        List<ShareDbCache.DTO> list = adapter.list(searchParam);

        assertEquals(1, list.size());
        assertEquals(KEY_ABC, list.get(0).getCacheKey());
        assertEquals("abc", list.get(0).getCacheGroup());
    }

    /**
     * 그룹 태그는 원본 그룹 식별자로 저장되고, 그룹 기준 삭제는 그 태그의 행만 지운다.
     */
    @Test
    void groupDeleteRemovesOnlyThatGroupRows() {
        persistCache(KEY_ABC, "abc");
        persistCache(KEY_ABCD, "abcd");

        entityManager.getTransaction().begin();
        entityManager
                .createQuery("DELETE FROM ShareDbCacheEntity e WHERE e.cacheGroup = :cacheGroup")
                .setParameter("cacheGroup", "abc")
                .executeUpdate();
        entityManager.getTransaction().commit();

        List<ShareDbCacheEntity> remaining = entityManager
                .createQuery("SELECT e FROM ShareDbCacheEntity e", ShareDbCacheEntity.class)
                .getResultList();

        assertEquals(1, remaining.size());
        assertEquals(KEY_ABCD, new String(remaining.get(0).getCacheKey(), StandardCharsets.UTF_8));
        assertEquals("abcd", remaining.get(0).getCacheGroup());
    }

    /**
     * 캐시 행을 저장한다.
     *
     * @param key 캐시 키
     * @param group 그룹 식별자
     */
    private void persistCache(String key, String group) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        ShareDbCacheEntity entity = new ShareDbCacheEntity(
                cacheId(key), 1L, keyBytes, "value".getBytes(StandardCharsets.UTF_8), null, group);

        entityManager.getTransaction().begin();
        entityManager.persist(entity);
        entityManager.getTransaction().commit();
    }

    /**
     * 16바이트 식별자를 만든다.
     *
     * @param key 캐시 키
     * @return 16바이트 식별자
     */
    private static byte[] cacheId(String key) {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.putLong(key.hashCode());
        buffer.putInt(key.length());
        return buffer.array();
    }
}
