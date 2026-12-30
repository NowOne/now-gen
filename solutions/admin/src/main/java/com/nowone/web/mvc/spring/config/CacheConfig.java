package com.nowone.web.mvc.spring.config;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.cache.impl.DefaultCmCache;
import com.nowone.cm.cache.impl.StringCmCache;
import com.nowone.common.cache.impl.CorpCompanySolidCache;
import com.nowone.common.cache.impl.CtClientSolidCache;
import com.nowone.common.cache.impl.DefaultLocalSolidCache;
import com.nowone.common.cache.impl.HrUserSolidCache;
import com.nowone.common.cache.impl.StringSolidCache;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration("cacheConfig")
@EnableConfigurationProperties(CacheConfig.SolidProperties.class)
public class CacheConfig extends AbstractCacheConfig {

    @ConfigurationProperties("solid")
    public record SolidProperties(Map<String, Long> cache) {
        public SolidProperties {
            cache = cache == null ? Map.of() : Map.copyOf(cache);
        }
    }

    private final ShareSolidCacheInterService shareSolidCacheInterService;
    private final Environment environment;
    private final SolidProperties solidProperties;

    public CacheConfig(
            Environment environment,
            ShareSolidCacheInterService shareSolidCacheInterService,
            SolidProperties solidProperties) {
        this.environment = environment;
        this.shareSolidCacheInterService = shareSolidCacheInterService;
        this.solidProperties = solidProperties;
    }

    @Bean(name = "cacheExecutorService")
    protected ExecutorService cacheExecutorService() {
        return Executors.newFixedThreadPool(4);
    }

    @Bean("cmObjectCache")
    protected CmCache<Object> cmObjectCache() {
        long cacheTime = environment.getProperty("now.cache.cm.object.seconds", Long.class, 300L);
        int maxSize = environment.getProperty("now.cache.cm.object.max.size", Integer.class, 1000);
        return new DefaultCmCache<>(cacheTime, maxSize);
    }

    @Bean("idToOidCache")
    protected StringCmCache idToOidCache() {
        long cacheTime = environment.getProperty("now.cache.it.to.oid.seconds", Long.class, 60L);
        int maxSize = environment.getProperty("now.cache.it.to.oid.max.size", Integer.class, 60);
        return new StringCmCache(cacheTime, maxSize);
    }

    @Bean("stringSolidCache")
    protected CmSolidCache<String> stringSolidCache() {
        return solid("str", StringSolidCache::new);
    }

    @Bean("corpCompanySolidCache")
    protected CmSolidCache<CorpCompany.DTO> corpCompanySolidCache() {
        return solid("corp.company", CorpCompanySolidCache::new);
    }

    @Bean("hrUserSolidCache")
    protected CmSolidCache<HrUser.DTO> hrUserSolidCache() {
        return solid("hr.user", HrUserSolidCache::new);
    }

    @Bean("ctClientSolidCache")
    protected CmSolidCache<CtClient.DTO> ctClientSolidCache() {
        return solid("ct.client", CtClientSolidCache::new);
    }

    @Bean("amRoleSolidCache")
    protected CmSolidCache<String> amRoleSolidCache() {
        return solid("am.role", AmConst.CacheKey.ROLE_LIST_PREFIX);
    }

    @Bean("amPermSolidCache")
    protected CmSolidCache<String> amPermSolidCache() {
        return solid("am.perm", AmConst.CacheKey.PERM_LIST_PREFIX);
    }

    @Bean("amMenuSolidCache")
    protected CmSolidCache<String> amMenuSolidCache() {
        return solid("am.menu", AmConst.CacheKey.MENU_LIST_PREFIX);
    }

    private CmSolidCache<String> solid(String name, String group) {
        return solid(
                name,
                (store, ttl, refresh, size, sharedTtl, executor) -> new DefaultLocalSolidCache<>(
                        store, group, String.class, ttl, refresh, size, sharedTtl, executor));
    }

    @FunctionalInterface
    private interface Factory<T> {
        /** 지정된 캐시 그룹에 로컬 만료·갱신 주기와 공유 저장소 만료를 각각 초 단위로 적용한다. */
        CmSolidCache<T> create(
                ShareSolidCacheInterService store,
                long cacheTime,
                long refreshTime,
                int maxSize,
                long solidCacheTime,
                ExecutorService executor);
    }

    private <T> CmSolidCache<T> solid(String name, Factory<T> factory) {
        long cacheTime = setting(name, "seconds", 60);
        long refreshTime = setting(name, "refreshTime", 55);
        int maxSize = Math.toIntExact(setting(name, "max.size", 60));
        long solidCacheTime = setting(name, "solid.seconds", 60);
        return factory.create(
                shareSolidCacheInterService, cacheTime, refreshTime, maxSize, solidCacheTime, cacheExecutorService());
    }

    private long setting(String name, String field, long fallback) {
        String key = name + "." + field;
        // 환경 변수의 Map 키는 바인딩 과정에서 소문자로 바뀐다.
        Map<String, Long> cache = solidProperties.cache();
        Long value = cache.getOrDefault(key, cache.get(key.toLowerCase(Locale.ROOT)));
        if (value != null) {
            return value;
        }
        // 예전 설정의 접두사 오타와 여는 중괄호도 기존 배포가 전환될 때까지 지원한다.
        for (String prefix : List.of("soild.cache.", "oild.cache.", "{soild.cache.", "{oild.cache.")) {
            Long legacy = environment.getProperty(prefix + key, Long.class);
            if (legacy != null) {
                return legacy;
            }
        }
        return fallback;
    }

    @Override
    protected Map<String, CmCache<?>> initCache() {
        // 인증용 등 개별 캐시가 일괄 관리 대상에 자동 등록되지 않도록 명시한다.
        return Map.of(
                "stringSolidCache", stringSolidCache(),
                "corpCompanySolidCache", corpCompanySolidCache(),
                "hrUserSolidCache", hrUserSolidCache(),
                "ctClientSolidCache", ctClientSolidCache(),
                "amRoleSolidCache", amRoleSolidCache(),
                "amPermSolidCache", amPermSolidCache(),
                "amMenuSolidCache", amMenuSolidCache());
    }
}
