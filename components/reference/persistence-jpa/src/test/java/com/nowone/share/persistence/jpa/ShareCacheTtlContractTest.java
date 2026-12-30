package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import com.nowone.cm.data.jpa.entity.AbstractSolidCacheEntity;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareDbCacheJPARepository;
import com.nowone.share.persistence.jpa.repository.ShareSolidCacheJPARepository;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.Locale;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/**
 * 공유 캐시 조회와 정리의 만료(TTL) 계약 회귀 테스트.
 *
 * <p>검증 축은 다음과 같다.</p>
 * <ol>
 *   <li>{@code expires_at}이 지난 항목은 조회되지 않는다.</li>
 *   <li>{@code expires_at}이 {@code null}(영구 저장)인 항목은 조회된다.</li>
 *   <li>만료 경계값 — 만료 정각부터 조회를 차단하고 정각이 지난 뒤 일괄 삭제한다.</li>
 *   <li>저장되는 만료 시각의 단위가 <strong>밀리초</strong>다.</li>
 *   <li>만료 정리는 상한을 지키며 미만료 및 영구 항목을 보존한다.</li>
 * </ol>
 *
 * <p>실제 share 엔티티·실제 어댑터를 격리 인메모리 H2에서 사용한다(#171에서 코드 검토로만 검증된
 * epoch 초/밀리초 불일치가 재발해도 잡아주도록 고정한다).</p>
 */
class ShareCacheTtlContractTest extends ShareCacheJpaTestSupport {

    /** 캐시 키. */
    private static final String KEY = "ttl-contract-key";

    /** 캐시 값. */
    private static final String VALUE = "ttl-contract-value";

    /** 그룹 식별자. */
    private static final String GROUP = "ttl-contract-group";

    /** TTL 60초(밀리초). */
    private static final long TTL_MILLIS = 60_000L;

    private static final String FUTURE_KEY = "future";
    private static final String PERMANENT_KEY = "permanent";
    private static final long CUTOFF = 1_800_000_000_000L;
    private static final long FUTURE_EXPIRY = Long.MAX_VALUE;

