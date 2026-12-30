package com.nowone.am.inter;

/** 조회 권한을 통과한 메뉴 후보에만 적용하는 노출 정책. 실제 호출 권한은 별도로 검사한다. */
@FunctionalInterface
public interface AmMenuPolicy {
    enum Mode {
        PUBLIC,
        AUTHENTICATED,
        PERMISSION,
        INHERIT,
        HIDDEN,
        CUSTOM
    }

    /** 지정이 없으면 null을 반환한다. 권한이 연결되지 않은 미지정 메뉴는 숨긴다. */
    Mode mode(String clientOid, String resourceOid);

    /** 사용자 정의 조건에는 명시적인 허용이 필요하다. */
    default boolean allows(String userOid, String clientOid, String resourceOid) {
        return false;
    }
}
