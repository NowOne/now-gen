package com.nowone.common.cache.impl;

import com.nowone.common.abst.AbstractLocalSolidCache;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.concurrent.ExecutorService;
import org.springframework.beans.factory.annotation.Value;

// @Component("corpCompanySolidCache")
public class CorpCompanySolidCache extends AbstractLocalSolidCache<CorpCompany.DTO> {

    public CorpCompanySolidCache(
            ShareSolidCacheInterService solidCacheService,
            @Value("${soild.cache.corp.company.seconds:60}") long cacheTime,
            @Value("${soild.cache.corp.company.refreshTime:55}") long refreshTime,
            @Value("${soild.cache.corp.company.max.size:1000}") int maxSize,
            @Value("${soild.cache.corp.company.solid.seconds:300}") long solidCacheTime,
            ExecutorService cacheExecutor) {
        super(
                solidCacheService,
                "CORP_COMPANY",
                CorpCompany.DTO.class,
                cacheTime,
                refreshTime,
                maxSize,
                solidCacheTime,
                cacheExecutor);
    }
}
