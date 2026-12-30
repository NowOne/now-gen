package com.nowone.am.service.impl;

import com.nowone.am.cmm.constant.AmConst;

/**
 * 보안·캐시 회귀 테스트를 위한 공통 픽스처.
 *
 * <p>HTTP 요청 단위 인가, GraphQL 작업 단위 인가, 캐시 무효화 테스트에서
 * 공통으로 사용할 사용자·역할·캐시 키 상수와 헬퍼를 제공한다.</p>
 *
 * <p>기존 {@link com.nowone.am.inter.impl.AmAuthorityCalculationTestFixture}의
 * OID 상수를 재사용하며, 보안·캐시 시나리오 전용 상수를 추가한다.</p>
 */
public final class AmSecurityCacheTestFixture {

    private AmSecurityCacheTestFixture() {}

    // -- 사용자 (보안·캐시 시나리오 전용) --

    /** 관리자 역할(ADMIN) 보유 사용자 */
    public static final String ADMIN_USER_OID = "admin-user-oid";

    /** 일반 사용자 (역할 없음 또는 일반 역할) */
    public static final String NORMAL_USER_OID = "normal-user-oid";

    /** 역할 없는 사용자 */
    public static final String NO_ROLE_USER_OID = "no-role-user-oid";

    /** 그룹 소속 사용자 (그룹 역할 상속) */
    public static final String GROUP_MEMBER_USER_OID = "group-member-user-oid";

    // -- 기존 픽스처 OID 재사용 --

    public static final String USER_OID_1 = "user-oid-1";
    public static final String USER_OID_2 = "user-oid-2";
    public static final String USER_OID_NO_ROLE = "user-oid-no-role";
    public static final String GROUP_OID_1 = "group-oid-1";
    public static final String ROLE_OID_1 = "role-oid-1";
    public static final String ROLE_OID_2 = "role-oid-2";
    public static final String ROLE_OID_INACTIVE = "role-oid-inactive";
    public static final String PERM_OID_1 = "perm-oid-1";
    public static final String PERM_OID_2 = "perm-oid-2";
    public static final String PERM_OID_PUBLIC = "perm-oid-public";
    public static final String MENU_PUBLIC_OID = "menu-public-oid";
    public static final String MENU_PERM_OID_1 = "menu-perm-oid-1";
    public static final String MENU_PERM_OID_2 = "menu-perm-oid-2";
    public static final String MENU_INACTIVE_OID = "menu-inactive-oid";
    public static final String PERM_HASH_OID_1 = "perm-hash-oid-1";

    // -- 캐시 키 생성 헬퍼 --

    /**
     * 역할 목록 캐시 키 생성.
     */
    public static String roleListCacheKey(String userOid) {
        return AmConst.CacheKey.ROLE_LIST_PREFIX + userOid;
    }

    /**
     * 퍼미션 목록 캐시 키 생성.
     */
    public static String permListCacheKey(String userOid) {
        return AmConst.CacheKey.PERM_LIST_PREFIX + userOid;
    }

    /**
     * 메뉴 목록 캐시 키 생성.
     */
    public static String menuListCacheKey(String userOid) {
        return AmConst.CacheKey.MENU_LIST_PREFIX + userOid;
    }

    // -- GraphQL 작업 이름 상수 --

    /** 역할 Query */
    public static final String ROLE_QUERY = "amRoleQuery";

    /** 역할 Mutation Gate */
    public static final String ROLE_MUTATION = "amRole";

    /** 퍼미션 Query */
    public static final String PERM_QUERY = "amPermQuery";

    /** 퍼미션 Mutation Gate */
    public static final String PERM_MUTATION = "amPerm";

    /** 리소스(메뉴) Query */
    public static final String RESOURCE_QUERY = "amResourceQuery";

    /** 리소스(메뉴) Mutation Gate */
    public static final String RESOURCE_MUTATION = "amResource";

    /** 역할-퍼미션 연결 Mutation Gate */
    public static final String ROLE_PERM_MUTATION = "amRolePerm";

    /** 역할-대상 연결 Mutation Gate */
    public static final String ROLE_SUBJECT_MUTATION = "amRoleSubject";

    /** 퍼미션-대상 연결 Mutation Gate */
    public static final String PERM_SUBJECT_MUTATION = "amPermSubject";

    /** 퍼미션 대상 조건 Mutation Gate */
    public static final String PERM_SUBJECT_COND_MUTATION = "amPermSubjectCond";

    /** 퍼미션 해시 Query */
    public static final String PERM_HASH_QUERY = "amPermHashQuery";

    /** 퍼미션 해시 Mutation Gate */
    public static final String PERM_HASH_MUTATION = "amPermHash";

    /** 퍼미션 해시 목록 Mutation Gate */
    public static final String PERM_HASH_LIST_MUTATION = "amPermHashList";

    // -- HTTP 보호 URL 패턴 --

    /** 관리자 서버 보호 URL (SecurityConfig.addRolesUrls) */
    public static final String[] PROTECTED_URLS = {"/hi/test", "/api/hi/test"};

    /** 공개 URL (permitAll) */
    public static final String[] PUBLIC_URLS = {"/server/alive", "/api/server/alive"};

    /** 관리자 로그인 URL */
    public static final String ADMIN_LOGIN_URL = "/mng/login";

    /** 관리자 로그아웃 URL */
    public static final String ADMIN_LOGOUT_URL = "/adm/logout";
}
