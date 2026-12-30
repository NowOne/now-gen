package com.nowone.web.cm.http;

import java.util.List;

/**
 * 웹 어댑터에서 제공하는 공통 HTTP 요청 조회 계약이다.
 */
public interface CmWebRequest {

    /** 지정된 이름의 헤더 값을 목록으로 반환한다. */
    List<String> getHeaders(String name);

    /** 지정된 이름의 단일 헤더 값을 반환한다. */
    String getHeader(String name);

    /** 지정된 이름의 요청 매개변수 값을 목록으로 반환한다. */
    List<String> getParams(String name);

    /** 지정된 이름의 단일 매개변수 값을 반환한다. */
    String getParam(String key);

    /** 지정된 이름과 일치하는 쿠키 값만 요청 순서대로 반환하며, 없으면 빈 목록을 반환한다. */
    List<String> getCookieValues(String name);

    /** 지정된 이름과 일치하는 첫 쿠키 값을 반환하며, 없으면 {@code null}을 반환한다. */
    String getCookieValue(String name);

    /** 어댑터가 관리하는 임시 상태를 정리한다. 기본 구현은 아무 작업도 하지 않는다. */
    default void clear() {}
}
