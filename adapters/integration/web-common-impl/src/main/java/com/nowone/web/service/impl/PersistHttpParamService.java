package com.nowone.web.service.impl;

import com.nowone.share.inter.SharePersistCacheInterService;
import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpParamService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("persistHttpParamService")
public class PersistHttpParamService extends AbstractHttpParamService {

    protected final SharePersistCacheInterService sharePersistCacheInterService;

    protected final long ttlMillis; // ttl miliseconds

    public PersistHttpParamService(
            SharePersistCacheInterService sharePersistCacheInterService,
            @Value("${http.param.persist.cache.ttlseconds:600}") long ttlSeconds) {
        this.sharePersistCacheInterService = sharePersistCacheInterService;

        if (ttlSeconds < 1) {
            ttlSeconds = 600L;
        }

        this.ttlMillis = ttlSeconds * 1000;
    }

    @Override
    protected boolean isUseCache() {
        return true;
    }

    @Override
    protected String getCache(String cacheGroupId, String name) {
        return sharePersistCacheInterService.get(cacheGroupId, name);
    }

    @Override
    protected void setCache(String cacheGroupId, String name, String value) {
        sharePersistCacheInterService.set(cacheGroupId, name, value, ttlMillis);
    }

    @Override
    protected void removeCache(String cacheGroupId) {
        sharePersistCacheInterService.remove(cacheGroupId);
    }

    @Override
    protected String removeCacheAndGet(String cacheGroupId, String name) {
        return sharePersistCacheInterService.removeAndGet(cacheGroupId, name);
    }

    @Override
    protected void removeCache(String cacheGroupId, String name) {
        sharePersistCacheInterService.remove(cacheGroupId, name);
    }
}
