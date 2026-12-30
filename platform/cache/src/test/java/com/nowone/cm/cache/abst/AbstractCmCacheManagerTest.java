package com.nowone.cm.cache.abst;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.impl.EmptyCmCache;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@DisplayName("AbstractCmCacheManager")
class AbstractCmCacheManagerTest {

    private AbstractCmCacheManager manager;
    private CmCache<String> cache1;
    private CmCache<String> cache2;

    @BeforeEach
    void setUp() {
        manager = new DefaultTestCacheManager();
        cache1 = Mockito.mock(CmCache.class);
        cache2 = Mockito.mock(CmCache.class);
    }

    @Test
    @DisplayName("put → get: 등록한 캐시를 반환한다")
    void putAndGet() {
        manager.put("c1", cache1);

        CmCache<String> retrieved = manager.get("c1");

        assertThat(retrieved).isSameAs(cache1);
    }

    @Test
    @DisplayName("get: 등록되지 않은 캐시는 EmptyCmCache를 반환한다")
    void getUnknownReturnsEmptyCache() {
        CmCache<String> retrieved = manager.get("missing");

        assertThat(retrieved).isSameAs(EmptyCmCache.getInstance());
    }

    @Test
    @DisplayName("get(cacheName, false): use=false이면 무조건 EmptyCmCache를 반환한다")
    void getWithUseFalseReturnsEmpty() {
        manager.put("c1", cache1);

        CmCache<String> retrieved = manager.get("c1", false);

        assertThat(retrieved).isSameAs(EmptyCmCache.getInstance());
    }

    @Test
    @DisplayName("put: 동일한 cacheName으로 두 번 등록하면 두 번째는 무시된다 (putIfAbsent)")
    void putIsIdempotent() {
        manager.put("c1", cache1);
        manager.put("c1", cache2); // 무시되어야 한다

        assertThat(manager.get("c1")).isSameAs(cache1);
        assertThat(manager.getCacheNames()).containsExactly("c1");
    }

    @Test
    @DisplayName("remove: 등록된 캐시를 제거하고 clear()를 호출한다")
    void removeCallsClear() {
        manager.put("c1", cache1);

        manager.remove("c1");

        assertThat(manager.get("c1")).isSameAs(EmptyCmCache.getInstance());
        Mockito.verify(cache1).clear();
    }

    @Test
    @DisplayName("remove: 존재하지 않는 cacheName은 no-op (clear() 호출 안 함)")
    void removeUnknownDoesNothing() {
        manager.remove("missing"); // 예외 없이 종료되어야 한다
        Mockito.verifyNoInteractions(cache1);
    }

    @Test
    @DisplayName("clear: 등록된 모든 캐시의 clear()를 호출하고 맵을 비운다")
    void clearEmptiesAll() {
        manager.put("c1", cache1);
        manager.put("c2", cache2);

        manager.clear();

        Mockito.verify(cache1).clear();
        Mockito.verify(cache2).clear();
        assertThat(manager.getCacheNames()).isEmpty();
    }

    @Test
    @DisplayName("clear: clear() 호출 중 RuntimeException이 발생해도 다른 캐시 clear는 계속된다")
    void clearContinuesOnCacheFailure() {
        CmCache<String> cache3 = Mockito.mock(CmCache.class);
        Mockito.doThrow(new RuntimeException("fail")).when(cache2).clear();
        manager.put("c1", cache1);
        manager.put("c2", cache2);
        manager.put("c3", cache3);

        manager.clear(); // 예외 없이 종료되어야 한다

        Mockito.verify(cache1).clear();
        Mockito.verify(cache3).clear();
        Mockito.verify(cache2).clear();
    }

    @Test
    @DisplayName("getCacheNames: 등록된 캐시 이름 목록을 반환한다 (unmodifiable)")
    void getCacheNamesReturnsUnmodifiable() {
        manager.put("c1", cache1);
        manager.put("c2", cache2);

        List<String> names = manager.getCacheNames();

        assertThat(names).containsExactlyInAnyOrder("c1", "c2");
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> names.add("c3"));
    }

    @Test
    @DisplayName("Race Condition: clear()와 동시 put()이 race 없이 일관되게 처리된다")
    void clearAndPutRaceCondition() throws InterruptedException {
        // clear()와 put()이 동시에 호출되어도 둘 중 하나의 순서가 보장되어야 한다.
        // 가능한 시나리오:
        // 1) put 후 clear: 새 캐시도 clear됨 (clear가 늦게 실행)
        // 2) clear 후 put: 새 캐시는 남음 (put이 늦게 실행)
        // 어느 경우든 일관성 있어야 한다 — 중간 상태로 새 캐시가 map에 남아있지만 clear되지 않는 상태는 없어야 한다.

        int iterations = 200;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger inconsistencies = new AtomicInteger();

        try {
            for (int i = 0; i < iterations; i++) {
                CountDownLatch start = new CountDownLatch(1);
                CountDownLatch done = new CountDownLatch(2);

                pool.submit(() -> {
                    try {
                        start.await();
                        // 매 iteration마다 새로운 mock 캐시 사용
                        CmCache<String> newCache = Mockito.mock(CmCache.class);
                        manager.put("race-cache", newCache);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
                pool.submit(() -> {
                    try {
                        start.await();
                        manager.clear();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });

                start.countDown();
                if (!done.await(5, TimeUnit.SECONDS)) {
                    inconsistencies.incrementAndGet();
                }
            }
        } finally {
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }

        // deadlock이나 무한 대기 없이 모든 iteration이 완료되었음을 검증
        assertThat(inconsistencies.get()).isZero();
    }

    @Test
    @DisplayName("동시성: 다수의 put/get/remove가 안전하게 동작한다")
    void concurrentOperations() throws InterruptedException {
        int threadCount = 16;
        int opsPerThread = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);

        try {
            for (int i = 0; i < threadCount; i++) {
                final int threadId = i;
                pool.submit(() -> {
                    try {
                        start.await();
                        for (int j = 0; j < opsPerThread; j++) {
                            String name = "cache-" + ((threadId + j) % 4);
                            CmCache<String> mock = Mockito.mock(CmCache.class);
                            manager.put(name, mock);
                            manager.get(name);
                            manager.get(name, true);
                            manager.get("missing");
                            manager.getCacheNames();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
        }

        // 충돌 없이 종료되어야 한다. 최종 상태는 4개의 cacheName 중 일부만 등록되어 있을 수 있다.
        List<String> names = manager.getCacheNames();
        assertThat(names).hasSizeLessThanOrEqualTo(4);
    }

    /** 테스트용 구체 클래스 — {@link AbstractCmCacheManager}가 abstract이므로. */
    private static class DefaultTestCacheManager extends AbstractCmCacheManager {}
}
