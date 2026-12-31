package com.nowone.cm.data.jpa.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Index;
import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
import org.hibernate.annotations.DynamicUpdate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/**
 * 개정된 Solid Cache 키 계약(논리 키 {@code cache_key} 단독 유일)을 격리된 H2에서 검증한다.
 *
 * <p>{@link RevisedMappingMirrorEntity}는 {@link AbstractSolidCacheEntity}를 상속해
 * {@code key_hash} 비유일 컬럼과 하위 테이블의 {@code cache_key} 유니크, {@code key_hash}
 * 비유일 인덱스를 결합한 개정 매핑을 재현한다. 프로덕션 엔티티·DBML·의존성은 변경하지 않는다.</p>
 *
 * <p><strong>Stage 1 기준선(커밋 {@code efc4eb34f}):</strong> 개정 전에는 현재 매핑 미러에
 * {@code (key_hash)} 단독 유니크와 {@code (cache_group, key_hash, cache_key)} 복합 유니크가
 * 함께 생성되었다. 같은 캐시 키를 서로 다른 그룹에 저장하거나 서로 다른 두 키가 같은 해시를
 * 공유하면 단독 {@code key_hash} 유니크가 저장을 거부했고, 해시 단독 조회의 다중 행 모호성은
 * 단독 유니크가 없는 테스트 전용 대조군에서만 확인할 수 있었다. 이 Stage 1 증거는
 * {@code aiworks/working/2026_12/task_m100_171_stage1.md}에 보존되어 있으며, 이 파일은 그 증거를
 * 삭제하지 않고 개정 계약 단언의 기준선으로만 기록한다.</p>
 */
class SolidCacheKeyContractTest {

    /** 개정 매핑을 재현하는 미러 테이블 이름이다. */
    private static final String REVISED_TABLE = "test_solid_cache_revised";

    /** 서로 다른 키에 부여해 해시 충돌 상황을 모사하는 고정 해시 값이다. */
    private static final long SHARED_HASH = 7_312_004_991L;

    private DriverManagerDataSource dataSource;
    private LocalContainerEntityManagerFactoryBean factoryBean;
    private EntityManagerFactory entityManagerFactory;

    /**
     * 테스트마다 독립된 인메모리 H2와 개정 매핑 미러 엔티티만 등록한 영속성 단위를 준비한다.
     *
     * <p>DB URL에 임의 값을 붙여 테스트 간 스키마와 데이터를 격리하고, Hibernate가
     * {@code create-drop}으로 개정 매핑의 DDL을 실제 생성하게 한다.</p>
     */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:solid_cache_key_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(PersistenceManagedTypes.of(RevisedMappingMirrorEntity.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factoryBean.afterPropertiesSet();
        entityManagerFactory = factoryBean.getObject();
    }

    /** 64KiB를 넘는 바이너리가 LOB 식별자로 변환되지 않고 16바이트 키로 다시 조회되어야 한다. */
    @Test
    void largeBinaryValueRoundTripsWithoutLobLocator() throws ReflectiveOperationException {
        byte[] id = cacheId(9L);
        byte[] value = new byte[65537];
        value[0] = (byte) 0xff;
        value[65536] = 42;
        persist(new RevisedMappingMirrorEntity(id, SHARED_HASH, utf8("large"), value, null, "group-a"));
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            assertThat(manager.find(RevisedMappingMirrorEntity.class, id).getCacheValue())
                    .isEqualTo(value);
        }
        assertThat(AbstractSolidCacheEntity.class
                        .getDeclaredField("cacheValue")
                        .isAnnotationPresent(jakarta.persistence.Lob.class))
                .isFalse();
        assertThat(AbstractSolidCacheEntity.class
                        .getDeclaredField("cacheId")
                        .getAnnotation(jakarta.persistence.Column.class)
                        .columnDefinition())
                .isEmpty();
    }

    /** 테스트가 만든 EntityManagerFactory와 인메모리 DB를 정리한다. */
    @AfterEach
    void tearDown() {
        if (factoryBean != null) {
            factoryBean.destroy();
        }
    }

