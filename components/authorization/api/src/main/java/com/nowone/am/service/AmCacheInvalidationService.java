package com.nowone.am.service;

import java.util.List;

/**
 * now-am 권한 모델 캐시 무효화 인터페이스.
 *
 * <p>역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션 해시 변경 후
 * 사용자별 역할/퍼미션/메뉴 캐시가 남지 않도록 1차 무효화를 수행한다.</p>
 */
public interface AmCacheInvalidationService {

    /**
     * 사용자별 역할 목록 캐시를 무효화한다.
     */
    void invalidateRoleListCache();

    /**
     * 사용자별 퍼미션 목록 캐시를 무효화한다.
     */
    void invalidatePermListCache();

    /**
     * 사용자별 메뉴 목록 캐시를 무효화한다.
     */
    void invalidateMenuListCache();

    /**
     * 역할, 퍼미션, 메뉴 목록 캐시를 모두 무효화한다.
     */
    void invalidateAllAuthorityCaches();

    /**
     * 지정된 사용자들의 역할 목록 캐시를 무효화한다.
     *
     * @param userOids 사용자 OID 목록
     */
    void invalidateRoleListCacheByUserOids(List<String> userOids);

    /**
     * 지정된 사용자들의 퍼미션 목록 캐시를 무효화한다.
     *
     * @param userOids 사용자 OID 목록
     */
    void invalidatePermListCacheByUserOids(List<String> userOids);

    /**
     * 지정된 사용자들의 메뉴 목록 캐시를 무효화한다.
     *
     * @param userOids 사용자 OID 목록
     */
    void invalidateMenuListCacheByUserOids(List<String> userOids);

    /**
     * 지정된 사용자들의 역할, 퍼미션, 메뉴 목록 캐시를 모두 무효화한다.
     *
     * @param userOids 사용자 OID 목록
     */
    void invalidateAllAuthorityCachesByUserOids(List<String> userOids);
}
