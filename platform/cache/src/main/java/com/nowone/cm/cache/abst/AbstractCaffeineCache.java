package com.nowone.cm.cache.abst;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Scheduler;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public abstract class AbstractCaffeineCache<T> extends AbstractBaseCaffeineCache<T> {

    protected final Cache<String, T> cache;

    public AbstractCaffeineCache() {
        this(DEFAULT_CACHE_TIME_SECONDS, DEFAULT_MAX_SIZE, null);
    }

    public AbstractCaffeineCache(long cacheTime) {
        this(cacheTime, DEFAULT_MAX_SIZE, null);
    }

    public AbstractCaffeineCache(long cacheTime, int maxSize) {
        this(cacheTime, maxSize, null);
    }

    /**
     * 외부 설정을 그대로 사용하는 생성자. {@code cacheTime}과 {@code maxSize}가
     * {@code 0} 이하이면 경고 로그와 함께 기본값으로 fallback한다.
     */
    public AbstractCaffeineCache(long cacheTime, int maxSize, Function<String, T> loader) {
        super(cacheTime, maxSize, loader);

        this.cache = buildCache();
    }

    public AbstractCaffeineCache(Cache<String, T> cache) {
        super(cache);

        this.cache = cache;
    }

    @Override
    protected Cache<String, T> getCache() {
        return cache;
    }

    private Cache<String, T> buildCache() {

        Caffeine<Object, Object> builder = Caffeine.newBuilder()
                .scheduler(Scheduler.systemScheduler())
                .maximumSize(maxSize)
                .expireAfterWrite(cacheTime, TimeUnit.SECONDS)
                .recordStats();

        return builder.<String, T>build();
    }
}
