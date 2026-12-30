package com.nowone.cms.service;

import java.util.Map;

/** HTTP 라이브러리와 무관한 내부 웹훅 전달 포트. */
public interface CmsWebhookDeliverer {
    /** payload 원문을 JSON POST로 전달할 URL·헤더·타임아웃을 담는다. */
    record Request(String url, String body, Map<String, String> headers, int timeoutMs) {}

    /** HTTP 결과 또는 전송 실패 사유를 담는다. 정상 전송의 errorMessage는 null이다. */
    record Result(int statusCode, String body, String errorMessage) {}

    /** 외부 endpoint에 한 번 전달하고 결과를 반환한다. 재시도는 서비스가 담당한다. */
    Result deliver(Request request);
}
