package com.nowone.am.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmMenuPolicy;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.tree.CmPathNode;
import com.nowone.cm.util.json.JsonUtil;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 메뉴 산정 회귀 테스트.
 *
 * <p>메뉴 산정은 {@code query.am.menu.public} 및
 * {@code query.am.menu.with.perm.list.public} SQL을 통해 수행되며,
 * 다음 메뉴가 포함된다:</p>
 *
 * <ul>
 *   <li>공개 메뉴: {@code perm_hash_oid IS NULL}이고 {@code item_status = 'ENABLED'}인 메뉴</li>
 *   <li>퍼미션 메뉴: 사용자 퍼미션에 연결된 {@code perm_hash_oid}를 가진 메뉴</li>
 * </ul>
 *
 * <p>비권한 메뉴({@code perm_hash_oid}가 있지만 사용자 퍼미션과 불일치)는 제외된다.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultAmModelInterService - 메뉴 산정 테스트")
class DefaultAmModelInterServiceMenuCalculationTest {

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
    @DisplayName("공개 메뉴가 포함된다")
    void listMenus_shouldIncludePublicMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(List.of());
        when(amResourceService.listMenuByPerms(List.of())).thenReturn(List.of(publicMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID);
        assertThat(result.get(0).getTitle()).isEqualTo("공개 메뉴");
    }

