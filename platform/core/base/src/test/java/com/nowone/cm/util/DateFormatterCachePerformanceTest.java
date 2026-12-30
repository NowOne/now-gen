package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

@TestMethodOrder(OrderAnnotation.class)
class DateFormatterCachePerformanceTest {

    private static final LocalDateTime REFERENCE = LocalDateTime.of(2026, 12, 2, 13, 0);
    private static final String BASE_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private static final String BASE_TEXT = "2026-12-02 13:00:00";
    private static final int CACHE_LIMIT = 128;

    @Test
    @Order(1)
    void observesFixedPatterns() throws ReflectiveOperationException {
        observe("fixed", "-fixed", 8, 125);
    }

    @Test
    @Order(2)
    void observesUniquePatterns() throws ReflectiveOperationException {
        observe("unique", "-p", 1_000, 1);
    }

    @Test
    @Order(3)
    void keepsCacheBoundedDuringConcurrentUse() throws Exception {
        Map<?, ?> cache = formatterCache();
        List<Future<?>> tasks = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            for (int worker = 0; worker < 4; worker++) {
                String prefix = "-parallel-" + worker + "-";
                tasks.add(executor.submit(() -> {
                    for (int i = 0; i < CACHE_LIMIT; i++) {
                        String suffix = prefix + i;
                        String pattern = BASE_PATTERN + "'" + suffix + "'";
                        assertEquals(BASE_TEXT + suffix, DateUtil.toStr(REFERENCE, pattern));
                        assertEquals(REFERENCE, DateUtil.toLocalDateTime(BASE_TEXT + suffix, pattern));
                        // 캐시와 같은 모니터로 관찰하여 다른 작업의 등록·퇴거와 경합하지 않는다.
                        synchronized (cache) {
                            assertTrue(cache.size() <= CACHE_LIMIT);
                        }
                    }
                }));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        assertEquals(CACHE_LIMIT, cache.size());
    }

    private static void observe(String scenario, String prefix, int patternCount, int repetitions)
            throws ReflectiveOperationException {
        String[] patterns = new String[patternCount];
        String[] expectedTexts = new String[patternCount];
        for (int i = 0; i < patternCount; i++) {
            // 인용된 접미사는 날짜·시간의 의미를 바꾸지 않으면서 고유 키를 만든다.
            String suffix = prefix + String.format(Locale.ROOT, "%04d", i);
            patterns[i] = BASE_PATTERN + "'" + suffix + "'";
            expectedTexts[i] = BASE_TEXT + suffix;
        }

        Map<?, ?> cache = formatterCache();
        int before = cache.size();
        long start = System.nanoTime();
        for (int iteration = 0; iteration < repetitions; iteration++) {
            for (int i = 0; i < patternCount; i++) {
                String formatted = DateUtil.toStr(REFERENCE, patterns[i]);
                assertEquals(expectedTexts[i], formatted, patterns[i]);
                assertEquals(REFERENCE, DateUtil.toLocalDateTime(formatted, patterns[i]), patterns[i]);
            }
        }
        long elapsedNanos = System.nanoTime() - start;

        // 기준선과 동일한 구간의 시간 및 엔트리 수를 먼저 기록한다. 리플렉션은 관찰에만 사용한다.
        int after = cache.size();
        System.out.printf(
                "OBS cache-entries scenario=%s before=%d after=%d delta=%d round-trips=%d elapsed-nanos=%d%n",
                scenario, before, after, after - before, patternCount * repetitions, elapsedNanos);
        assertTrue(after <= CACHE_LIMIT);
        if (patternCount > CACHE_LIMIT) {
            verifyEviction(cache, patterns, expectedTexts);
        }
    }

    private static void verifyEviction(Map<?, ?> cache, String[] patterns, String[] expectedTexts) {
        int oldestRetained = patterns.length - CACHE_LIMIT;
        // 순차 사용 뒤에는 마지막 128개만 남고, 가장 오래 접근하지 않은 키가 첫 번째다.
        assertEquals(List.of(patterns).subList(oldestRetained, patterns.length), new ArrayList<>(cache.keySet()));

        String refreshedPattern = patterns[oldestRetained];
        Object originalFormatter = Map.copyOf(cache).get(refreshedPattern);
        String refreshedText = DateUtil.toStr(REFERENCE, refreshedPattern);
        assertEquals(expectedTexts[oldestRetained], refreshedText);
        for (int i = 0; i < CACHE_LIMIT - 1; i++) {
            // 다른 패턴의 삽입만으로 기존 항목이 밀려나도 재접근한 항목은 남아야 한다.
            DateUtil.toStr(REFERENCE, BASE_PATTERN + "'-eviction-" + i + "'");
        }
        assertSame(originalFormatter, Map.copyOf(cache).get(refreshedPattern));

        // 한 항목을 더 넣으면 재접근했던 키도 퇴거된다. 다시 컴파일해도 결과는 같다.
        DateUtil.toStr(REFERENCE, BASE_PATTERN + "'-eviction-final'");
        assertFalse(cache.containsKey(refreshedPattern));
        assertEquals(refreshedText, DateUtil.toStr(REFERENCE, refreshedPattern));
        assertEquals(REFERENCE, DateUtil.toLocalDateTime(refreshedText, refreshedPattern));
        assertEquals(CACHE_LIMIT, cache.size());

        List<?> keysBeforeInvalidPattern = new ArrayList<>(cache.keySet());
        String invalidPattern = "yyyy-MM-dd'";
        assertThrowsExactly(IllegalArgumentException.class, () -> DateUtil.toStr(REFERENCE, invalidPattern));
        assertThrowsExactly(IllegalArgumentException.class, () -> DateUtil.toLocalDateTime("", invalidPattern));
        assertEquals(CACHE_LIMIT, cache.size());
        assertEquals(keysBeforeInvalidPattern, new ArrayList<>(cache.keySet()));
    }

    private static Map<?, ?> formatterCache() throws ReflectiveOperationException {
        Field field = DateUtil.class.getDeclaredField("FORMATTER_CACHE");
        field.setAccessible(true);
        return (Map<?, ?>) field.get(null);
    }
}
