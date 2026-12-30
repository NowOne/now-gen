package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareDbCacheJPARepository;
import com.nowone.share.persistence.jpa.repository.ShareSolidCacheJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/**
 * 공유 캐시({@link ShareDbCacheEntity}, {@link ShareSolidCacheEntity}) 계약 테스트의 공통 격리 하네스.
 *
 * <p>실제 share 엔티티와 실제 어댑터를 그대로 사용하고, 스키마만 격리 인메모리 H2 한 개에 만든다.
 * 운영·공유 DB와 운영 DDL은 사용하지 않는다.</p>
 */
abstract class ShareCacheJpaTestSupport {

    /**
     * H2 호환 upsert 템플릿.
     *
     * <p>운영 쿼리({@code db.query.common.xml}의 {@code query.solid.cache.upsert})는 Oracle 계열
     * {@code MERGE INTO ... USING (VALUES ...)} 문법이라 H2에서 그대로 실행되지 않는다. 이 템플릿은
     * <strong>동일한 파라미터 이름</strong>과 <strong>동일한 매칭 의미</strong>({@code cache_key} 기준 매칭,
     * {@code cache_group} 갱신)를 갖는 H2 문법이다. 운영 방언의 MERGE 실행 의미는 이 템플릿으로 증명되지 않는다.</p>
     */
    static final String H2_UPSERT_TEMPLATE = "MERGE INTO [solid_cache_name] (cache_id, key_hash, cache_key,"
            + " cache_group, cache_value, byte_size, insert_time, expires_at) KEY (cache_key) VALUES ("
            + "CAST(:cacheId AS BINARY(16)), CAST(:keyHash AS BIGINT), CAST(:cacheKey AS VARBINARY(512)),"
            + " CAST(:cacheGroup AS VARCHAR(50)), CAST(:cacheValue AS BLOB), CAST(:byteSize AS BIGINT),"
            + " CAST(:insertTime AS BIGINT), CAST(:expiresAt AS BIGINT))";

    protected DriverManagerDataSource dataSource;
    protected LocalContainerEntityManagerFactoryBean factoryBean;
    protected EntityManagerFactory entityManagerFactory;
    protected EntityManager entityManager;
    protected ShareDbCacheJPAdapterRepository dbCacheAdapter;
    protected ShareSolidCacheJPAdapterRepository solidCacheAdapter;
    protected ShareDbCacheJPARepository dbCacheRepository;
    protected ShareSolidCacheJPARepository solidCacheRepository;

    /**
     * 테스트마다 새로 만드는 격리 인메모리 H2와 실제 share 엔티티 스키마를 준비한다.
     */
    @BeforeEach
    void setUpCacheJpa() {
        String url = "jdbc:h2:mem:share_cache_contract_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(
                PersistenceManagedTypes.of(ShareDbCacheEntity.class.getName(), ShareSolidCacheEntity.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factoryBean.afterPropertiesSet();
        entityManagerFactory = factoryBean.getObject();

        entityManager = entityManagerFactory.createEntityManager();

        JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);
        dbCacheRepository = repositoryFactory.getRepository(ShareDbCacheJPARepository.class);
        solidCacheRepository = repositoryFactory.getRepository(ShareSolidCacheJPARepository.class);

        IdGenerator idGenerator = () -> "test-id";
        ModelMapper modelMapper = new ModelMapper();
        dbCacheAdapter = new ShareDbCacheJPAdapterRepository(
                dbCacheRepository, entityManager, modelMapper, idGenerator, H2_UPSERT_TEMPLATE);
        solidCacheAdapter = new ShareSolidCacheJPAdapterRepository(
                solidCacheRepository, entityManager, modelMapper, idGenerator, H2_UPSERT_TEMPLATE);
    }

    /** 테스트가 끝나면 세션 팩토리를 정리한다. */
    @AfterEach
    void tearDownCacheJpa() {
        if (factoryBean != null) {
            factoryBean.destroy();
        }
    }

