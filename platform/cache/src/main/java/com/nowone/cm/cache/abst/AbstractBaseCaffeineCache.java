package com.nowone.cm.cache.abst;

import com.github.benmanes.caffeine.cache.Cache;
import com.nowone.cm.cache.CmCache;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractBaseCaffeineCache<T> implements CmCache<T> {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected static final long DEFAULT_CACHE_TIME_SECONDS = 60L;
    protected static final int DEFAULT_MAX_SIZE = 1000;

    protected final long cacheTime; // 최대 유지 시간
    protected final int maxSize;
    protected final Function<String, T> loader;

    public AbstractBaseCaffeineCache() {
        this(DEFAULT_CACHE_TIME_SECONDS, DEFAULT_MAX_SIZE, null);
    }

    public AbstractBaseCaffeineCache(long cacheTime) {
        this(cacheTime, DEFAULT_MAX_SIZE, null);
    }

    public AbstractBaseCaffeineCache(long cacheTime, int maxSize) {
        this(cacheTime, maxSize, null);
    }

    /**
     * 외부 설정을 그대로 사용하는 생성자. {@code cacheTime}과 {@code maxSize}가
     * {@code 0} 이하이면 경고 로그와 함께 기본값으로 fallback한다.
     */
    public AbstractBaseCaffeineCache(long cacheTime, int maxSize, Function<String, T> loader) {
        this.cacheTime = resolveCacheTime(cacheTime);
        this.maxSize = resolveMaxSize(maxSize);
        this.loader = loader;
    }

    /**
     * 외부 캐시의 쓰기 만료 시간(초)과 크기 제한을 읽는다.
     * 정책이 없으면 -1이며, int 범위를 넘는 크기 제한도 -1로 표시한다.
     * 조회값은 주입 시점의 설정이다.
     */
    protected AbstractBaseCaffeineCache(Cache<String, T> cache) {
        Objects.requireNonNull(cache, "cache must not be null");
        this.cacheTime = cache.policy()
                .expireAfterWrite()
                .map(policy -> policy.getExpiresAfter(TimeUnit.SECONDS))
                .orElse(-1L);
        long maximum = cache.policy()
                .eviction()
                .filter(policy -> !policy.isWeighted())
                .map(policy -> policy.getMaximum())
                .orElse(-1L);
        this.maxSize = maximum <= Integer.MAX_VALUE ? (int) maximum : -1;
        this.loader = null;
    }

    protected abstract Cache<String, T> getCache();

    private long resolveCacheTime(long requested) {
        if (requested > 0) {
            return requested;
        }
        logger.warn("Invalid cacheTime={}s; falling back to default {}s.", requested, DEFAULT_CACHE_TIME_SECONDS);
        return DEFAULT_CACHE_TIME_SECONDS;
    }

    private int resolveMaxSize(int requested) {
        if (requested > 0) {
            return requested;
        }
        logger.warn("Invalid maxSize={}; falling back to default {}.", requested, DEFAULT_MAX_SIZE);
        return DEFAULT_MAX_SIZE;
    }

    public long getCacheTime() {
        return this.cacheTime;
    }

    public int getMaxSize() {
        return this.maxSize;
    }

    @Override
    public void put(String key, T value) {
        if (key == null || value == null) {
            return;
        }
        getCache().put(key, value);
    }

    /**
     * Caffeine {@code cache.get(key, mappingFunction)}을 활용한 single-flight Read-Through.
     *
     * <p>동일 키에 대해 수십~수백 개의 스레드가 동시에 호출되어도 mappingFunction은
     * <strong>단 한 번만</strong> 실행되고, 나머지 스레드는 결과를 대기한다. 이를 통해
     * 상위(예: 분산 캐시)로의 thundering-herd 요청을 차단한다.
     *
     * <p>loader가 null을 반환하면
     * Caffeine은 null 값을 캐시하지 않으므로 genuine miss는 다음 호출에서 loader가 재실행된다.
     */
    @Override
    public Optional<T> get(String key) {
        if (key == null) {
            return Optional.empty();
        }

        if (loader != null) {
            T loaded = getCache().get(key, k -> loader.apply(k));

            return Optional.ofNullable(loaded);
        }

        return Optional.ofNullable(this.getCache().getIfPresent(key));
    }

    /**
     * 기존 조회 및 로더 정책을 우선 적용하고, 부재 시 전달받은 로더를 원자적으로 실행한다.
     * 빈 결과는 저장하지 않으므로 이후 호출에서 다시 로딩할 수 있다.
     */
    @Override
    public Optional<T> getOrLoad(String key, Function<String, Optional<T>> fallbackLoader) {
        if (key == null) {
            return Optional.empty();
        }
        Objects.requireNonNull(fallbackLoader, "loader must not be null");
        Optional<T> cached = get(key);
        if (cached.isPresent()) {
            return cached;
        }
        return Optional.ofNullable(
                getCache().get(key, k -> fallbackLoader.apply(k).orElse(null)));
    }

    @Override
    public Set<String> keys() {
        return Collections.unmodifiableSet(getCache().asMap().keySet());
    }

    @Override
    public void remove(String key) {
        if (key == null) {
            return;
        }
        try {
            getCache().invalidate(key);
        } catch (RuntimeException e) {
            logger.error(
                    "Failed to invalidate cache entry. exception={}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public void clear() {
        try {
            getCache().invalidateAll();
        } catch (RuntimeException e) {
            logger.error("Failed to invalidate all cache entries.", e);
        }
    }

    @Override
    public void cleanUp() {
        try {
            getCache().cleanUp();
        } catch (RuntimeException e) {
            logger.error("Failed to clean up cache.", e);
        }
    }
}
