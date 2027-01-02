package com.nowone.web.chat;

import java.net.URI;

/** 본문이 없는 깨우기 요청을 보낸다. 기기별 만료와 재시도는 호출자가 처리한다. */
public interface PushTransport {
    /** 등록할 기기에 전달할 Base64url VAPID 공개 키다. */
    String publicKey();

    /** 검증된 제공자 주소와 재시도 간 동일한 Topic을 받아 HTTP 응답 코드를 반환한다. */
    int send(URI endpoint, String topic) throws Exception;
}
