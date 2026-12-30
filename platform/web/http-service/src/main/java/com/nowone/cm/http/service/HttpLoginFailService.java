package com.nowone.cm.http.service;

import com.nowone.cm.exception.CmException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 실패 후 후처리를 담당하는 서비스 인터페이스.
 *
 */
public interface HttpLoginFailService {

    /**
     * 로그인 실패 후 이력 기록 등의 후처리를 수행한다.
     *
     * @param ce 로그인 실패 원인을 담은 예외 (null 불가)
     * @param request  현재 HTTP 요청
     * @param response 현재 HTTP 응답 (응답이 없는 호출에서는 {@code null} 허용)
     * @throws CmException 후처리 실패 시
     */
    void handle(CmException ce, HttpServletRequest request, HttpServletResponse response);
}
