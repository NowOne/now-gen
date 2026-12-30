package com.nowone.cm.cache.impl;

import com.github.benmanes.caffeine.cache.LoadingCache;
import com.nowone.cm.cache.abst.AbstractCaffeineLoadingCache;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;

/**
 * Caffeine 기반의 기본 캐시 구현체.
 * 반드시 loader function이 있어야 한다.
 *
 */
public class DefaultLoadingCache<T> extends AbstractCaffeineLoadingCache<T> {

    public DefaultLoadingCache(Function<String, T> loader, ExecutorService cacheExecutor) {
        super(loader, cacheExecutor);
    }

    public DefaultLoadingCache(
            long cacheTime, long refreshTime, int maxSize, Function<String, T> loader, ExecutorService cacheExecutor) {
        super(cacheTime, refreshTime, maxSize, loader, cacheExecutor);
    }

    public DefaultLoadingCache(LoadingCache<String, T> loadingCache) {
        super(loadingCache);
    }
}
