package com.nowone.cm.cache.abst;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.github.benmanes.caffeine.cache.Cache;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@DisplayName("캐시 무효화 실패 로그의 민감정보 보호")
class AbstractBaseCaffeineCacheLoggingTest {

    /**
     * 공개 remove 호출에서 키를 포함한 예외가 발생해도 호출자는 예외를 받지 않는다.
     * 로그에는 고정 메시지와 예외 클래스명만 전달하며, 추가 호출을 금지하여
     * 합성 키·원문 메시지·Throwable 객체가 별도 로그로 노출되는 회귀도 탐지한다.
     */
    @Test
    @DisplayName("삭제 실패는 전파하지 않고 키와 예외 원문 대신 예외 클래스명만 기록한다")
    void removeFailureLogsOnlyExceptionType() {
        String key = "synthetic-private-cache-key";
        RuntimeException failure = new IllegalStateException("합성 키 무효화 실패: " + key);
        Cache<String, String> cache = mock();
        Logger logger = mock(Logger.class);
        doThrow(failure).when(cache).invalidate(key);

        // 정적 목은 테스트 캐시 생성과 호출 동안만 유지하여 다른 테스트의 로거에 영향을 주지 않는다.
        try (MockedStatic<LoggerFactory> loggerFactory = mockStatic(LoggerFactory.class)) {
            loggerFactory.when(() -> LoggerFactory.getLogger(TestCache.class)).thenReturn(logger);
            TestCache testCache = new TestCache(cache);

            assertThatCode(() -> testCache.remove(key)).doesNotThrowAnyException();

            verify(cache).invalidate(key);
            verify(logger).error("Failed to invalidate cache entry. exception={}", "IllegalStateException");
            verifyNoMoreInteractions(logger);
        }
    }

    /** 실제 Caffeine이나 외부 시스템 없이 무효화 실패만 제어하는 테스트 대역이다. */
    private static final class TestCache extends AbstractBaseCaffeineCache<String> {

        private final Cache<String, String> cache;

        private TestCache(Cache<String, String> cache) {
            this.cache = cache;
        }

        /** 공개 캐시 연산이 사용하는 제어 가능한 캐시를 반환한다. */
        @Override
        protected Cache<String, String> getCache() {
            return cache;
        }
    }
}