    /**
     * 개정 매핑이 {@code cache_key} 유니크와 비유일 {@code key_hash} 인덱스를 만드는지 확인한다.
     *
     * <p>JDBC 메타데이터에서 인덱스의 컬럼 집합과 유일성 정보를 읽어, 인덱스 이름이 아니라 실제
     * 구성으로 단언한다. 개정 매핑에는 {@code (cache_key)} 유니크가 있어야 하고,
     * {@code (key_hash)} 단독 유니크와 {@code (cache_group, key_hash, cache_key)} 복합 유니크는
     * 없어야 하며, {@code (key_hash)} 비유일 인덱스가 있어야 한다.</p>
     *
     * @throws SQLException H2 메타데이터 조회에 실패한 경우
     */
    @Test
    void revisedMappingCreatesCacheKeyUniqueAndNonUniqueHashIndex() throws SQLException {
        Map<String, IndexDefinition> indexes = indexes(REVISED_TABLE);
        List<List<String>> uniqueIndexColumns = uniqueIndexColumns(indexes);
        List<List<String>> nonUniqueIndexColumns = nonUniqueIndexColumns(indexes);

        assertThat(uniqueIndexColumns).contains(List.of("cache_key"));
        assertThat(uniqueIndexColumns).doesNotContain(List.of("key_hash"));
        assertThat(uniqueIndexColumns).doesNotContain(List.of("cache_group", "key_hash", "cache_key"));
        assertThat(nonUniqueIndexColumns).contains(List.of("key_hash"));
    }

    /**
     * 같은 캐시 키를 서로 다른 그룹에 저장하면 {@code cache_key} 유니크가 거부하는지 확인한다.
     *
     * <p>개정 계약에서 논리 키는 {@code cache_key} 단독이므로 그룹이 달라도 두 번째 행은
     * {@code cache_key} 유니크 위반이어야 한다. 실패 후 행이 하나만 남아 그룹과 무관한 전역
     * 유일성이 유지됨을 확인한다.</p>
     */
    @Test
    void revisedMappingRejectsSameCacheKeyInDifferentGroups() {
        persist(new RevisedMappingMirrorEntity(
                cacheId(1L), SHARED_HASH, utf8("shared-key"), utf8("value-a"), null, "group-a"));

        PersistenceException exception = persistExpectingFailure(new RevisedMappingMirrorEntity(
                cacheId(2L), SHARED_HASH, utf8("shared-key"), utf8("value-b"), null, "group-b"));

        assertThat(rootMessage(exception)).containsIgnoringCase("cache_key");
        assertThat(count(REVISED_TABLE)).isEqualTo(1L);
    }

    /**
     * 기존 행의 그룹 태그가 마지막 기록자의 그룹으로 갱신되는지 확인한다.
     *
     * <p>개정 계약에서 {@code cache_group}은 키 유일성 축이 아니라 마지막 기록자의 무효화
     * 태그다. 같은 키의 기존 행을 찾아 그룹만 변경하면 행 수는 하나로 유지되고 태그는
     * {@code group-b}가 되어야 한다.</p>
     */
    @Test
    void revisedMappingUpdatesGroupTagOnExistingRow() {
        persist(new RevisedMappingMirrorEntity(
                cacheId(3L), SHARED_HASH, utf8("shared-key"), utf8("value-a"), null, "group-a"));

        updateGroup(SHARED_HASH, utf8("shared-key"), "group-b");

        assertThat(count(REVISED_TABLE)).isEqualTo(1L);
        assertThat(readGroup(SHARED_HASH, utf8("shared-key"))).isEqualTo("group-b");
    }

