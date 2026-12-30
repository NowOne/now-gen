package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 공유 캐시의 **키 계약** 회귀 테스트(#171 확정 계약의 share 모듈 실제 매핑 검증).
 *
 * <p>검증 축은 네 가지다.</p>
 * <ol>
 *   <li>논리 키는 {@code cache_key} <strong>단독 유니크</strong>다(복합 유니크·해시 단독 유니크 없음).</li>
 *   <li>조회는 {@code (key_hash, cache_key)} 쌍으로 한다.</li>
 *   <li>{@code (key_hash, cache_key)} 삭제는 해당 행만 지운다.</li>
 *   <li>{@code cache_group}은 <strong>마지막 기록자</strong> 값으로 갱신된다.</li>
 * </ol>
 *
 * <p>{@code #171}의 계약 테스트는 {@code now-cm-data-jpa}의 미러 엔티티를 썼으므로 실제 share 매핑을
 * 검증하지 못했다. 이 테스트는 실제 {@link ShareDbCacheEntity}·{@link ShareSolidCacheEntity} 매핑을 사용한다.</p>
 */
class ShareCacheKeyContractTest extends ShareCacheJpaTestSupport {

    /** 첫 번째 캐시 키. */
    private static final String KEY_ONE = "key-contract-one";

    /** 두 번째 캐시 키. */
    private static final String KEY_TWO = "key-contract-two";

    /** 캐시 값. */
    private static final String VALUE = "key-contract-value";

    /**
     * DB Cache 테이블은 {@code cache_key} 단독 유니크만 가진다.
     *
     * @throws SQLException 메타데이터 조회 실패
     */
    @Test
    void dbCacheTableHasSingleUniqueCacheKeyIndex() throws SQLException {
        List<List<String>> uniqueColumns = uniqueIndexColumns(indexes("now_share_db_cache"));

        assertTrue(uniqueColumns.contains(List.of("cache_key")), "cache_key 단독 유니크가 있어야 한다: " + uniqueColumns);
        assertTrue(!uniqueColumns.contains(List.of("key_hash")), "key_hash 단독 유니크가 없어야 한다: " + uniqueColumns);
        assertTrue(
                !uniqueColumns.contains(List.of("cache_group", "key_hash", "cache_key")),
                "복합 유니크가 없어야 한다: " + uniqueColumns);
    }

    /**
     * Solid Cache 테이블은 {@code cache_key} 단독 유니크만 가진다.
     *
     * @throws SQLException 메타데이터 조회 실패
     */
    @Test
    void solidCacheTableHasSingleUniqueCacheKeyIndex() throws SQLException {
        List<List<String>> uniqueColumns = uniqueIndexColumns(indexes("now_share_solid_cache"));

        assertTrue(uniqueColumns.contains(List.of("cache_key")), "cache_key 단독 유니크가 있어야 한다: " + uniqueColumns);
        assertTrue(!uniqueColumns.contains(List.of("key_hash")), "key_hash 단독 유니크가 없어야 한다: " + uniqueColumns);
        assertTrue(
                !uniqueColumns.contains(List.of("cache_group", "key_hash", "cache_key")),
                "복합 유니크가 없어야 한다: " + uniqueColumns);
    }

    /**
     * 조회는 {@code (key_hash, cache_key)} 쌍으로 동작한다.
     */
    @Test
    void findByKeyUsesHashAndKeyPair() {
        saveValue(dbCacheAdapter, cacheId(1L), KEY_ONE, bytes(VALUE), 0L, "group-one");
        saveValue(dbCacheAdapter, cacheId(2L), KEY_TWO, bytes(VALUE), 0L, "group-two");
        clearContext();

        Long keyHash = readKeyHash("ShareDbCacheEntity", KEY_ONE);

        assertNotNull(keyHash);
        assertNotNull(dbCacheRepository.findByKey(keyHash, bytes(KEY_ONE)));
        assertTrue(dbCacheRepository.findByKey(keyHash, bytes(KEY_TWO)).isEmpty(), "다른 키는 조회되면 안 된다");
        assertTrue(dbCacheRepository.findByKey(keyHash + 1L, bytes(KEY_ONE)).isEmpty(), "다른 해시는 조회되면 안 된다");
    }

    /**
     * Solid Cache 도 동일한 쌍 조회 계약을 갖는다.
     */
    @Test
    void solidCacheFindByKeyUsesHashAndKeyPair() {
        saveValue(solidCacheAdapter, cacheId(1L), KEY_ONE, bytes(VALUE), 0L, "group-one");
        saveValue(solidCacheAdapter, cacheId(2L), KEY_TWO, bytes(VALUE), 0L, "group-two");
        clearContext();

        Long keyHash = readKeyHash("ShareSolidCacheEntity", KEY_ONE);

        assertNotNull(keyHash);
        assertNotNull(solidCacheRepository.findByKey(keyHash, bytes(KEY_ONE)));
        assertTrue(solidCacheRepository.findByKey(keyHash, bytes(KEY_TWO)).isEmpty(), "다른 키는 조회되면 안 된다");
        assertTrue(solidCacheRepository.findByKey(keyHash + 1L, bytes(KEY_ONE)).isEmpty(), "다른 해시는 조회되면 안 된다");
    }

    /**
     * {@code (key_hash, cache_key)} 삭제는 해당 행만 지운다.
     */
    @Test
    void removeByKeyDeletesOnlyMatchingRow() {
        saveValue(dbCacheAdapter, cacheId(1L), KEY_ONE, bytes(VALUE), 0L, "group-one");
        saveValue(dbCacheAdapter, cacheId(2L), KEY_TWO, bytes(VALUE), 0L, "group-two");
        clearContext();

        entityManager.getTransaction().begin();
        dbCacheAdapter.removeByKey(KEY_ONE);
        entityManager.getTransaction().commit();
        clearContext();

        List<ShareDbCacheEntity> remaining = entityManager
                .createQuery("SELECT e FROM ShareDbCacheEntity e", ShareDbCacheEntity.class)
                .getResultList();

        assertEquals(1, remaining.size());
        assertEquals(KEY_TWO, new String(remaining.get(0).getCacheKey(), StandardCharsets.UTF_8));
    }

    /**
     * 같은 키를 다른 그룹으로 재저장하면 행은 하나이고 {@code cache_group}은 마지막 기록자 값이 된다.
     */
    @Test
    void cacheGroupIsUpdatedByLastWriter() {
        saveValue(dbCacheAdapter, cacheId(1L), KEY_ONE, bytes("v1"), 0L, "group-one");
        saveValue(dbCacheAdapter, cacheId(2L), KEY_ONE, bytes("v2"), 0L, "group-two");
        clearContext();

        List<ShareDbCacheEntity> rows = entityManager
                .createQuery("SELECT e FROM ShareDbCacheEntity e", ShareDbCacheEntity.class)
                .getResultList();

        assertEquals(1, rows.size());
        assertEquals("group-two", rows.get(0).getCacheGroup());
        assertEquals("v2", new String(rows.get(0).getCacheValue(), StandardCharsets.UTF_8));
    }

    /**
     * Solid Cache 도 같은 그룹 태그 갱신 계약을 갖는다.
     */
    @Test
    void solidCacheGroupIsUpdatedByLastWriter() {
        saveValue(solidCacheAdapter, cacheId(1L), KEY_ONE, bytes("v1"), 0L, "group-one");
        saveValue(solidCacheAdapter, cacheId(2L), KEY_ONE, bytes("v2"), 0L, "group-two");
        clearContext();

        List<ShareSolidCacheEntity> rows = entityManager
                .createQuery("SELECT e FROM ShareSolidCacheEntity e", ShareSolidCacheEntity.class)
                .getResultList();

        assertEquals(1, rows.size());
        assertEquals("group-two", rows.get(0).getCacheGroup());
        assertEquals("v2", new String(rows.get(0).getCacheValue(), StandardCharsets.UTF_8));
    }

    /**
     * 저장된 항목의 키 해시를 읽는다.
     *
     * @param entityName 엔티티 이름
     * @param key 캐시 키
     * @return 키 해시
     */
    private Long readKeyHash(String entityName, String key) {
        Object result = entityManager
                .createQuery("SELECT e.keyHash FROM " + entityName + " e WHERE e.cacheKey = :cacheKey")
                .setParameter("cacheKey", bytes(key))
                .getSingleResult();
        return ((Number) result).longValue();
    }
}