    /** DB 캐시는 만료 정각부터 조회되지 않으며 일괄 정리는 정각을 지난 행만 삭제한다. */
    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 1})
    void checksDbCacheExpiryBoundary(long offsetMillis) {
        assertExpiryBoundary(dbCacheAdapter, ShareDbCacheEntity.class, offsetMillis);
    }

    /** Solid 캐시도 만료 1밀리초 전, 정각, 1밀리초 후에 조회와 정리의 경계를 구분한다. */
    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 1})
    void checksSolidCacheExpiryBoundary(long offsetMillis) {
        assertExpiryBoundary(solidCacheAdapter, ShareSolidCacheEntity.class, offsetMillis);
    }

    private void assertExpiryBoundary(
            CmSolidCacheRepository<?> adapter,
            Class<? extends AbstractSolidCacheEntity> entityType,
            long offsetMillis) {
        long expiresAt = 1_800_000_000_000L;
        inExpiryTransaction(() -> saveWithExpiry(adapter, entityType, 1L, KEY, expiresAt));
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(expiresAt + offsetMillis);
            if (offsetMillis < 0) {
                assertArrayEquals(bytes(VALUE), adapter.getValueByKey(KEY));
            } else {
                assertNull(adapter.getValueByKey(KEY));
            }

            inExpiryTransaction(() -> assertEquals(offsetMillis > 0 ? 1 : 0, adapter.removeExpiresAt(1)));
            if (offsetMillis > 0) {
                assertNull(adapter.getIdByKey(KEY));
            } else {
                assertArrayEquals(cacheId(1L), adapter.getIdByKey(KEY));
            }
        }
    }

    /**
     * 만료 시각이 없는 항목(영구 저장)은 조회된다(db cache).
     */
    @Test
    void entryWithoutExpiryIsReturnedFromDbCache() {
        saveValue(dbCacheAdapter, cacheId(1L), KEY, bytes(VALUE), 0L, GROUP);
        clearContext();

        assertArrayEquals(bytes(VALUE), dbCacheAdapter.getValueByKey(KEY));
    }

    /**
     * 만료 시각이 없는 항목(영구 저장)은 조회된다(solid cache).
     */
    @Test
    void entryWithoutExpiryIsReturnedFromSolidCache() {
        saveValue(solidCacheAdapter, cacheId(1L), KEY, bytes(VALUE), 0L, GROUP);
        clearContext();

        assertArrayEquals(bytes(VALUE), solidCacheAdapter.getValueByKey(KEY));
    }

    /**
     * 저장되는 만료 시각의 단위가 밀리초다(db cache).
     *
     * <p>저장 시각을 {@code before}/{@code after} 로 감싸 {@code expiresAt} 이
     * {@code 저장시각 + ttlMillis} 범위에 있는지 확인한다. 초 단위였다면 값이 1000배 작아 범위를 벗어난다.</p>
     */
    @Test
    void expiryIsStoredInMillisForDbCache() {
        long before = System.currentTimeMillis();
        saveValue(dbCacheAdapter, cacheId(4L), KEY, bytes(VALUE), TTL_MILLIS, GROUP);
        long after = System.currentTimeMillis();
        clearContext();

        Long expiresAt = entityManager
                .createQuery("SELECT e FROM ShareDbCacheEntity e", ShareDbCacheEntity.class)
                .getSingleResult()
                .getExpiresAt();

        assertNotNull(expiresAt);
        assertTrue(
                expiresAt >= before + TTL_MILLIS && expiresAt <= after + TTL_MILLIS,
                "만료 시각은 밀리초 단위여야 한다. 실제=" + expiresAt);
        assertTrue(expiresAt > 1_000_000_000_000L, "만료 시각이 epoch 밀리초 스케일이어야 한다. 실제=" + expiresAt);
    }

    /**
     * 저장되는 만료 시각의 단위가 밀리초다(solid cache).
     */
    @Test
    void expiryIsStoredInMillisForSolidCache() {
        long before = System.currentTimeMillis();
        saveValue(solidCacheAdapter, cacheId(4L), KEY, bytes(VALUE), TTL_MILLIS, GROUP);
        long after = System.currentTimeMillis();
        clearContext();

        Long expiresAt = entityManager
                .createQuery("SELECT e FROM ShareSolidCacheEntity e", ShareSolidCacheEntity.class)
                .getSingleResult()
                .getExpiresAt();

        assertNotNull(expiresAt);
        assertTrue(
                expiresAt >= before + TTL_MILLIS && expiresAt <= after + TTL_MILLIS,
                "만료 시각은 밀리초 단위여야 한다. 실제=" + expiresAt);
        assertTrue(expiresAt > 1_000_000_000_000L, "만료 시각이 epoch 밀리초 스케일이어야 한다. 실제=" + expiresAt);
    }

    /** DB 캐시는 삭제 한도를 지키고 미만료 항목과 영구 항목을 보존한다. */
    @Test
    void removesOnlyExpiredEntriesUpToLimitFromDbCache() {
        assertExpiryRemovalContract(dbCacheAdapter, ShareDbCacheEntity.class);
    }

    /** 영속 캐시도 삭제 한도를 지키고 미만료 항목과 영구 항목을 보존한다. */
    @Test
    void removesOnlyExpiredEntriesUpToLimitFromSolidCache() {
        assertExpiryRemovalContract(solidCacheAdapter, ShareSolidCacheEntity.class);
    }

    /** DB 캐시의 만료 후보를 다른 트랜잭션에서 갱신하면 삭제 직전까지 만료된 행만 정리한다. */
    @Test
    void dbCleanupPreservesRefreshedCandidates() {
        try (Session cleanup = cleanupSession(ShareDbCacheEntity.class)) {
            ShareDbCacheJPARepository repository =
                    new JpaRepositoryFactory(cleanup).getRepository(ShareDbCacheJPARepository.class);
            ShareDbCacheJPAdapterRepository cleaner = new ShareDbCacheJPAdapterRepository(
                    repository, cleanup, new ModelMapper(), () -> "test-id", H2_UPSERT_TEMPLATE);
            assertRefreshDuringCleanup(cleanup, cleaner, dbCacheAdapter, ShareDbCacheEntity.class);
        }
    }

    /** Solid 캐시도 만료 후보를 추린 뒤 TTL을 연장하거나 무기한으로 바꾼 행을 보존한다. */
    @Test
    void solidCleanupPreservesRefreshedCandidates() {
        try (Session cleanup = cleanupSession(ShareSolidCacheEntity.class)) {
            ShareSolidCacheJPARepository repository =
                    new JpaRepositoryFactory(cleanup).getRepository(ShareSolidCacheJPARepository.class);
            ShareSolidCacheJPAdapterRepository cleaner = new ShareSolidCacheJPAdapterRepository(
                    repository, cleanup, new ModelMapper(), () -> "test-id", H2_UPSERT_TEMPLATE);
            assertRefreshDuringCleanup(cleanup, cleaner, solidCacheAdapter, ShareSolidCacheEntity.class);
        }
    }

    /** 정리 세션이 DELETE를 실행하기 직전에 별도 세션에서 동일 ID의 갱신을 커밋한다. */
    private Session cleanupSession(Class<? extends AbstractSolidCacheEntity> entityType) {
        StatementInspector inspector = sql -> {
            if (sql.stripLeading().toLowerCase(Locale.ROOT).startsWith("delete ")) {
                inExpiryTransaction(() -> {
                    AbstractSolidCacheEntity renewed = entityManager.find(entityType, cacheId(1L));
                    renewed.setCacheValue(bytes("renewed"));
                    renewed.setByteSize((long) renewed.getCacheValue().length);
                    renewed.setExpiresAt(CUTOFF + 1);
                    entityManager.find(entityType, cacheId(2L)).setExpiresAt(null);
                    entityManager.find(entityType, cacheId(3L)).setExpiresAt(CUTOFF);
                });
            }
            return sql;
        };
        return entityManagerFactory
                .unwrap(SessionFactory.class)
                .withOptions()
                .statementInspector(inspector)
                .openSession();
    }

    /** 네 후보 중 갱신하지 않은 한 건만 삭제하고 실제 삭제 수와 갱신된 값을 확인한다. */
    private void assertRefreshDuringCleanup(
            Session cleanup,
            CmSolidCacheRepository<?> cleaner,
            CmSolidCacheRepository<?> adapter,
            Class<? extends AbstractSolidCacheEntity> entityType) {
        inExpiryTransaction(() -> {
            for (long id = 1; id <= 4; id++) {
                saveWithExpiry(adapter, entityType, id, "entry-" + id, CUTOFF - 1);
            }
        });

        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(CUTOFF);
            cleanup.beginTransaction();
            int removed = cleaner.removeExpiresAt(4);
            cleanup.getTransaction().commit();

            assertEquals(1, removed);
            clock.verify(DateUtil::currentTime);
            assertArrayEquals(bytes("renewed"), adapter.getValueByKey("entry-1"));
            assertArrayEquals(bytes(VALUE), adapter.getValueByKey("entry-2"));
            assertArrayEquals(cacheId(3L), adapter.getIdByKey("entry-3"));
            assertNull(adapter.getIdByKey("entry-4"));
        }
    }

    /** 용량 정리는 만료 여부와 무관하므로 두 캐시의 무기한 항목도 삭제해야 한다. */
    @Test
    void oldestRemovalStillEvictsPermanentEntries() {
        List<CmSolidCacheRepository<?>> adapters = List.of(dbCacheAdapter, solidCacheAdapter);
        for (CmSolidCacheRepository<?> adapter : adapters) {
            saveValue(adapter, cacheId(1L), KEY, bytes(VALUE), 0L, GROUP);
            inExpiryTransaction(() -> assertEquals(1, adapter.removeOldest(1)));
            assertNull(adapter.getIdByKey(KEY));
        }
    }

    private void assertExpiryRemovalContract(
            CmSolidCacheRepository<?> adapter, Class<? extends AbstractSolidCacheEntity> entityType) {
        inExpiryTransaction(() -> {
            // 실행 시각과 충분히 떨어진 고정 epoch 밀리초로 만료·미만료·영구를 구분한다.
            for (long id = 1; id <= 3; id++) {
                saveWithExpiry(adapter, entityType, id, "expired-" + id, id);
            }
            saveWithExpiry(adapter, entityType, 4L, FUTURE_KEY, FUTURE_EXPIRY);
            adapter.saveValue(cacheId(5L), PERMANENT_KEY, bytes(VALUE), 0L, GROUP);
        });
        assertExpiryState(adapter, entityType, 3L);

        assertRemoval(adapter, entityType, 0, 0, 3L);
        assertRemoval(adapter, entityType, -1, 0, 3L);
        // 정리 순서는 계약이 아니므로 어느 만료 행이 남았는지는 비교하지 않는다.
        assertRemoval(adapter, entityType, 2, 2, 1L);
        assertRemoval(adapter, entityType, 2, 1, 0L);
        assertRemoval(adapter, entityType, 2, 0, 0L);
    }

    private void saveWithExpiry(
            CmSolidCacheRepository<?> adapter,
            Class<? extends AbstractSolidCacheEntity> entityType,
            long id,
            String key,
            long expiresAt) {
        byte[] entryId = cacheId(id);
        adapter.saveValue(entryId, key, bytes(VALUE), 0L, GROUP);
        entityManager.find(entityType, entryId).setExpiresAt(expiresAt);
    }

    private void assertRemoval(
            CmSolidCacheRepository<?> adapter,
            Class<? extends AbstractSolidCacheEntity> entityType,
            int limit,
            int expectedRemoved,
            long expectedExpired) {
        inExpiryTransaction(() -> assertEquals(expectedRemoved, adapter.removeExpiresAt(limit), "정리 상한=" + limit));
        assertExpiryState(adapter, entityType, expectedExpired);
    }

    private void assertExpiryState(
            CmSolidCacheRepository<?> adapter,
            Class<? extends AbstractSolidCacheEntity> entityType,
            long expectedExpired) {
        // 읽기 경로에서 숨겨진 만료 행도 실제로 남아 있는지 만료 시각을 직접 조회한다.
        List<Long> expirations = entityManager
                .createQuery("SELECT e.expiresAt FROM " + entityType.getSimpleName() + " e", Long.class)
                .getResultList();
        long now = System.currentTimeMillis();
        long expiredCount = expirations.stream()
                .filter((Long expiresAt) -> expiresAt != null && expiresAt < now)
                .count();
        assertEquals(expectedExpired, expiredCount);
        assertEquals(expectedExpired + 2L, expirations.size());
        assertTrue(expirations.contains(FUTURE_EXPIRY), "미만료 시각이 보존되어야 한다.");
        assertTrue(expirations.contains(null), "영구 항목의 만료 시각은 null이어야 한다.");
        assertArrayEquals(bytes(VALUE), adapter.getValueByKey(FUTURE_KEY));
        assertArrayEquals(bytes(VALUE), adapter.getValueByKey(PERMANENT_KEY));
    }

    /** 프록시 없이 호출하는 저장·정리 작업의 트랜잭션을 열고, 대량 변경 뒤 1차 캐시를 비운다. */
    private void inExpiryTransaction(Runnable action) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            action.run();
            transaction.commit();
        } finally {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            clearContext();
        }
    }

    /** 로컬 5분과 공유 1분·10분을 같은 시계에서 구분하고 양쪽의 명시적 무효화를 확인한다. */
    @Test
    void localAndSharedLifetimes() {
        java.util.concurrent.atomic.AtomicLong millis = new java.util.concurrent.atomic.AtomicLong(CUTOFF);
        com.nowone.cm.cache.impl.DefaultCmCache<String> local =
                new com.nowone.cm.cache.impl.DefaultCmCache<>(com.github.benmanes.caffeine.cache.Caffeine.newBuilder()
                        .ticker(() -> millis.get() * 1_000_000L)
                        .expireAfterWrite(java.time.Duration.ofMinutes(5))
                        .build());
        inExpiryTransaction(() -> {
            saveWithExpiry(solidCacheAdapter, ShareSolidCacheEntity.class, 1L, KEY, CUTOFF + 60_000L);
            saveWithExpiry(solidCacheAdapter, ShareSolidCacheEntity.class, 2L, FUTURE_KEY, CUTOFF + 600_000L);
        });
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenAnswer(call -> millis.get());
            local.put(KEY, VALUE);
            assertArrayEquals(bytes(VALUE), solidCacheAdapter.getValueByKey(KEY));
            millis.addAndGet(60_000L);
            assertNull(solidCacheAdapter.getValueByKey(KEY));
            assertEquals(VALUE, local.get(KEY).orElseThrow());
            millis.addAndGet(240_000L);
            assertTrue(local.get(KEY).isEmpty());
            assertArrayEquals(bytes(VALUE), solidCacheAdapter.getValueByKey(FUTURE_KEY));
            local.put(FUTURE_KEY, VALUE);
            local.remove(FUTURE_KEY);
            inExpiryTransaction(() -> solidCacheAdapter.removeByKey(FUTURE_KEY));
            assertTrue(local.get(FUTURE_KEY).isEmpty());
            assertNull(solidCacheAdapter.getValueByKey(FUTURE_KEY));
        }
    }
}