    /**
     * 서로 다른 두 키가 같은 해시를 공유해도 공존하며, 해시 단독 조회가 모호한지 확인한다.
     *
     * <p>개정 매핑에서는 {@code key_hash}가 비유일 인덱스이므로 같은 해시의 두 행이 모두
     * 저장된다. 해시만 조건으로 하는 JPQL은 두 행을 반환하고 {@code getSingleResult()}는
     * {@link NonUniqueResultException}을 던진다. 따라서 저장소의 조회·삭제는 반드시
     * {@code (key_hash, cache_key)}를 함께 사용해야 {@code Optional} 단일 행 계약을 지킬 수
     * 있다. 같은 해시에 캐시 키를 함께 지정하면 정확히 한 행을 찾는다.</p>
     */
    @Test
    void revisedMappingAllowsSameHashAndRequiresKeyPairLookup() {
        persist(new RevisedMappingMirrorEntity(
                cacheId(4L), SHARED_HASH, utf8("collision-a"), utf8("value-a"), null, "group-a"));
        persist(new RevisedMappingMirrorEntity(
                cacheId(5L), SHARED_HASH, utf8("collision-b"), utf8("value-b"), null, "group-a"));

        assertThat(count(REVISED_TABLE)).isEqualTo(2L);

        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            List<RevisedMappingMirrorEntity> hashOnlyRows = entityManager
                    .createQuery(
                            "select e from SolidCacheRevisedMappingMirror e where e.keyHash = :keyHash",
                            RevisedMappingMirrorEntity.class)
                    .setParameter("keyHash", SHARED_HASH)
                    .getResultList();
            assertThat(hashOnlyRows).hasSize(2);

            assertThatThrownBy(() -> entityManager
                            .createQuery(
                                    "select e from SolidCacheRevisedMappingMirror e where e.keyHash = :keyHash",
                                    RevisedMappingMirrorEntity.class)
                            .setParameter("keyHash", SHARED_HASH)
                            .getSingleResult())
                    .isInstanceOf(NonUniqueResultException.class);

            RevisedMappingMirrorEntity exactRow = entityManager
                    .createQuery(
                            "select e from SolidCacheRevisedMappingMirror e "
                                    + "where e.keyHash = :keyHash and e.cacheKey = :cacheKey",
                            RevisedMappingMirrorEntity.class)
                    .setParameter("keyHash", SHARED_HASH)
                    .setParameter("cacheKey", utf8("collision-a"))
                    .getSingleResult();
            assertThat(exactRow.getCacheKey()).isEqualTo(utf8("collision-a"));
        }
    }

    /**
     * {@code (key_hash, cache_key)} 삭제가 대상 한 행만 지우는지 확인한다.
     *
     * <p>같은 해시의 두 행 중 하나를 키 쌍으로 삭제하면 다른 행은 남아야 한다. 이어 새 행을
     * 추가해 두 행을 만든 뒤 해시 단독 삭제를 실행하면 두 행이 모두 지워진다. 해시 단독 삭제가
     * 단일 행 계약을 깨는 부정 통제이며, 개정 저장소가 키 쌍 삭제만 제공해야 하는 이유다.</p>
     */
    @Test
    void revisedMappingKeyPairDeleteRemovesOnlyTargetRow() {
        persist(new RevisedMappingMirrorEntity(
                cacheId(6L), SHARED_HASH, utf8("collision-a"), utf8("value-a"), null, "group-a"));
        persist(new RevisedMappingMirrorEntity(
                cacheId(7L), SHARED_HASH, utf8("collision-b"), utf8("value-b"), null, "group-a"));

        int pairDeleted = deleteByPair(SHARED_HASH, utf8("collision-a"));
        assertThat(pairDeleted).isEqualTo(1);
        assertThat(count(REVISED_TABLE)).isEqualTo(1L);
        assertThat(readCacheKeyStrings(SHARED_HASH)).containsExactly("collision-b");

        persist(new RevisedMappingMirrorEntity(
                cacheId(8L), SHARED_HASH, utf8("collision-c"), utf8("value-c"), null, "group-a"));
        assertThat(count(REVISED_TABLE)).isEqualTo(2L);

        int hashDeleted = deleteByHash(SHARED_HASH);
        assertThat(hashDeleted).isEqualTo(2);
        assertThat(count(REVISED_TABLE)).isZero();
    }

    /**
     * 엔티티를 별도 트랜잭션으로 커밋한다.
     *
     * @param entity 저장할 엔티티
     */
    private void persist(Object entity) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            entityManager.persist(entity);
            transaction.commit();
        } catch (RuntimeException exception) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    /**
     * 제약 위반을 기대하며 엔티티를 저장하고, 발생한 영속성 예외를 반환한다.
     *
     * <p>{@code flush()}로 제약 검사를 강제하고, 위반 시 트랜잭션을 롤백해 부분 저장이 남지
     * 않게 한다. 제약 위반이 발생하지 않으면 테스트 실패로 처리한다.</p>
     *
     * @param entity 저장을 시도할 엔티티
     * @return 발생한 영속성 예외
     */
    private PersistenceException persistExpectingFailure(Object entity) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            entityManager.persist(entity);
            entityManager.flush();
            transaction.commit();
            throw new AssertionError("제약 위반이 발생해야 한다");
        } catch (PersistenceException exception) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            return exception;
        } finally {
            entityManager.close();
        }
    }

    /**
     * 지정한 테이블의 행 수를 새 EntityManager로 조회한다.
     *
     * @param tableName 테스트 소유 테이블 이름
     * @return 커밋된 행 수
     */
    private long count(String tableName) {
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            Number count = (Number) entityManager
                    .createNativeQuery("select count(*) from " + tableName)
                    .getSingleResult();
            return count.longValue();
        }
    }

    /**
     * 기존 행의 그룹 태그를 새 그룹으로 갱신한다.
     *
     * @param keyHash 캐시 키 해시
     * @param cacheKey 캐시 키 바이트
     * @param group 새 그룹 태그
     */
    private void updateGroup(long keyHash, byte[] cacheKey, String group) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            RevisedMappingMirrorEntity entity = entityManager
                    .createQuery(
                            "select e from SolidCacheRevisedMappingMirror e "
                                    + "where e.keyHash = :keyHash and e.cacheKey = :cacheKey",
                            RevisedMappingMirrorEntity.class)
                    .setParameter("keyHash", keyHash)
                    .setParameter("cacheKey", cacheKey)
                    .getSingleResult();
            entity.setCacheGroup(group);
            transaction.commit();
        } finally {
            entityManager.close();
        }
    }

    /**
     * 키 쌍으로 기존 행의 그룹 태그를 조회한다.
     *
     * @param keyHash 캐시 키 해시
     * @param cacheKey 캐시 키 바이트
     * @return 그룹 태그
     */
    private String readGroup(long keyHash, byte[] cacheKey) {
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            return entityManager
                    .createQuery(
                            "select e.cacheGroup from SolidCacheRevisedMappingMirror e "
                                    + "where e.keyHash = :keyHash and e.cacheKey = :cacheKey",
                            String.class)
                    .setParameter("keyHash", keyHash)
                    .setParameter("cacheKey", cacheKey)
                    .getSingleResult();
        }
    }

    /**
     * 지정한 해시를 가진 행의 캐시 키를 UTF-8 문자열로 조회한다.
     *
     * @param keyHash 캐시 키 해시
     * @return 캐시 키 문자열 목록
     */
    private List<String> readCacheKeyStrings(long keyHash) {
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            List<byte[]> keys = entityManager
                    .createQuery(
                            "select e.cacheKey from SolidCacheRevisedMappingMirror e where e.keyHash = :keyHash",
                            byte[].class)
                    .setParameter("keyHash", keyHash)
                    .getResultList();
            List<String> result = new ArrayList<>(keys.size());
            for (byte[] key : keys) {
                result.add(new String(key, StandardCharsets.UTF_8));
            }
            return result;
        }
    }

    /**
     * {@code (key_hash, cache_key)} 조건으로 행을 삭제한다.
     *
     * @param keyHash 캐시 키 해시
     * @param cacheKey 캐시 키 바이트
     * @return 삭제된 행 수
     */
    private int deleteByPair(long keyHash, byte[] cacheKey) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            int deleted = entityManager
                    .createQuery("delete from SolidCacheRevisedMappingMirror e "
                            + "where e.keyHash = :keyHash and e.cacheKey = :cacheKey")
                    .setParameter("keyHash", keyHash)
                    .setParameter("cacheKey", cacheKey)
                    .executeUpdate();
            transaction.commit();
            return deleted;
        } catch (RuntimeException exception) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    /**
     * 해시 단독 조건으로 행을 삭제한다. 부정 통제용 테스트 전용 쿼리다.
     *
     * @param keyHash 캐시 키 해시
     * @return 삭제된 행 수
     */
    private int deleteByHash(long keyHash) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            int deleted = entityManager
                    .createQuery("delete from SolidCacheRevisedMappingMirror e where e.keyHash = :keyHash")
                    .setParameter("keyHash", keyHash)
                    .executeUpdate();
            transaction.commit();
            return deleted;
        } catch (RuntimeException exception) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    /**
     * JDBC 메타데이터에서 지정한 테이블의 인덱스를 컬럼 순서와 유일성 정보로 읽는다.
     *
     * <p>인덱스 이름은 Hibernate/H2가 생성하는 값에 의존하므로 사용하지 않고, 컬럼 집합과
     * {@code NON_UNIQUE} 플래그만 사용한다. 기본키 인덱스도 포함되지만 컬럼 집합이
     * {@code (cache_id)}이므로 논리 키 단언과 충돌하지 않는다.</p>
     *
     * @param tableName 조회할 테이블 이름
     * @return 인덱스 이름별 컬럼 목록과 유일성 정보
     * @throws SQLException 메타데이터 조회에 실패한 경우
     */
    private Map<String, IndexDefinition> indexes(String tableName) throws SQLException {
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
    private static List<List<String>> uniqueIndexColumns(Map<String, IndexDefinition> indexes) {
        List<List<String>> result = new ArrayList<>();
        for (IndexDefinition index : indexes.values()) {
            if (index.unique()) {
                result.add(index.columns());
            }
        }
        return result;
    }

    /**
     * 비유일 인덱스의 컬럼 집합 목록을 반환한다.
     *
     * @param indexes 인덱스 정의 맵
     * @return 비유일 인덱스 컬럼 목록
     */
    private static List<List<String>> nonUniqueIndexColumns(Map<String, IndexDefinition> indexes) {
        List<List<String>> result = new ArrayList<>();
        for (IndexDefinition index : indexes.values()) {
            if (!index.unique()) {
                result.add(index.columns());
            }
        }
        return result;
    }

    /**
     * 예외의 가장 깊은 원인 메시지를 반환한다.
     *
     * @param throwable 영속성 예외
     * @return 원인 메시지, 메시지가 없으면 빈 문자열
     */
    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? "" : current.getMessage();
    }

    /**
     * 문자열을 UTF-8 바이트로 변환한다.
     *
     * @param value 변환할 문자열
     * @return UTF-8 바이트 배열
     */
    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 값에서 16바이트 캐시 식별자를 만든다.
     *
     * @param value 식별자 값
     * @return 16바이트 UUID 형태의 식별자
     */
    private static byte[] cacheId(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.putLong(value);
        return buffer.array();
    }

    /**
     * 인덱스의 컬럼 순서와 유일성 정보를 담는다.
     *
     * @param columns 정렬된 컬럼 이름 목록
     * @param unique 유일 인덱스 여부
     */
    private record IndexDefinition(List<String> columns, boolean unique) {}

    /**
     * 개정 매핑을 재현하는 테스트 소유 미러 엔티티다.
     *
     * <p>{@link AbstractSolidCacheEntity}를 상속해 {@code key_hash} 비유일 컬럼을 그대로 받고,
     * 하위 테이블에 {@code cache_key} 유니크, {@code key_hash} 비유일 인덱스, 만료 인덱스를
     * 선언한다. 프로덕션 엔티티·DBML·의존성은 변경하지 않는다.</p>
     */
    @Entity(name = "SolidCacheRevisedMappingMirror")
    @Table(
            name = REVISED_TABLE,
            indexes = {
                @Index(name = "idx_test_solid_cache_revised_expires", columnList = "expires_at"),
                @Index(name = "idx_test_solid_cache_revised_key_hash", columnList = "key_hash")
            },
            uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_test_solid_cache_revised_key",
                        columnNames = {"cache_key"})
            })
    @DynamicUpdate
    public static class RevisedMappingMirrorEntity extends AbstractSolidCacheEntity {

        private static final long serialVersionUID = 1L;

        /** JPA 프록시용 기본 생성자다. */
        protected RevisedMappingMirrorEntity() {}

        /**
         * 개정 매핑과 같은 컬럼 값으로 미러 엔티티를 만든다.
         *
         * @param id 캐시 식별자
         * @param keyHash 캐시 키 해시
         * @param key 캐시 키 바이트
         * @param value 캐시 값 바이트
         * @param ttlMillis TTL(밀리초), 없으면 {@code null}
         * @param group 캐시 그룹
         */
        private RevisedMappingMirrorEntity(
                byte[] id, Long keyHash, byte[] key, byte[] value, Long ttlMillis, String group) {
            super(id, keyHash, key, value, ttlMillis, group);
        }
    }
}
