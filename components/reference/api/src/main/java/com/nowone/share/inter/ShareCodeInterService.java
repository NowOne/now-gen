package com.nowone.share.inter;

/** 다른 업무가 신규로 지정하는 운영 코드의 유효성을 검사한다. */
@FunctionalInterface
public interface ShareCodeInterService {
    /** 호출자의 쓰기 트랜잭션에서 코드가 현재 선택 가능한지 확인하고 커밋까지 해당 행을 잠근다. */
    void requireSelectable(String codeType, String oid);
}
