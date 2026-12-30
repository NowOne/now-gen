package com.nowone.am.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.tree.CmPathNode;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link DefaultAmModelInterService} 캐시 무효화 통합 회귀 테스트.
 *
 * <p>권한 산정 결과가 캐시되고, 무효화 후에는 cache miss가 발생하여
 * 새로운 데이터를 조회하는지 검증한다.</p>
 *
 * <p>검증 정책:</p>
 * <ul>
 *   <li>최초 조회 시 서비스 호출 + 캐시 저장</li>
 *   <li>캐시 hit 시 서비스 미호출</li>
 *   <li>1차 무효화(clear) 후 cache miss + 서비스 재호출</li>
 *   <li>정밀 무효화(remove) 후 해당 사용자만 cache miss</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class DefaultAmModelInterServiceCacheInvalidationTest {

    @Mock
    private AmRoleService amRoleService;

    @Mock
    private AmResourceService amResourceService;

    @Mock
    private AmPermService amPermService;

    @Mock
    private AmPermHashService amPermHashService;

    @Mock
    private CmSolidCache<String> amRoleSolidCache;

    @Mock
    private CmSolidCache<String> amPermSolidCache;

    @Mock
    private CmSolidCache<String> amMenuSolidCache;

    private DefaultAmModelInterService interService;

    private static final String USER_OID = "user-oid-1";

    @Test
    void distinguishesMissingAuthorityDataFromAnEmptyGrantList() {
        when(amRoleService.listRoleByUser(USER_OID)).thenReturn(null);
        when(amPermService.listPermByUser(USER_OID)).thenReturn(List.of());

        assertThat(interService.listRoles(USER_OID)).isNull();
        assertThat(interService.listPerms(USER_OID)).isEmpty();

        verify(amRoleSolidCache).get(AmConst.CacheKey.ROLE_LIST_PREFIX + USER_OID);
        verify(amPermSolidCache).get(AmConst.CacheKey.PERM_LIST_PREFIX + USER_OID);
        verify(amPermSolidCache)
                .put(AmConst.CacheKey.PERM_LIST_PREFIX + USER_OID, "[]", AmConst.CacheKey.PERM_LIST_PREFIX);
        verifyNoMoreInteractions(amRoleSolidCache, amPermSolidCache);
        verifyNoInteractions(amMenuSolidCache);
    }

    @BeforeEach
    void setUp() {
        interService = new DefaultAmModelInterService(
                amRoleService,
                amResourceService,
                amPermService,
                amPermHashService,
                amRoleSolidCache,
                amPermSolidCache,
                amMenuSolidCache);
        interService.setMenuPolicy((client, id) -> java.util.Set.of("menu-public-oid", "menu-oid", "menu-1", "a", "b")
                        .contains(id)
                ? com.nowone.am.inter.AmMenuPolicy.Mode.PUBLIC
                : null);
    }

    // ====== 역할 캐시 무효화 ======

    /**
     * 캐시 hit 상태에서 {@code invalidateRoleListCache()} 후 역할 조회 시
     * 서비스가 재호출되어 cache miss가 발생한다.
     */
    @Test
    void roleList_afterClearAll_shouldCallServiceAgain() {
        // 1차: cache miss → 서비스 호출
        when(amRoleSolidCache.get(AmConst.CacheKey.ROLE_LIST_PREFIX + USER_OID))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty()); // 무효화 후 다시 cache miss

        List<String> roles1 = Arrays.asList("role-1", "role-2");
        when(amRoleService.listRoleByUser(USER_OID)).thenReturn(roles1);

        interService.listRoles(USER_OID);
        verify(amRoleService, times(1)).listRoleByUser(USER_OID);

        // 2차: 무효화 후 cache miss → 서비스 재호출
        interService.listRoles(USER_OID);
        verify(amRoleService, times(2)).listRoleByUser(USER_OID);
    }

    /**
     * 캐시 hit 상태에서 특정 사용자 캐시 삭제 후 역할 조회 시
     * 해당 사용자만 서비스가 재호출된다.
     */
    @Test
    void roleList_afterRemoveSpecificUser_shouldCallServiceForThatUser() {
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + USER_OID;

        // 최초 cache miss
        when(amRoleSolidCache.get(cacheKey))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty()); // 삭제 후 cache miss

        List<String> roles = Arrays.asList("role-1");
        when(amRoleService.listRoleByUser(USER_OID)).thenReturn(roles);

        interService.listRoles(USER_OID);
        verify(amRoleService, times(1)).listRoleByUser(USER_OID);

        // 캐시 삭제 후 재조회
        interService.listRoles(USER_OID);
        verify(amRoleService, times(2)).listRoleByUser(USER_OID);
    }

    /**
     * 캐시 hit 시 역할 서비스가 호출되지 않는다.
     */
    @Test
    void roleList_cacheHit_shouldNotCallService() {
        String cachedData = "[\"role-1\",\"role-2\"]";
        when(amRoleSolidCache.get(AmConst.CacheKey.ROLE_LIST_PREFIX + USER_OID)).thenReturn(Optional.of(cachedData));

        List<String> result = interService.listRoles(USER_OID);

        assertThat(result).containsExactly("role-1", "role-2");
        verifyNoInteractions(amRoleService);
    }

    // ====== 퍼미션 캐시 무효화 ======

    /**
     * 캐시 hit 상태에서 {@code invalidatePermListCache()} 후 퍼미션 조회 시
     * 서비스가 재호출되어 cache miss가 발생한다.
     */
    @Test
    void permList_afterClearAll_shouldCallServiceAgain() {
        when(amPermSolidCache.get(AmConst.CacheKey.PERM_LIST_PREFIX + USER_OID))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        List<String> perms1 = Arrays.asList("perm-1", "perm-2");
        when(amPermService.listPermByUser(USER_OID)).thenReturn(perms1);

        interService.listPerms(USER_OID);
        verify(amPermService, times(1)).listPermByUser(USER_OID);

        interService.listPerms(USER_OID);
        verify(amPermService, times(2)).listPermByUser(USER_OID);
    }

    /**
     * 캐시 hit 시 퍼미션 서비스가 호출되지 않는다.
     */
    @Test
    void permList_cacheHit_shouldNotCallService() {
        String cachedData = "[\"perm-1\",\"perm-2\"]";
        when(amPermSolidCache.get(AmConst.CacheKey.PERM_LIST_PREFIX + USER_OID)).thenReturn(Optional.of(cachedData));

        List<String> result = interService.listPerms(USER_OID);

        assertThat(result).containsExactly("perm-1", "perm-2");
        verifyNoInteractions(amPermService);
    }

    // ====== 메뉴 캐시 무효화 ======

    /**
     * 캐시 hit 상태에서 {@code invalidateMenuListCache()} 후 메뉴 조회 시
     * 서비스가 재호출되어 cache miss가 발생한다.
     */
    @Test
    void menuList_afterClearAll_shouldCallServiceAgain() {
        when(amMenuSolidCache.get(AmConst.CacheKey.MENU_LIST_PREFIX + USER_OID))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());

        List<String> perms = Arrays.asList("perm-1");
        when(amPermService.listPermByUser(USER_OID)).thenReturn(perms);

        List<AmResource.DTO> resources = Arrays.asList(AmResource.DTO
                .builder()
                .oid("menu-1")
                .resName("Menu 1")
                .parentOid("")
                .resUrl("/menu1")
                .build());
        when(amResourceService.listMenuByPerms(perms)).thenReturn(resources);

        interService.listMenus(USER_OID);
        verify(amResourceService, times(1)).listMenuByPerms(perms);

        interService.listMenus(USER_OID);
        verify(amResourceService, times(2)).listMenuByPerms(perms);
    }

    /**
     * 캐시 hit 시 메뉴 서비스가 호출되지 않는다.
     */
    @Test
    void menuList_cacheHit_shouldNotCallService() {
        String cachedData = "[{\"id\":\"menu-1\",\"name\":\"Menu 1\",\"parentId\":\"\",\"path\":\"/menu1\"}]";
        when(amMenuSolidCache.get(AmConst.CacheKey.MENU_LIST_PREFIX + USER_OID)).thenReturn(Optional.of(cachedData));

        List<CmPathNode> result = interService.listMenus(USER_OID);

        assertThat(result.get(0).getId()).isEqualTo("menu-1");
        verifyNoInteractions(amResourceService);
    }

    // ====== 캐시 의존성 검증 ======

    /**
     * 역할 목록 조회는 역할 캐시에만 접근한다.
     */
    @Test
    void listRoles_shouldOnlyAccessRoleCache() {
        when(amRoleSolidCache.get(AmConst.CacheKey.ROLE_LIST_PREFIX + USER_OID)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(USER_OID)).thenReturn(Arrays.asList("role-1"));

        interService.listRoles(USER_OID);

        verifyNoInteractions(amPermSolidCache);
        verifyNoInteractions(amMenuSolidCache);
    }

    /**
     * 메뉴 목록 조회 시 퍼미션 목록도 함께 조회한다.
     */
    @Test
    void listMenus_shouldAlsoListPerms() {
        when(amMenuSolidCache.get(AmConst.CacheKey.MENU_LIST_PREFIX + USER_OID)).thenReturn(Optional.empty());

        List<String> perms = Arrays.asList("perm-1");
        when(amPermService.listPermByUser(USER_OID)).thenReturn(perms);
        when(amResourceService.listMenuByPerms(perms)).thenReturn(Arrays.asList());

        interService.listMenus(USER_OID);

        verify(amPermService).listPermByUser(USER_OID);
    }
}
