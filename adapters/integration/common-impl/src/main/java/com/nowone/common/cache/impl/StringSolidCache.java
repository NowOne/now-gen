package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractLocalSolidCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Value;

// @Component("stringSolidCache")
public class StringSolidCache extends AbstractLocalSolidCache<String> {

    public StringSolidCache(
            ShareSolidCacheInterService solidCacheService,
            @Value("${soild.cache.str.seconds:60}") long cacheTime,
            @Value("${soild.cache.str.refreshTime:55}") long refreshTime,
            @Value("${soild.cache.str.max.size:1000}") int maxSize,
            @Value("${soild.cache.str.solid.seconds:300}") long solidCacheTime,
            ExecutorService cacheExecutor) {

        super(
                solidCacheService,
                "CMM_STR_SOLID_CACHE",
                String.class,
                cacheTime,
                refreshTime,
                maxSize,
                solidCacheTime,
                cacheExecutor);
    }
}
