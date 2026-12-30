package com.nowone.am.inter.impl;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.cm.constant.CmConst;

/**
 * 권한 산정 회귀 테스트를 위한 공통 픽스처.
 *
 * <p>테스트 데이터는 SQL 권한 산정 조건과 서비스 기본값 보정 로직을 반영하여 구성한다.</p>
 *
 * <p>역할, 기간, 퍼미션, 메뉴 산정의 기대값을 고정하기 위한 최소 테스트 데이터 집합을 제공한다.</p>
 */
public final class AmAuthorityCalculationTestFixture {

    private AmAuthorityCalculationTestFixture() {}

    // 사용자
    public static final String USER_OID_1 = "user-oid-1";
    public static final String USER_OID_2 = "user-oid-2";
    public static final String USER_OID_NO_ROLE = "user-oid-no-role";

    // 그룹
    public static final String GROUP_OID_1 = "group-oid-1";

    // 역할
    public static final String ROLE_OID_1 = "role-oid-1";
    public static final String ROLE_OID_2 = "role-oid-2";
    public static final String ROLE_OID_INACTIVE = "role-oid-inactive";

    // 퍼미션
    public static final String PERM_OID_1 = "perm-oid-1";
    public static final String PERM_OID_2 = "perm-oid-2";
    public static final String PERM_OID_PUBLIC = "perm-oid-public";

    // 리소스(메뉴)
    public static final String MENU_PUBLIC_OID = "menu-public-oid";
    public static final String MENU_PERM_OID_1 = "menu-perm-oid-1";
    public static final String MENU_PERM_OID_2 = "menu-perm-oid-2";
    public static final String MENU_INACTIVE_OID = "menu-inactive-oid";

    // 퍼미션 해시
    public static final String PERM_HASH_OID_1 = "perm-hash-oid-1";

    /**
     * 공개 메뉴 리소스 DTO 생성.
     * {@code permHashOid}가 {@code null}이면 공개 메뉴로 산정된다.
     */
    public static AmResource.DTO publicMenu(String oid, String name) {
        return AmResource.DTO
                .builder()
                .oid(oid)
                .resType("MENU")
                .resName(name)
                .resUrl("/" + oid)
                .permHashOid(null)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }

    /**
     * 퍼미션 기반 메뉴 리소스 DTO 생성.
     */
    public static AmResource.DTO permissionMenu(String oid, String name, String permHashOid) {
        return AmResource.DTO
                .builder()
                .oid(oid)
                .resType("MENU")
                .resName(name)
                .resUrl("/" + oid)
                .permHashOid(permHashOid)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }

    /**
     * 비활성 메뉴 리소스 DTO 생성.
     */
    public static AmResource.DTO inactiveMenu(String oid, String name) {
        return AmResource.DTO
                .builder()
                .oid(oid)
                .resType("MENU")
                .resName(name)
                .resUrl("/" + oid)
                .permHashOid(null)
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
    }

    /**
     * 아이콘과 i18n이 포함된 메뉴 리소스 DTO 생성.
     */
    public static AmResource.DTO menuWithIconAndI18n(String oid, String name, String icon, String i18n) {
        return AmResource.DTO
                .builder()
                .oid(oid)
                .resType("MENU")
                .resName(name)
                .resUrl("/" + oid)
                .resIcon(icon)
                .resI18n(i18n)
                .permHashOid(null)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }
}
