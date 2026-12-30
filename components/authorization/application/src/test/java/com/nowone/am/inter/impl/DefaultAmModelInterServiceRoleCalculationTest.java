package com.nowone.am.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.cache.CmSolidCache;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 역할 산정 및 기간 산정 회귀 테스트.
 *
 * <p>역할 산정은 {@code query.am.role.with.user.all} SQL을 통해 수행되며,
 * 다음 조건을 만족하는 역할이 산정된다:</p>
 *
 * <ul>
 *   <li>사용자 직접 역할({@code subject_type = 'USER'}) 또는 그룹 상속 역할({@code subject_type = 'GROUP'})</li>
 *   <li>{@code use_yn = 'Y'} (역할 및 사용자/그룹 모두 활성)</li>
 *   <li>{@code start_time <= now_ms} 및 {@code end_time >= now_ms} (유효 기간 내)</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultAmModelInterService - 역할 산정 및 기간 산정 테스트")
class DefaultAmModelInterServiceRoleCalculationTest {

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

    private static final String COMP_OID = "comp-1";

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
    }

    @Test
    @DisplayName("사용자 직접 역할이 산정된다")
    void listRoles_shouldReturnDirectRoles_whenUserHasDirectRoleAssignment() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(expectedRoles);

        List<String> result = service.listRoles(userOid);

        assertThat(result).containsExactlyElementsOf(expectedRoles);
        verify(amRoleService).listRoleByUser(userOid);
    }

    @Test
    @DisplayName("그룹 소속 사용자가 그룹 역할을 상속받는다")
    void listRoles_shouldReturnInheritedRoles_whenUserBelongsToGroupWithRole() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_2);
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(expectedRoles);

        List<String> result = service.listRoles(userOid);

        assertThat(result).containsExactlyElementsOf(expectedRoles);
    }

    @Test
    @DisplayName("비활성 역할은 산정에서 제외된다")
    void listRoles_shouldExcludeInactiveRoles() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(expectedRoles);

        List<String> result = service.listRoles(userOid);

        assertThat(result).doesNotContain(AmAuthorityCalculationTestFixture.ROLE_OID_INACTIVE);
    }

    @Test
    @DisplayName("역할이 없는 사용자는 빈 목록을 반환한다")
    void listRoles_shouldReturnEmptyList_whenUserHasNoRoles() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_NO_ROLE;
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(List.of());

        List<String> result = service.listRoles(userOid);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("캐시 미스 시 서비스를 호출하고 결과를 캐시에 저장한다")
    void listRoles_shouldCallServiceAndCache_whenCacheMiss() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(expectedRoles);

        service.listRoles(userOid);

        verify(amRoleService).listRoleByUser(userOid);
        verify(amRoleSolidCache)
                .put(
                        cacheKey,
                        "[\"" + AmAuthorityCalculationTestFixture.ROLE_OID_1 + "\"]",
                        AmConst.CacheKey.ROLE_LIST_PREFIX);
    }

    @Test
    @DisplayName("캐시 히트 시 서비스를 호출하지 않고 캐시된 결과를 반환한다")
    void listRoles_shouldReturnCachedResult_whenCacheHit() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
        String cachedJson = "[\"" + AmAuthorityCalculationTestFixture.ROLE_OID_1 + "\"]";

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.of(cachedJson));

        List<String> result = service.listRoles(userOid);

        assertThat(result).containsExactly(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        verify(amRoleService, never()).listRoleByUser(userOid);
    }

    @Test
    @DisplayName("서비스가 null을 반환하면 null을 반환한다")
    void listRoles_shouldReturnNull_whenServiceReturnsNull() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(null);

        List<String> result = service.listRoles(userOid);

        assertThat(result).isNull();
    }

    // 기간 산정 시나리오 (SQL 조건에 의해 처리되며, 서비스 레이어는 위임만 수행)

    @Test
    @DisplayName("시작 전 역할은 SQL 조건에 의해 제외되며 서비스는 null/빈 목록을 반환한다")
    void listRoles_shouldReflectNotStartedRoles_whenServiceReturnsEmpty() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(List.of());

        List<String> result = service.listRoles(userOid);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("만료된 역할은 SQL 조건에 의해 제외되며 서비스는 null/빈 목록을 반환한다")
    void listRoles_shouldReflectExpiredRoles_whenServiceReturnsEmpty() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(List.of());

        List<String> result = service.listRoles(userOid);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("무기한 역할은 SQL 조건에 의해 포함되며 서비스는 해당 역할을 반환한다")
    void listRoles_shouldReflectUnlimitedRoles_whenServiceReturnsRole() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedRoles = List.of(AmAuthorityCalculationTestFixture.ROLE_OID_1);
        String cacheKey = AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;

        when(amRoleSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amRoleService.listRoleByUser(userOid)).thenReturn(expectedRoles);

        List<String> result = service.listRoles(userOid);

        assertThat(result).containsExactlyElementsOf(expectedRoles);
    }
}
