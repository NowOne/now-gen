package com.nowone.share.persistence;

import java.util.Map;

/** 같은 스키마에서도 회사와 언어를 반드시 지정해 재정의만 저장한다. */
public interface ShareMessageRepository {
    Map<String, String> overrides(String company, String language);

    void replace(String company, String language, String key, String value);
}
