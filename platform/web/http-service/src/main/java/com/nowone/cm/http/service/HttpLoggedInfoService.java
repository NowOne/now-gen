package com.nowone.cm.http.service;

import com.nowone.cm.dto.CmUserInfo;
import jakarta.servlet.http.HttpServletRequest;

/**
 * http 로그인및 사용자 정보
 */
public interface HttpLoggedInfoService {

    CmUserInfo loginUser(HttpServletRequest request);

    default boolean isLogin(HttpServletRequest request) {
        return false;
    }
}
