package com.nowone.web.mvc.spring.config;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmCacheManager;
import com.nowone.cm.cache.impl.DefaultCacheManager;
import java.util.HashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;

public abstract class AbstractCacheConfig {

    /**
     * 자식 클래스에서 상속 받아서 필요한 케시를 추가해 준다.
     * @return
     */
    protected Map<String, CmCache<?>> initCache() {
        Map<String, CmCache<?>> cacheMap = new HashMap<>();

        return cacheMap;
    }

    @Bean("defaultCacheManager")
    protected CmCacheManager defaultCacheManager() {

        CmCacheManager cacheManager = new DefaultCacheManager();
        Map<String, CmCache<?>> cacheMap = initCache();

        if (cacheMap != null) {
            cacheMap.forEach(cacheManager::put);
        }

        return cacheManager;
    }
}
