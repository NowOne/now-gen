package com.nowone.common.abst;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.Optional;

public abstract class AbstractSolidCache<T> implements CmSolidCache<T> {

    protected final ShareSolidCacheInterService shareSolidCacheService;

    protected final Long cacheTime; // 초단위

    public AbstractSolidCache(ShareSolidCacheInterService shareSolidCacheService, long cacheTime) {
        this.shareSolidCacheService = shareSolidCacheService;
        this.cacheTime = cacheTime > 0 ? cacheTime : null;
    }

    /**
     * group 이름
     * @return
     */
    public abstract String getGroup();

    protected abstract Class<T> getClazz();

    @Override
    public void put(String key, T value) {

        Long miliSeconds = cacheTime != null ? cacheTime * 1000 : null;

        shareSolidCacheService.put(key, value, miliSeconds, getGroup());
    }

    @Override
    public Optional<T> get(String key) {
        return shareSolidCacheService.get(key, getClazz());
    }

    @Override
    public void remove(String key) {
        shareSolidCacheService.evict(key);
    }

    @Override
    public void clear() {
        shareSolidCacheService.removeByGroup(getGroup());
    }

    @Override
    public void cleanUp() {
        // nothing todo
    }

    // SolidCache ======================================

    @Override
    public void put(String key, T value, long seconds) {

        String group = getGroup();
        put(key, value, seconds, group);
    }

    @Override
    public void put(String key, T value, String group) {

        if (group == null) group = getGroup();

        put(key, value, 0L, group);
    }

    @Override
    public void put(String key, T value, long seconds, String group) {

        if (seconds == 0L) {
            seconds = cacheTime;
        }

        Long miliSeconds = seconds * 1000;

        shareSolidCacheService.put(key, value, miliSeconds, group);
    }
}
