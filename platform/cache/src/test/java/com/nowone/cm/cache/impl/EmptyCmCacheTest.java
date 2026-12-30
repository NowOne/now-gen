package com.nowone.cm.cache.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("EmptyCmCache")
class EmptyCmCacheTest {

    @Test
    @DisplayName("싱글톤 인스턴스가 항상 동일 참조를 반환한다")
    void singletonReturnsSameInstance() {
        EmptyCmCache<String> a = EmptyCmCache.getInstance();
        EmptyCmCache<String> b = EmptyCmCache.getInstance();
        EmptyCmCache<Integer> c = EmptyCmCache.getInstance();

        assertThat(a).isSameAs(b);
        assertThat(a).isSameAs(c);
    }

    @Test
    @DisplayName("put/get/remove/clear/cleanUp 모두 no-op이며 예외를 던지지 않는다")
    void allMutationsAreNoOp() {
        EmptyCmCache<String> cache = EmptyCmCache.getInstance();

        // 예외 없이 종료되어야 한다
        cache.put("key", "value");
        cache.put(null, "value");
        cache.put("key", null);

        assertThat(cache.get("key")).isEqualTo(Optional.empty());
        assertThat(cache.get(null)).isEqualTo(Optional.empty());

        cache.remove("key");
        cache.remove(null);
        cache.clear();
        cache.cleanUp();
    }

    @Test
    @DisplayName("keys()는 항상 빈 집합을 반환한다")
    void keysAlwaysEmpty() {
        EmptyCmCache<String> cache = EmptyCmCache.getInstance();

        Set<String> keys = cache.keys();

        assertThat(keys).isEmpty();
    }

    @Test
    @DisplayName("removeByPrefix는 무조건 no-op이다")
    void removeByPrefixIsNoOp() {
        EmptyCmCache<String> cache = EmptyCmCache.getInstance();

        cache.removeByPrefix("any");
        cache.removeByPrefix("");
        cache.removeByPrefix(null);

        // 예외 없이 종료되면 통과
    }
}
