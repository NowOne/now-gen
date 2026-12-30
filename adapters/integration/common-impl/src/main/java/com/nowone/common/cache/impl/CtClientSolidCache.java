package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractLocalSolidCache;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Value;

// @Component("ctClientSolidCache")
public class CtClientSolidCache extends AbstractLocalSolidCache<CtClient.DTO> {

    public CtClientSolidCache(
            ShareSolidCacheInterService solidCacheService,
            @Value("${soild.cache.ct.client.seconds:60}") long cacheTime,
            @Value("${soild.cache.ct.client.refreshTime:55}") long refreshTime,
            @Value("${soild.cache.ct.client.max.size:1000}") int maxSize,
            @Value("${soild.cache.ct.client.solid.seconds:300}") long solidCacheTime,
            ExecutorService cacheExecutor) {

        super(
                solidCacheService,
                "CT_CLIENT",
                CtClient.DTO.class,
                cacheTime,
                refreshTime,
                maxSize,
                solidCacheTime,
                cacheExecutor);
    }
}
