package com.nowone.cm.cache.abst;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmCacheManager;
import com.nowone.cm.cache.impl.EmptyCmCache;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@link CmCacheManager} 추상 골격 구현.
 */
public abstract class AbstractCmCacheManager implements CmCacheManager {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    /** 복합 연산(clear, registration condition 등)의 원자성을 보장하기 위한 락 */
    private final Object lock = new Object();

    private final Map<String, CmCache<?>> cacheMap = new ConcurrentHashMap<>();

    protected AbstractCmCacheManager() {}

    /**
     * Empty cache 반환 공통화.
     */
    @SuppressWarnings("unchecked")
    protected <T> CmCache<T> emptyCache() {
        return (CmCache<T>) EmptyCmCache.getInstance();
    }

    @Override
    public void put(String cacheName, CmCache<?> cache) {
        Objects.requireNonNull(cacheName, "cacheName must not be null");
        Objects.requireNonNull(cache, "cache must not be null");

        CmCache<?> previous;
        synchronized (lock) {
            previous = cacheMap.putIfAbsent(cacheName, cache);
        }

        if (previous == null) {
            logger.debug("Cache registered. cacheName={}", cacheName);
        } else {
            logger.debug("Cache already exists. registration skipped. cacheName={}", cacheName);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> CmCache<T> get(String cacheName, boolean use) {
        if (!use) {
            return emptyCache();
        }

        // Lock-free 읽기: ConcurrentHashMap의 성능 최적화 활용
        CmCache<?> cache = cacheMap.get(cacheName);
        if (cache == null) {
            return emptyCache();
        }
        return (CmCache<T>) cache;
    }

    @Override
    public <T> CmCache<T> get(String cacheName) {
        return get(cacheName, true);
    }

    @Override
    public void remove(String cacheName) {
        Objects.requireNonNull(cacheName, "cacheName must not be null");

        CmCache<?> removedCache;
        synchronized (lock) {
            removedCache = cacheMap.remove(cacheName);
        }

        if (removedCache == null) {
            logger.debug("Cache not found. remove skipped. cacheName={}", cacheName);
            return;
        }

        try {
            removedCache.clear();
            logger.debug("Cache removed and cleared. cacheName={}", cacheName);
        } catch (RuntimeException e) {
            logger.error("Failed to clear removed cache. cacheName={}", cacheName, e);
        }
    }

    @Override
    public void clear() {
        List<CmCache<?>> caches;
        synchronized (lock) {
            caches = new ArrayList<>(cacheMap.values());
            cacheMap.clear();
        }

        for (CmCache<?> cache : caches) {
            if (cache == null) {
                continue;
            }
            try {
                cache.clear();
            } catch (RuntimeException e) {
                logger.error("Failed to clear cache during manager clear.", e);
            }
        }

        logger.debug("All caches cleared. size={}", caches.size());
    }

    @Override
    public List<String> getCacheNames() {
        // 읽기 전용 뷰 스냅샷 생성
        return Collections.unmodifiableList(new ArrayList<>(cacheMap.keySet()));
    }
}
