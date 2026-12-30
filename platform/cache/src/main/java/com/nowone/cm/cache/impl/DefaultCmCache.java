package com.nowone.cm.cache.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.nowone.cm.cache.abst.AbstractCaffeineCache;
import java.util.function.Function;

/**
 * Caffeine 기반의 기본 캐시 구현체.
 *
 * <p>쓰기 만료(expireAfterWrite)와 사이즈 제한(maximumSize)을 통해 메모리 사용량을 제어한다.
 *
 * <p>주의 사항: <a href="https://medium.com/naverfinancial/%EB%8B%88%EB%93%A4%EC%9D%B4-caffeine-%EB%A7%9B%EC%9D%84-%EC%95%8C%EC%95%84-f02f868a6192">
 * Caffeine 내부 동작</a>
 *
 * @param <T> 캐시 값 타입
 */
public class DefaultCmCache<T> extends AbstractCaffeineCache<T> {

    public DefaultCmCache() {
        this(DEFAULT_CACHE_TIME_SECONDS, DEFAULT_MAX_SIZE, null);
    }

    public DefaultCmCache(long cacheTime) {
        this(cacheTime, DEFAULT_MAX_SIZE, null);
    }

    public DefaultCmCache(long cacheTime, int maxSize) {
        this(cacheTime, maxSize, null);
    }

    /**
     * 외부 설정을 그대로 사용하는 생성자. {@code cacheTime}과 {@code maxSize}가
     * {@code 0} 이하이면 경고 로그와 함께 기본값으로 fallback한다.
     */
    public DefaultCmCache(long cacheTime, int maxSize, Function<String, T> loader) {
        super(cacheTime, maxSize, loader);
    }

    /**
     * 외부에서 구성한 Caffeine 캐시를 사용한다.
     */
    public DefaultCmCache(Cache<String, T> cache) {
        super(cache);
    }
}
