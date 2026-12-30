package com.nowone.am.inter;

/** 솔루션이 화면과 GraphQL에 추가하는 거부 조건. 요청을 허용할 권한은 부여하지 않는다. */
@FunctionalInterface
public interface AmAccessRestriction {
    /** 지정한 사용자와 자원에 대해 추가 차단이 필요할 때만 true를 반환한다. */
    boolean denies(String userOid, String path);
}
