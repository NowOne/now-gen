package com.nowone.share.service;

import java.util.Map;

/** 회사는 인증한 요청에서 공급하고, 언어별 공통 원문은 모듈 자원에서 읽는다. */
public interface ShareMessageService {
    Map<String, String> messages(String company, String language);

    /** 빈 값이나 원문을 지정하면 해당 키의 재정의만 제거한다. */
    void change(String company, String language, String key, String value);
}
