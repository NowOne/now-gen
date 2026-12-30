package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractLocalSolidCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Value;

public class DefaultLocalSolidCache<T> extends AbstractLocalSolidCache<T> {

    public DefaultLocalSolidCache(
            ShareSolidCacheInterService solidCacheService,
            String group,
            Class<T> clazz,
            @Value("${soild.cache.cm.solid.seconds:60}") long cacheTime,
            @Value("${soild.cache.cm.solid.refreshTime:55}") long refreshTime,
            @Value("${soild.cache.cm.solid.max.size:1000}") int maxSize,
            @Value("${soild.cache.cm.solid.solid.seconds:300}") long solidCacheTime,
            ExecutorService cacheExecutor) {
        super(solidCacheService, group, clazz, cacheTime, refreshTime, maxSize, solidCacheTime, cacheExecutor);
    }
}
