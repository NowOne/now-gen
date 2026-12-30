package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractSolidCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import org.springframework.beans.factory.annotation.Value;

public class DefaultSolidCache<T> extends AbstractSolidCache<T> {

    private final String group;

    private final Class<T> clazz;

    public DefaultSolidCache(
            ShareSolidCacheInterService solidCacheService,
            String group,
            Class<T> clazz,
            @Value("${soild.cache.cm.string.seconds:0}") long cacheTime) {
        super(solidCacheService, cacheTime);

        this.group = group;
        this.clazz = clazz;
    }

    @Override
    public String getGroup() {
        return group;
    }

    @Override
    protected Class<T> getClazz() {
        return clazz;
    }
}
