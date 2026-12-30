package com.nowone.web.cm.http;

public interface CmWebExchange {

    /** 교환에 연결된 요청을 반환한다. */
    CmWebRequest getRequest();

    /** 교환에 연결된 응답을 반환한다. */
    CmWebResponse getResponse();

    /** 요청에서 지정된 이름의 매개변수 값을 조회한다. */
    String getParam(String name);

    /** 요청 범위의 지정된 속성을 조회한다. */
    <T> T getRequestAttr(String name);

    /** 세션 범위의 지정된 속성을 조회한다. */
    <T> T getSessionAttr(String name);

    /** 요청·응답 어댑터의 정리를 호출한다. 요청 자체를 폐기하거나 세션을 무효화하지 않는다. */
    default void clear() {
        getRequest().clear();
        getResponse().clear();
    }
}
