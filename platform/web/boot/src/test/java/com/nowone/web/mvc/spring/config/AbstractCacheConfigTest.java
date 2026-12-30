package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmCacheManager;
import com.nowone.cm.cache.impl.DefaultCmCache;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AbstractCacheConfigTest {

    /**
     * 초기 캐시를 지정하지 않은 설정과 null을 반환하는 설정 모두 빈 관리자를 생성해야 한다.
     * 기본 구현의 빈 맵과 명시적인 null을 비교해 두 경우 모두 등록된 이름이 없는지 확인한다.
     */
    @Test
    void createsEmptyManagerWhenNoCachesAreConfigured() {
        AbstractCacheConfig defaults = new AbstractCacheConfig() {};

        assertTrue(defaults.defaultCacheManager().getCacheNames().isEmpty());
        assertTrue(createManager(null).getCacheNames().isEmpty());
    }

    /**
     * 서로 다른 타입의 캐시를 함께 설정해도 이름별로 원래 인스턴스가 등록되어야 한다.
     * 두 캐시의 참조를 비교해 이름이 뒤바뀌거나 기본 캐시로 대체되지 않았는지 확인한다.
     */
    @Test
    void registersEachCacheUnderItsConfiguredName() {
        CmCache<String> names = new DefaultCmCache<>();
        CmCache<Integer> counts = new DefaultCmCache<>();

        CmCacheManager manager = createManager(Map.of("names", names, "counts", counts));

        assertSame(names, manager.get("names"));
        assertSame(counts, manager.get("counts"));
    }

    /**
     * 조회할 때 항목 순서가 바뀌는 맵에 캐시 두 개를 넣어 순회 중 키 재조회가 미치는 영향을 검증한다.
     * 원본 순서를 변경하지 않고 두 캐시 모두 등록해야 한다.
     */
    @Test
    void registersCachesWithoutChangingAccessOrder() {
        Map<String, CmCache<?>> caches = new LinkedHashMap<>(16, 0.75f, true);
        caches.put("first", new DefaultCmCache<>());
        caches.put("second", new DefaultCmCache<>());

        CmCacheManager manager = createManager(caches);

        assertEquals(List.of("first", "second"), List.copyOf(caches.keySet()));
        assertEquals(2, manager.getCacheNames().size());
    }

    /**
     * 지정한 초기 맵만 설정에 주입해 실제 등록 절차로 생성한 관리자를 반환한다.
     */
    private static CmCacheManager createManager(Map<String, CmCache<?>> caches) {
        AbstractCacheConfig config = new AbstractCacheConfig() {
            /**
             * 테스트에서 선택한 맵의 순회 특성을 유지하기 위해 원본을 그대로 반환한다.
             */
            @Override
            protected Map<String, CmCache<?>> initCache() {
                return caches;
            }
        };
        return config.defaultCacheManager();
    }
}
