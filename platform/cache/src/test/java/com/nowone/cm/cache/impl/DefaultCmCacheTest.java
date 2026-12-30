package com.nowone.cm.cache.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DefaultCmCache")
class DefaultCmCacheTest {

    @Test
    @DisplayName("put → get 정상 동작")
    void putAndGet() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();

        cache.put("k", "v");

        assertThat(cache.get("k")).contains("v");
    }

    @Test
    @DisplayName("null key/value는 조용히 무시된다 (인터페이스 계약)")
    void nullPutIsIgnored() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();

        cache.put(null, "v");
        cache.put("k", null);

        assertThat(cache.get(null)).isEmpty();
        assertThat(cache.get("k")).isEmpty();
    }

    @Test
    @DisplayName("remove 후 get은 empty를 반환한다")
    void removeThenGet() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();

        cache.put("k", "v");
        cache.remove("k");

        assertThat(cache.get("k")).isEmpty();
    }

    @Test
    @DisplayName("clear는 모든 항목을 제거한다")
    void clearRemovesAll() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();
        cache.put("a", "1");
        cache.put("b", "2");

        cache.clear();

        assertThat(cache.get("a")).isEmpty();
        assertThat(cache.get("b")).isEmpty();
        assertThat(cache.keys()).isEmpty();
    }

    @Test
    @DisplayName("keys()는 현재 저장된 키 집합의 unmodifiable view를 반환한다")
    void keysReturnsCurrentKeySet() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();
        cache.put("a", "1");
        cache.put("b", "2");

        Set<String> keys = cache.keys();

        assertThat(keys).containsExactlyInAnyOrder("a", "b");

        // 외부 수정은 영향이 없어야 한다 (unmodifiable)
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> keys.add("c"));
    }

    @Test
    @DisplayName("0 이하의 cacheTime/maxSize는 기본값으로 fallback된다 (경고 로그)")
    void invalidParamsFallbackToDefaults() {
        DefaultCmCache<String> cache = new DefaultCmCache<>(0, 0);

        assertThat(cache.getCacheTime()).isEqualTo(60L);
        assertThat(cache.getMaxSize()).isEqualTo(1000);
    }

    @Test
    @DisplayName("getOrLoad: 캐시 hit 시 loader를 호출하지 않는다")
    void getOrLoadHitDoesNotInvokeLoader() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();
        cache.put("k", "cached");

        AtomicInteger calls = new AtomicInteger();
        Optional<String> result = cache.getOrLoad("k", key -> {
            calls.incrementAndGet();
            return Optional.of("loaded");
        });

        assertThat(result).contains("cached");
        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("getOrLoad: 캐시 miss 시 loader를 호출하고 결과를 캐시한다")
    void getOrLoadMissLoadsAndCaches() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();

        Optional<String> result = cache.getOrLoad("k", key -> Optional.of("loaded"));

        assertThat(result).contains("loaded");
        // 다음 호출은 캐시 hit
        Optional<String> second = cache.getOrLoad("k", key -> {
            throw new AssertionError("loader should not be called on hit");
        });
        assertThat(second).contains("loaded");
    }

    @Test
    @DisplayName("getOrLoad: loader가 empty를 반환하면 캐시하지 않고 empty를 반환한다")
    void getOrLoadEmptyResultIsNotCached() {
        DefaultCmCache<String> cache = new DefaultCmCache<>();
        AtomicInteger calls = new AtomicInteger();

        Optional<String> first = cache.getOrLoad("k", key -> {
            calls.incrementAndGet();
            return Optional.empty();
        });
        Optional<String> second = cache.getOrLoad("k", key -> {
            calls.incrementAndGet();
            return Optional.empty();
        });

        assertThat(first).isEmpty();
        assertThat(second).isEmpty();
        // negative caching이 적용되지 않아 loader가 두 번 모두 호출된다
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("getOrLoad: 동일 키에 대한 동시 호출은 loader를 단 한 번만 실행한다 (Caffeine single-flight)")
    void getOrLoadSingleFlightUnderConcurrency() throws InterruptedException {
        DefaultCmCache<String> cache = new DefaultCmCache<>();

        int threadCount = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        AtomicInteger loaderCalls = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);

        try {
            for (int i = 0; i < threadCount; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        cache.getOrLoad("hot-key", key -> {
                            loaderCalls.incrementAndGet();
                            // 첫 호출을 명확히 single-flight로 만들기 위한 약간의 지연
                            try {
                                Thread.sleep(50);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                            return Optional.of("loaded-once");
                        });
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }

            start.countDown();
            assertThat(done.await(5, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
        }

        // single-flight가 작동했다면 loader는 정확히 1번만 호출되었어야 한다
        assertThat(loaderCalls.get())
                .as("loader should be invoked exactly once thanks to Caffeine single-flight")
                .isEqualTo(1);
        assertThat(cache.get("hot-key")).contains("loaded-once");
    }

    private static void await(java.util.function.BooleanSupplier condition, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
