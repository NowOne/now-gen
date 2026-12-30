package com.nowone.cm.cache;

import java.util.List;

/**
 * 문자열 key 와 문자열 값 캐시를 관리하는 매니저
 */
public interface CmCacheManager {
    /**
     * 캐시를 저장한다.
     * @param cacheName
     * @param cache
     */
    void put(String cacheName, CmCache<?> cache);

    /**
     * 캐시를 가져온다.
     *
     * @param cacheName
     * @return
     */
    <T> CmCache<T> get(String cacheName);

    /**
     * 캐시를 가져온다. (use false Empty Cache를 돌려준다)
     *
     * @param cacheName
     * @param use
     * @return
     */
    <T> CmCache<T> get(String cacheName, boolean use);

    /**
     * 캐시를 제거 한다.
     * @param cacheName
     */
    void remove(String cacheName);

    /**
     * 디폴트 모든 캐시 삭제
     */
    void clear();

    /**
     * 캐시 이름 목록을 반환
     */
    List<String> getCacheNames();
}
