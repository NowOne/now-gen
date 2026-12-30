package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractLocalSolidCache;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Value;

// @Component("hrUserSolidCache")
public class HrUserSolidCache extends AbstractLocalSolidCache<HrUser.DTO> {

    public HrUserSolidCache(
            ShareSolidCacheInterService solidCacheService,
            @Value("${soild.cache.hr.user.seconds:60}") long cacheTime,
            @Value("${soild.cache.hr.user.refreshTime:55}") long refreshTime,
            @Value("${soild.cache.hr.user.max.size:1000}") int maxSize,
            @Value("${soild.cache.hr.user.solid.seconds:300}") long solidCacheTime,
            ExecutorService cacheExecutor) {

        super(
                solidCacheService,
                "HR_USER",
                HrUser.DTO.class,
                cacheTime,
                refreshTime,
                maxSize,
                solidCacheTime,
                cacheExecutor);
    }
}
