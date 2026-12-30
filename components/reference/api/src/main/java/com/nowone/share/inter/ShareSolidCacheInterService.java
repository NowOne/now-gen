package com.nowone.share.inter;

import java.util.Optional;

public interface ShareSolidCacheInterService {

    /**
     * 하이브리드 조회 로직: L1(Caffeine) -> L2(Solid Cache) -> DB(Original)
     * @param <T>
     * @param key
     * @param clazz
     * @return
     */
    <T> Optional<T> get(String key, Class<T> clazz);

    /** 공유 캐시에 만료 기한 없이 저장한다. */
    void put(String key, Object value);

    /**
     * 공유 캐시에 저장한다.
     * @param solidTtlMillis 만료까지의 밀리초. null 또는 0 이하면 만료 기한이 없다.
     */
    void put(String key, Object value, Long solidTtlMillis);

    /**
     * 지정한 그룹의 공유 캐시에 저장한다.
     * @param solidTtlMillis 만료까지의 밀리초. null 또는 0 이하면 만료 기한이 없다.
     */
    void put(String key, Object value, Long solidTtlMillis, String group);

    /**
     * 그룹 전체 삭제 (DB라 너무 많은 양 삭제는 위험)
     * @param group
     */
    void removeByGroup(String group);

    /**
     * 캐시 삭제
     * @param key
     */
    void evict(String key);
}
