package com.nowone.web.cm.http;

public interface CmWebResponse {
    /** 어댑터의 임시 상태 정리 지점이다. 기본 구현은 응답을 재설정하거나 종료하지 않는다. */
    default void clear() {}
}
