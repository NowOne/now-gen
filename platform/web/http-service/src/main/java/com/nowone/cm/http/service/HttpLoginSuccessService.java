package com.nowone.cm.http.service;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 성공 후 후처리를 담당하는 서비스 인터페이스.
 * <p>
 * 인증 완료 직후 세션/토큰 발급, 감사 로그, 리다이렉트 URL 결정 등
 * 로그인 성공 시점에만 수행되어야 하는 작업을 정의한다.
 * </p>
 *
 * @see com.nowone.cm.http.service.HttpLoggedInfoService
 */
public interface HttpLoginSuccessService {

    /**
     * 로그인 성공 후 사용자 정보에 추가 처리(권한 매핑, 세션 동기화 등)를 수행한다.
     *
     * @param userInfo 인증 완료된 사용자 정보 (null 불가)
     * @param request  현재 HTTP 요청
     * @param response 현재 HTTP 응답 (응답이 없는 호출에서는 {@code null} 허용)
     * @param sid 권한 확인과 세션 ID 변경 후 성공 이력 저장 직전에 세션에 연결할 발급 SID (필수)
     * @return 후처리된 사용자 정보 (null 불가)
     * @throws CmException 후처리 실패 시
     * @throws NullPointerException 성공 템플릿에 {@code userInfo}가 {@code null}로 전달된 경우
     * @throws IllegalArgumentException SID가 없거나 비어 있을 때
     * @throws IllegalStateException 처리 훅이 null을 반환하거나 처리 중 세션이 무효화·교체된 경우
     */
    CmUserInfo handle(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid);
}
