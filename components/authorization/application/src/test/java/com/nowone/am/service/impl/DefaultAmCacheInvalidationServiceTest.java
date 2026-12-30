package com.nowone.am.service.impl;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.cm.cache.CmSolidCache;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmCacheInvalidationServiceTest {

    @Mock
    private CmSolidCache<String> amRoleSolidCache;

    @Mock
    private CmSolidCache<String> amPermSolidCache;

    @Mock
    private CmSolidCache<String> amMenuSolidCache;

    private DefaultAmCacheInvalidationService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmCacheInvalidationService(amRoleSolidCache, amPermSolidCache, amMenuSolidCache);
    }

    @Test
    void invalidateRoleListCacheByUserOids_shouldRemoveSpecificKeys() {
        List<String> userOids = Arrays.asList("user-1", "user-2");

        service.invalidateRoleListCacheByUserOids(userOids);

        verify(amRoleSolidCache).remove(AmConst.CacheKey.ROLE_LIST_PREFIX + "user-1");
        verify(amRoleSolidCache).remove(AmConst.CacheKey.ROLE_LIST_PREFIX + "user-2");
    }

    @Test
    void invalidatePermListCacheByUserOids_shouldRemoveSpecificKeys() {
        List<String> userOids = Arrays.asList("user-1", "user-2");

        service.invalidatePermListCacheByUserOids(userOids);

        verify(amPermSolidCache).remove(AmConst.CacheKey.PERM_LIST_PREFIX + "user-1");
        verify(amPermSolidCache).remove(AmConst.CacheKey.PERM_LIST_PREFIX + "user-2");
    }

    @Test
    void invalidateMenuListCacheByUserOids_shouldRemoveSpecificKeys() {
        List<String> userOids = Arrays.asList("user-1", "user-2");

        service.invalidateMenuListCacheByUserOids(userOids);

        verify(amMenuSolidCache).remove(AmConst.CacheKey.MENU_LIST_PREFIX + "user-1");
        verify(amMenuSolidCache).remove(AmConst.CacheKey.MENU_LIST_PREFIX + "user-2");
        verify(amMenuSolidCache).remove(AmConst.CacheKey.CLIENT_MENU_PREFIX + "user-1");
        verify(amMenuSolidCache).remove(AmConst.CacheKey.CLIENT_MENU_PREFIX + "user-2");
        verifyNoInteractions(amRoleSolidCache, amPermSolidCache);
    }

    @Test
    void invalidateAllAuthorityCachesByUserOids_shouldRemoveAllCacheTypes() {
        List<String> userOids = Arrays.asList("user-1");

        service.invalidateAllAuthorityCachesByUserOids(userOids);

        verify(amRoleSolidCache).remove(AmConst.CacheKey.ROLE_LIST_PREFIX + "user-1");
        verify(amPermSolidCache).remove(AmConst.CacheKey.PERM_LIST_PREFIX + "user-1");
        verify(amMenuSolidCache).remove(AmConst.CacheKey.MENU_LIST_PREFIX + "user-1");
    }

    @Test
    void invalidateRoleListCacheByUserOids_nullList_shouldDoNothing() {
        service.invalidateRoleListCacheByUserOids(null);
        verifyNoInteractions(amRoleSolidCache);
    }

    @Test
    void invalidateRoleListCacheByUserOids_emptyList_shouldDoNothing() {
        service.invalidateRoleListCacheByUserOids(Arrays.asList());
        verifyNoInteractions(amRoleSolidCache);
    }

    @Test
    void invalidateRoleListCache_shouldClearAll() {
        service.invalidateRoleListCache();
        verify(amRoleSolidCache).clear();
    }

    @Test
    void invalidatePermListCache_shouldClearAll() {
        service.invalidatePermListCache();
        verify(amPermSolidCache).clear();
    }

    @Test
    void invalidateMenuListCache_shouldClearAll() {
        service.invalidateMenuListCache();
        verify(amMenuSolidCache).clear();
    }

    @Test
    void invalidateAllAuthorityCaches_shouldClearAllCaches() {
        service.invalidateAllAuthorityCaches();
        verify(amRoleSolidCache).clear();
        verify(amPermSolidCache).clear();
        verify(amMenuSolidCache).clear();
    }
}
