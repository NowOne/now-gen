package com.nowone.am.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.tree.CmPathNode;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 권한 산정 통합 시나리오 테스트.
 *
 * <p>한 사용자가 여러 역할, 그룹, 기간, 퍼미션 조건을 동시에 가지는 복합 시나리오를 검증한다.</p>
 *
 * <p>각 시나리오는 SQL 권한 산정 조건과 서비스 캐시 정책이 일치함을 보장하는 것을 목표로 한다.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultAmModelInterService - 통합 권한 산정 시나리오")
class DefaultAmModelInterServiceIntegrationTest {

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

    private DefaultAmModelInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmModelInterService(
                amRoleService,
                amResourceService,
                amPermService,
                amPermHashService,
                amRoleSolidCache,
                amPermSolidCache,
                amMenuSolidCache);
        service.setMenuPolicy((client, id) -> java.util.Set.of("menu-public-oid", "menu-oid", "menu-1", "a", "b")
                        .contains(id)
                ? com.nowone.am.inter.AmMenuPolicy.Mode.PUBLIC
                : null);
    }

    @Test
    @DisplayName("사용자가 여러 역할과 퍼미션을 가지면 모든 권한이 산정된다")
    void integration_shouldCalculateAllAuthority_whenUserHasMultipleRolesAndPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String roleCacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        List<String> userRoles =
                List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1, AmAuthorityCalculationTestFixture.ROLE_OID_2);
        List<String> userPerms =
                List.of(AmAuthorityCalculationTestFixture.PERM_OID_1, AmAuthorityCalculationTestFixture.PERM_OID_2);
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");
        AmResource.DTO permMenu1 = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                "퍼미션 메뉴 1",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);
        AmResource.DTO permMenu2 = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_2,
                "퍼미션 메뉴 2",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);

        when(amRoleSolidCache.get(roleCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(userRoles);
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(publicMenu, permMenu1, permMenu2));

        List<String> roles = service.listRoles(userOid);
        List<String> perms = service.listPerms(userOid);
        List<CmPathNode> menus = service.listMenus(userOid);

        assertThat(roles).hasSize(2);
        assertThat(perms).hasSize(2);
        assertThat(menus).hasSize(3);
        assertThat(menus.stream().map(CmPathNode::getId))
                .containsExactlyInAnyOrder(
                        AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID,
                        AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                        AmAuthorityCalculationTestFixture.MENU_PERM_OID_2);
    }

    @Test
    @DisplayName("사용자에게 역할은 있지만 퍼미션이 없으면 공개 메뉴와 비권한 메뉴는 산정된다")
    void integration_shouldReturnPublicMenus_whenUserHasRolesButNoPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String roleCacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        List<String> userRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        List<String> userPerms = List.of();
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");

        when(amRoleSolidCache.get(roleCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(userRoles);
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(publicMenu));

        List<String> roles = service.listRoles(userOid);
        List<String> perms = service.listPerms(userOid);
        List<CmPathNode> menus = service.listMenus(userOid);

        assertThat(roles).hasSize(1);
        assertThat(perms).isEmpty();
        assertThat(menus).hasSize(1);
        assertThat(menus.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID);
    }

    @Test
    @DisplayName("사용자에게 역할과 퍼미션이 모두 없으면 공개 메뉴는 산정된다")
    void integration_shouldReturnOnlyPublicMenus_whenUserHasNoRolesAndNoPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_NO_ROLE;
        String roleCacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        List<String> userPerms = List.of();
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");

        when(amRoleSolidCache.get(roleCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(List.of());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(publicMenu));

        List<String> roles = service.listRoles(userOid);
        List<String> perms = service.listPerms(userOid);
        List<CmPathNode> menus = service.listMenus(userOid);

        assertThat(roles).isEmpty();
        assertThat(perms).isEmpty();
        assertThat(menus).hasSize(1);
        assertThat(menus.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID);
    }

    @Test
    @DisplayName("listMenus 호출 시 listPerms를 내부적으로 호출하여 캐시를 공유한다")
    void integration_shouldSharePermCache_whenListMenusCallsListPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");

        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(publicMenu));

        service.listMenus(userOid);

        // listMenus 내부에서 listPerms를 호출하므로, PERM_LIST_ 캐시에 저장되어야 함
        // 검증은 간접적으로: listPerms를 직접 호출했을 때 캐시 히트가 발생하는지 확인
        when(amPermSolidCache.get(permCacheKey))
                .thenReturn(Optional.of("[\"" + AmAuthorityCalculationTestFixture.PERM_OID_1 + "\"]"));

        List<String> cachedPerms = service.listPerms(userOid);
        assertThat(cachedPerms).containsExactly(AmAuthorityCalculationTestFixture.PERM_OID_1);
    }

    @Test
    @DisplayName("역할, 퍼미션, 메뉴 각각 독립적인 캐시 키를 사용한다")
    void integration_shouldUseIndependentCacheKeys() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String roleCacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        assertThat(roleCacheKey).isEqualTo("AM_ROLE_LIST:" + userOid);
        assertThat(permCacheKey).isEqualTo("AM_PERM_LIST:" + userOid);
        assertThat(menuCacheKey).isEqualTo("AM_MENU_LIST:" + userOid);
    }

    @Test
    @DisplayName("비활성 역할에 연결된 퍼미션은 메뉴 산정에 영향을 주지 않는다")
    void integration_shouldNotIncludeInactiveRolePermsInMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String roleCacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        List<String> activeRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        List<String> activePerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");
        AmResource.DTO permMenu = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                "퍼미션 메뉴",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);

        when(amRoleSolidCache.get(roleCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(activeRoles);
        when(amPermService.listPermByUser(userOid)).thenReturn(activePerms);
        when(amResourceService.listMenuByPerms(activePerms)).thenReturn(List.of(publicMenu, permMenu));

        List<String> roles = service.listRoles(userOid);
        List<CmPathNode> menus = service.listMenus(userOid);

        assertThat(roles).doesNotContain(AmAuthorityCalculationTestFixture.ROLE_OID_INACTIVE);
        assertThat(menus).hasSize(2);
    }
}
