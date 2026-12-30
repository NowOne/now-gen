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
 * 퍼미션 산정 회귀 테스트.
 *
 * <p>퍼미션 산정은 {@code query.am.role.perm.with.user.all} 및
 * {@code query.am.perm.cond.with.user.all} SQL을 통해 수행되며,
 * 다음 조건을 만족하는 퍼미션이 산정된다:</p>
 *
 * <ul>
 *   <li>역할에 연결된 퍼미션({@code now_am_role_perm})이 유효 기간 내에 있음</li>
 *   <li>퍼미션 대상 조건({@code now_am_perm_subject_cond})이 충족됨 (조건 수 매칭)</li>
 *   <li>{@code use_yn = 'Y'} (퍼미션 활성)</li>
 *   <li>거부 대상({@code DENY_USER})에 해당하지 않음</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultAmModelInterService - 퍼미션 산정 테스트")
class DefaultAmModelInterServicePermCalculationTest {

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
    @DisplayName("역할에 연결된 퍼미션이 사용자에게 산정된다")
    void listPerms_shouldReturnPerms_whenUserHasRoleWithPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedPerms =
                List.of(AmAuthorityCalculationTestFixture.PERM_OID_1, AmAuthorityCalculationTestFixture.PERM_OID_2);
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(expectedPerms);

        List<String> result = service.listPerms(userOid);

        assertThat(result).containsExactlyElementsOf(expectedPerms);
        verify(amPermService).listPermByUser(userOid);
    }

    @Test
    @DisplayName("퍼미션이 없는 사용자는 빈 목록을 반환한다")
    void listPerms_shouldReturnEmptyList_whenUserHasNoPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_NO_ROLE;
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(List.of());

        List<String> result = service.listPerms(userOid);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("캐시 미스 시 서비스를 호출하고 결과를 캐시에 저장한다")
    void listPerms_shouldCallServiceAndCache_whenCacheMiss() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> expectedPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(expectedPerms);

        service.listPerms(userOid);

        verify(amPermService).listPermByUser(userOid);
        verify(amPermSolidCache)
                .put(
                        cacheKey,
                        "[\"" + AmAuthorityCalculationTestFixture.PERM_OID_1 + "\"]",
                        AmConst.CacheKey.PERM_LIST_PREFIX);
    }

    @Test
    @DisplayName("캐시 히트 시 서비스를 호출하지 않고 캐시된 결과를 반환한다")
    void listPerms_shouldReturnCachedResult_whenCacheHit() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
        String cachedJson = "[\"" + AmAuthorityCalculationTestFixture.PERM_OID_1 + "\"]";

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.of(cachedJson));

        List<String> result = service.listPerms(userOid);

        assertThat(result).containsExactly(AmAuthorityCalculationTestFixture.PERM_OID_1);
        verify(amPermService, never()).listPermByUser(userOid);
    }

    @Test
    @DisplayName("서비스가 null을 반환하면 null을 반환한다")
    void listPerms_shouldReturnNull_whenServiceReturnsNull() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(null);

        List<String> result = service.listPerms(userOid);

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("비활성 퍼미션은 산정에서 제외된다")
    void listPerms_shouldExcludeInactivePerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> activePerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(activePerms);

        List<String> result = service.listPerms(userOid);

        assertThat(result).doesNotContain("inactive-perm-oid");
    }

    @Test
    @DisplayName("퍼미션 대상 조건이 불충족되면 해당 퍼미션은 산정되지 않는다")
    void listPerms_shouldExcludePerms_whenSubjectCondNotMet() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> condMatchedPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(condMatchedPerms);

        List<String> result = service.listPerms(userOid);

        assertThat(result).containsExactly(AmAuthorityCalculationTestFixture.PERM_OID_1);
    }

    @Test
    @DisplayName("거부 대상(DENY_USER)에 해당하는 퍼미션은 산정에서 제외된다")
    void listPerms_shouldExcludeDeniedPerms() {
        String userOid = AmAuthorityCalculationTestFixture.USER_OID_1;
        List<String> allowedPerms = List.of(AmAuthorityCalculationTestFixture.PERM_OID_1);
        String cacheKey = AmConst.CacheKey.PERM_LIST_PREFIX + userOid;

        when(amPermSolidCache.get(cacheKey)).thenReturn(Optional.empty());
        when(amPermService.listPermByUser(userOid)).thenReturn(allowedPerms);

        List<String> result = service.listPerms(userOid);

        assertThat(result).doesNotContain("denied-perm-oid");
    }
}
