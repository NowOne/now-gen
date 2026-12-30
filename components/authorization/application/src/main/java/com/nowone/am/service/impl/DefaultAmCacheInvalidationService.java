/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-06-20 18:00:00
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.cm.cache.CmSolidCache;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * now-am 권한 모델 캐시를 접두사 기반으로 무효화한다.
 */
@Service("defaultAmCacheInvalidationService")
public class DefaultAmCacheInvalidationService implements AmCacheInvalidationService {

    protected final CmSolidCache<String> amRoleSolidCache;
    protected final CmSolidCache<String> amPermSolidCache;
    protected final CmSolidCache<String> amMenuSolidCache;

    public DefaultAmCacheInvalidationService(
            @Qualifier("amRoleSolidCache") CmSolidCache<String> amRoleSolidCache,
            @Qualifier("amPermSolidCache") CmSolidCache<String> amPermSolidCache,
            @Qualifier("amMenuSolidCache") CmSolidCache<String> amMenuSolidCache) {
        this.amRoleSolidCache = amRoleSolidCache;
        this.amPermSolidCache = amPermSolidCache;
        this.amMenuSolidCache = amMenuSolidCache;
    }

    @Override
    public void invalidateRoleListCache() {
        amRoleSolidCache.clear();
    }

    @Override
    public void invalidatePermListCache() {
        amPermSolidCache.clear();
    }

    @Override
    public void invalidateMenuListCache() {
        amMenuSolidCache.clear();
    }

    @Override
    public void invalidateAllAuthorityCaches() {
        invalidateRoleListCache();
        invalidatePermListCache();
        invalidateMenuListCache();
    }

    @Override
    public void invalidateRoleListCacheByUserOids(List<String> userOids) {
        removeKeys(amRoleSolidCache, userOids, AmConst.CacheKey.ROLE_LIST_PREFIX);
    }

    @Override
    public void invalidatePermListCacheByUserOids(List<String> userOids) {
        removeKeys(amPermSolidCache, userOids, AmConst.CacheKey.PERM_LIST_PREFIX);
    }

    @Override
    public void invalidateMenuListCacheByUserOids(List<String> userOids) {
        removeKeys(amMenuSolidCache, userOids, AmConst.CacheKey.MENU_LIST_PREFIX, AmConst.CacheKey.CLIENT_MENU_PREFIX);
    }

    private static void removeKeys(CmSolidCache<String> cache, List<String> userOids, String... prefixes) {
        if (userOids == null || userOids.isEmpty()) {
            return;
        }
        for (String userOid : userOids) {
            for (String prefix : prefixes) {
                cache.remove(prefix + userOid);
            }
        }
    }

    @Override
    public void invalidateAllAuthorityCachesByUserOids(List<String> userOids) {
        invalidateRoleListCacheByUserOids(userOids);
        invalidatePermListCacheByUserOids(userOids);
        invalidateMenuListCacheByUserOids(userOids);
    }
}
