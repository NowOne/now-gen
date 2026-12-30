package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.cm.cache.CmCacheManager;
import com.nowone.cm.cache.abst.AbstractBaseCaffeineCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.util.ReflectionTestUtils;

class CacheConfigTest {
    private final ShareSolidCacheInterService store = mock(ShareSolidCacheInterService.class);

    private AnnotationConfigApplicationContext start(String... settings) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context, settings);
        context.getEnvironment()
                .getPropertySources()
                .replace(
                        "systemEnvironment",
                        new SystemEnvironmentPropertySource(
                                "systemEnvironment", Map.of("SOLID_CACHE_HR_USER_REFRESHTIME", "18")));
        context.registerBean(ShareSolidCacheInterService.class, () -> store);
        context.register(CacheConfig.class);
        context.refresh();
        return context;
    }

    /** HR과 권한의 설정을 달리 주면 캐시별 용량과 로컬 만료, 공유 저장소의 밀리초 단위 만료가 따로 적용된다. */
    @Test
    void cacheSettingsAreIndependent() {
        try (AnnotationConfigApplicationContext context = start(
                "solid.cache.hr.user.max.size=23",
                "solid.cache.am.perm.seconds=123",
                "solid.cache.am.perm.solid.seconds=41",
                "soild.cache.am.perm.seconds=89",
                "oild.cache.am.perm.solid.seconds=11")) {
            CmCacheManager manager = context.getBean(CmCacheManager.class);
            assertThat(manager.getCacheNames())
                    .containsExactlyInAnyOrder(
                            "hrUserSolidCache",
                            "corpCompanySolidCache",
                            "ctClientSolidCache",
                            "stringSolidCache",
                            "amRoleSolidCache",
                            "amMenuSolidCache",
                            "amPermSolidCache");
            assertThat(cache(context, "hrUserSolidCache").getMaxSize()).isEqualTo(23);
            assertThat(ReflectionTestUtils.getField(cache(context, "hrUserSolidCache"), "refreshTime"))
                    .isEqualTo(18L);
            assertThat(cache(context, "amPermSolidCache").getCacheTime()).isEqualTo(123);
            assertThat(cache(context, "amRoleSolidCache").getMaxSize()).isEqualTo(60);
            assertThat(cache(context, "cmObjectCache").getCacheTime()).isEqualTo(300);
            manager.<String>get("amPermSolidCache").put("key", "data");
            verify(store).put("key", "data", 41000L, AmConst.CacheKey.PERM_LIST_PREFIX);
        }
    }

    /** 오타가 있는 구버전 키를 그대로 사용하는 배포에서도 기존 용량과 만료가 유지된다. */
    @Test
    void legacyKeysRemainEffective() {
        try (AnnotationConfigApplicationContext context = start(
                "{soild.cache.hr.user.max.size=13",
                "{oild.cache.am.perm.max.size=31",
                "soild.cache.ct.client.seconds=71",
                "oild.cache.am.perm.solid.seconds=23")) {
            assertThat(cache(context, "hrUserSolidCache").getMaxSize()).isEqualTo(13);
            assertThat(cache(context, "amPermSolidCache").getMaxSize()).isEqualTo(31);
            assertThat(cache(context, "ctClientSolidCache").getCacheTime()).isEqualTo(71);
            context.getBean(CmCacheManager.class)
                    .<String>get("amPermSolidCache")
                    .put("key", "data");
            verify(store).put("key", "data", 23000L, AmConst.CacheKey.PERM_LIST_PREFIX);
        }
    }

    private AbstractBaseCaffeineCache<?> cache(AnnotationConfigApplicationContext context, String name) {
        return context.getBean(name, AbstractBaseCaffeineCache.class);
    }
}
