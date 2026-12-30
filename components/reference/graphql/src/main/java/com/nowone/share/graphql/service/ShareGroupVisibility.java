package com.nowone.share.graphql.service;

/** 솔루션에서 현재 회사·사용자의 그룹별 표시 규칙을 결정한다. */
@FunctionalInterface
public interface ShareGroupVisibility {
    /** SHOW만 해당 노드의 상세 조회를 허용한다. 나머지는 그 자손의 처리 방식이다. */
    enum Mode {
        SHOW,
        PROMOTE,
        LIMIT_PATH,
        HIDE_SUBTREE
    }

    /** 맞춤 구현은 현재 요청에서 허용할 처리 방식을 반환한다. 판단할 수 없으면 하위를 숨긴다. */
    Mode mode(String oid);
}
