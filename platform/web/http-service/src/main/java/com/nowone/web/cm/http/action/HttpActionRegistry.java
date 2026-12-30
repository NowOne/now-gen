package com.nowone.web.cm.http.action;

import org.springframework.validation.Validator;

public interface HttpActionRegistry {

    /**
     * URL을 액션 이름으로 변환한다.
     * @param url 요청 URL
     * @return 매핑된 액션 이름 (매핑 실패 시 null)
     */
    String getActionName(String url);

    /**
     * 액션 이름에 해당하는 Validator를 반환한다.
     * @param name 액션 이름
     * @param defaultValidator 기본 Validator
     * @return 매핑된 Validator 또는 defaultValidator
     */
    Validator getValidator(String name, Validator defaultValidator);
}