    /**
     * 영속성 컨텍스트를 비운다.
     *
     * <p>네이티브 쿼리(MERGE)나 JPQL 대량 갱신 후에는 1차 캐시에 낡은 엔티티가 남으므로 비운 뒤 조회한다.</p>
     */
    protected void clearContext() {
        entityManager.clear();
    }

    /**
     * 캐시 항목을 저장한다.
     *
     * <p>어댑터의 저장 경로는 네이티브 MERGE 전에 {@code flush()}를 호출하므로 **활성 트랜잭션**이 필요하다.
     * 테스트는 어댑터를 직접 호출하므로(프록시가 아님) 트랜잭션을 명시적으로 연다.</p>
     *
     * @param adapter 대상 저장소
     * @param cacheId 엔트리 식별자
     * @param key 캐시 키
     * @param value 캐시 값
     * @param ttlMillis TTL(밀리초, 0 이하는 영구 저장)
     * @param group 그룹 식별자
     */
    protected void saveValue(
            CmSolidCacheRepository<?> adapter, byte[] cacheId, String key, byte[] value, long ttlMillis, String group) {
        entityManager.getTransaction().begin();
        adapter.saveValue(cacheId, key, value, ttlMillis, group);
        entityManager.getTransaction().commit();
        clearContext();
    }

    /**
     * 문자열을 UTF-8 바이트 배열로 바꾼다.
     *
     * @param value 문자열
     * @return 바이트 배열
     */
    protected static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 16바이트 식별자를 만든다.
     *
     * @param value 식별자 값
     * @return 16바이트 식별자
     */
    protected static byte[] cacheId(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.putLong(value);
        return buffer.array();
    }

    /**
     * JDBC 메타데이터에서 지정한 테이블의 인덱스를 컬럼 순서와 유일성 정보로 읽는다.
     *
     * <p>인덱스 이름은 Hibernate/H2가 생성하는 값에 의존하므로 사용하지 않고, 컬럼 집합과 유일성만 쓴다.</p>
     *
     * @param tableName 조회할 테이블 이름
     * @return 인덱스 이름별 컬럼 목록과 유일성 정보
     * @throws SQLException 메타데이터 조회에 실패한 경우
     */
    protected Map<String, IndexDefinition> indexes(String tableName) throws SQLException {
        Map<String, TreeMap<Short, String>> columnsByIndex = new TreeMap<>();
        Map<String, Boolean> uniquenessByIndex = new LinkedHashMap<>();
        try (Connection connection = dataSource.getConnection();
                ResultSet indexRows = connection
                        .getMetaData()
                        .getIndexInfo(null, "PUBLIC", tableName.toUpperCase(Locale.ROOT), false, false)) {
            while (indexRows.next()) {
                String indexName = indexRows.getString("INDEX_NAME");
                String columnName = indexRows.getString("COLUMN_NAME");
                if (indexName == null || columnName == null) {
                    continue;
                }
                short position = indexRows.getShort("ORDINAL_POSITION");
                columnsByIndex
                        .computeIfAbsent(indexName, key -> new TreeMap<>())
                        .put(position, columnName.toLowerCase(Locale.ROOT));
                uniquenessByIndex.put(indexName, !indexRows.getBoolean("NON_UNIQUE"));
            }
        }

        Map<String, IndexDefinition> result = new LinkedHashMap<>();
        columnsByIndex.forEach((indexName, columns) -> result.put(
                indexName, new IndexDefinition(List.copyOf(columns.values()), uniquenessByIndex.get(indexName))));
        return result;
    }

    /**
     * 유일 인덱스의 컬럼 집합 목록을 반환한다.
     *
     * @param indexes 인덱스 정의 맵
     * @return 유일 인덱스 컬럼 목록
     */
    protected static List<List<String>> uniqueIndexColumns(Map<String, IndexDefinition> indexes) {
        List<List<String>> result = new ArrayList<>();
        for (IndexDefinition index : indexes.values()) {
            if (index.unique()) {
                result.add(index.columns());
            }
        }
        return result;
    }

    /**
     * 인덱스 정의.
     *
     * @param columns 컬럼 목록(순서 유지)
     * @param unique 유일 인덱스 여부
     */
    protected record IndexDefinition(List<String> columns, boolean unique) {}
}