    @Test
    @DisplayName("퍼미션 메뉴가 포함된다")
    void listMenus_shouldIncludePermissionMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        AmResource.DTO permMenu = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                "퍼미션 메뉴",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(permMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PERM_OID_1);
    }

    @Test
    @DisplayName("공개 메뉴와 퍼미션 메뉴가 함께 포함된다")
    void listMenus_shouldIncludeBothPublicAndPermissionMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");
        AmResource.DTO permMenu = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                "퍼미션 메뉴",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(publicMenu, permMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(2);
        assertThat(result.stream().map(CmPathNode::getId))
                .containsExactlyInAnyOrder(
                        AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID,
                        AmAuthorityCalculationTestFixture.MENU_PERM_OID_1);
    }

    @Test
    @DisplayName("비권한 메뉴는 제외된다")
    void listMenus_shouldExcludeNonPermissionMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        AmResource.DTO allowedMenu = AmAuthorityCalculationTestFixture.permissionMenu(
                AmAuthorityCalculationTestFixture.MENU_PERM_OID_1,
                "허용 메뉴",
                AmAuthorityCalculationTestFixture.PERM_HASH_OID_1);

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of(allowedMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PERM_OID_1);
    }

    @Test
    @DisplayName("비활성 메뉴는 제외된다")
    void listMenus_shouldExcludeInactiveMenus() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        AmResource.DTO activeMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "활성 메뉴");

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(List.of());
        when(amResourceService.listMenuByPerms(List.of())).thenReturn(List.of(activeMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result.stream().map(CmPathNode::getId))
                .doesNotContain(AmAuthorityCalculationTestFixture.MENU_INACTIVE_OID);
    }

    @Test
    @DisplayName("AmResource.DTO를 CmPathNode로 정확히 변환한다")
    void listMenus_shouldTransformDtoToPathNodeCorrectly() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        AmResource.DTO menu =
                AmAuthorityCalculationTestFixture.menuWithIconAndI18n("menu-oid", "메뉴 이름", "icon-class", "i18n-key");

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(List.of());
        when(amResourceService.listMenuByPerms(List.of())).thenReturn(List.of(menu));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(1);
        CmPathNode node = result.get(0);
        assertThat(node.getId()).isEqualTo("menu-oid");
        assertThat(node.getTitle()).isEqualTo("메뉴 이름");
        assertThat(node.getIcon()).isEqualTo("icon-class");
        assertThat(node.getI18n()).isEqualTo("i18n-key");
        assertThat(node.getPath()).isEqualTo("/menu-oid");
    }

    @Test
    @DisplayName("listPerms를 먼저 호출하여 퍼미션 목록을 조회한다")
    void listMenus_shouldCallListPermsFirst() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(List.of());

        service.listMenus(userOid);

        verify(amPermService).listPermByUser(userOid);
        verify(amResourceService).listMenuByPerms(userPerms);
    }

    @Test
    @DisplayName("캐시 미스 시 서비스를 호출하고 결과를 캐시에 저장한다")
    void listMenus_shouldCallServiceAndCache_whenCacheMiss() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        AmResource.DTO publicMenu = AmAuthorityCalculationTestFixture.publicMenu(
                AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID, "공개 메뉴");

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(List.of());
        when(amResourceService.listMenuByPerms(List.of())).thenReturn(List.of(publicMenu));

        List<CmPathNode> result = service.listMenus(userOid);

        verify(amResourceService).listMenuByPerms(List.of());
        verify(amMenuSolidCache).put(menuCacheKey, JsonUtil.objectToString(result), AmConst.CacheKey.MENU_LIST_PREFIX);
    }

    @Test
    @DisplayName("캐시 히트 시 서비스를 호출하지 않고 캐시된 결과를 반환한다")
    void listMenus_shouldReturnCachedResult_whenCacheHit() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String cachedJson = "[{\"id\":\"" + AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID
                + "\",\"name\":\"공개 메뉴\",\"parentId\":null}]";

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.of(cachedJson));

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(AmAuthorityCalculationTestFixture.MENU_PUBLIC_OID);
        verify(amPermService, never()).listPermByUser(any());
        verify(amResourceService, never()).listMenuByPerms(any());
    }

    @Test
    @DisplayName("listPerms가 null을 반환하면 listMenuByPerms(null)을 호출하고 결과에 따라 처리한다")
    void listMenus_shouldHandleNullPerms_whenListPermsReturnsNull() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(null);
        // 퍼미션 산정 결과가 null이어도 메뉴 조회에는 그 값을 그대로 전달한다.
        when(amResourceService.listMenuByPerms(null)).thenReturn(null);

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).isNull();
        verify(amResourceService).listMenuByPerms(null);
    }

    @Test
    @DisplayName("listMenuByPerms가 null을 반환하면 null을 반환한다")
    void listMenus_shouldReturnNull_whenListMenuByPermsReturnsNull() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String menuCacheKey = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
        String permCacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        List<String> userPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);

        when(amMenuSolidCache.get(menuCacheKey)).thenReturn(Optional.empty());
        when(amPermSolidCache.get(permCacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(userPerms);
        when(amResourceService.listMenuByPerms(userPerms)).thenReturn(null);

        List<CmPathNode> result = service.listMenus(userOid);

        assertThat(result).isNull();
    }

    /** REQ-090.2 앱을 전환해도 다른 앱의 결과를 덮지 않고 사용자 무효화 후에는 두 앱을 모두 다시 읽는다. */
    @Test
    void clientSwitchAndUserInvalidation() {
        java.util.Map<String, String> entries = new java.util.HashMap<>();
        when(amMenuSolidCache.get(any())).thenAnswer(call -> Optional.ofNullable(entries.get(call.getArgument(0))));
        org.mockito.Mockito.doAnswer(call -> {
                    entries.put(call.getArgument(0), call.getArgument(1));
                    return null;
                })
                .when(amMenuSolidCache)
                .put(any(), any(), org.mockito.ArgumentMatchers.anyString());
        when(amPermSolidCache.get(any())).thenReturn(Optional.of("[]"));
        for (String client : List.of("a", "b")) {
            when(amResourceService.listMenuByPerms(client, List.of()))
                    .thenReturn(List.of(AmAuthorityCalculationTestFixture.publicMenu(client, client)));
        }
        for (int round = 1; round <= 2; round++) {
            for (String client : List.of("a", "b", "a", "b")) {
                assertThat(service.listMenus("user", client))
                        .extracting(CmPathNode::getTitle)
                        .containsExactly(client);
            }
            for (String client : List.of("a", "b")) {
                verify(amResourceService, org.mockito.Mockito.times(round)).listMenuByPerms(client, List.of());
            }
            entries.remove(AmConst.CacheKey.CLIENT_MENU_PREFIX + "user");
        }
    }

    /** 연결되지 않은 활성 메뉴도 별도의 공개 선언이 없으면 노출하지 않는다. */
    @Test
    void unassignedCannotAppear() {
        when(amPermSolidCache.get(any())).thenReturn(Optional.of("[]"));
        when(amResourceService.listMenuByPerms("east", List.of()))
                .thenReturn(List.of(AmAuthorityCalculationTestFixture.publicMenu("undeclared", "미지정")));
        assertThat(service.listMenus("user", "east")).isEmpty();
    }

    /** 같은 주소라도 Client와 메뉴별 정책이 다르며 상속 순환·맞춤 회수·미지정은 노출하지 않는다. */
    @Test
    void menuModesAcrossClients() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        Map<String, AmMenuPolicy.Mode> modes = Map.of(
                "open",
                AmMenuPolicy.Mode.PUBLIC,
                "signed",
                AmMenuPolicy.Mode.AUTHENTICATED,
                "restricted",
                AmMenuPolicy.Mode.PERMISSION,
                "child",
                AmMenuPolicy.Mode.INHERIT,
                "hidden",
                AmMenuPolicy.Mode.HIDDEN,
                "dynamic",
                AmMenuPolicy.Mode.CUSTOM,
                "loop",
                AmMenuPolicy.Mode.INHERIT,
                "orphan",
                AmMenuPolicy.Mode.INHERIT);
        service.setMenuPolicy(new AmMenuPolicy() {
            @Override
            public Mode mode(String client, String resource) {
                return "east".equals(client) ? modes.get(resource) : Mode.HIDDEN;
            }

            @Override
            public boolean allows(String user, String client, String resource) {
                return "user".equals(user) && enabled.get();
            }
        });
        List<AmResource.DTO> candidates =
                List.of("open", "signed", "child", "hidden", "dynamic", "loop", "orphan", "unknown").stream()
                        .<AmResource.DTO>map(id -> AmResource.DTO
                                .builder()
                                .oid(id)
                                .resUrl("/same")
                                .parentOid(
                                        switch (id) {
                                            case "child" -> "open";
                                            case "loop" -> "loop";
                                            default -> "missing";
                                        })
                                .build())
                        .toList();
        List<AmResource.DTO> authorized = new java.util.ArrayList<>(candidates);
        authorized.add(AmAuthorityCalculationTestFixture.permissionMenu("restricted", "권한", "hash"));
        when(amPermSolidCache.get(any())).thenReturn(Optional.of("[\"read\"]"));
        when(amResourceService.listMenuByPerms("east", List.of())).thenReturn(candidates);
        when(amResourceService.listMenuByPerms("east", List.of("read"))).thenReturn(authorized);
        when(amResourceService.listMenuByPerms("west", List.of("read"))).thenReturn(authorized);
        assertThat(service.listMenus(null, "east"))
                .extracting(CmPathNode::getId)
                .containsExactly("open", "child");
        List<CmPathNode> warm = service.listMenus("user", "east");
        assertThat(warm)
                .extracting(CmPathNode::getId)
                .containsExactly("open", "signed", "child", "dynamic", "restricted");
        assertThat(service.listMenus("user", "west")).isEmpty();
        enabled.set(false);
        assertThat(service.listMenus("user", "east"))
                .extracting(CmPathNode::getId)
                .containsExactly("open", "signed", "child", "restricted");
    }
}
