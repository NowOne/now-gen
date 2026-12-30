package com.nowone.cm.http.service.abst;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Objects;

/**
 * HttpLoginSuccessService의 골격 구현체.
 * 공통 전/후처리 로직을 제공하며, 구체적 처리는 서브클래스에 위임한다.
 */
public abstract class AbstractHttpLoginSuccessService implements HttpLoginSuccessService {
    /**
     * {@inheritDoc}
     *
     * <p>전처리, 사용자 정의 처리, 후처리를 차례로 호출한다. 훅의 예외는 그대로 전파하며,
     * 중단된 훅 이후의 훅은 실행하지 않는다.</p>
     */
    @Override
    public final CmUserInfo handle(
            CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid) {
        Objects.requireNonNull(userInfo, "userInfo must not be null");
        if (sid == null || sid.isBlank()) {
            throw new IllegalArgumentException("sid must not be blank");
        }
        HttpSession originalSession = request.getSession();
        beforeHandle(userInfo, request, response);
        CmUserInfo processed = doHandle(userInfo, request, response);
        if (processed == null) {
            throw new IllegalStateException("doHandle must not return null");
        }
        // 세션 ID 변경은 허용하되, 무효화 후 교체된 세션에 SID가 넘어가지 않도록 한다.
        HttpSession current = request.getSession(false);
        if (current == null || !originalSession.getId().equals(current.getId())) {
            throw new IllegalStateException("로그인 후처리 중 세션이 종료됐습니다.");
        }
        afterHandle(processed, request, response, sid);
        return processed;
    }

    /**
     * 사용자 정의 처리 전에 원본 사용자 정보에 대한 전처리를 수행한다.
     *
     * @param userInfo 원본 사용자 정보
     * @param request 호출자가 전달한 요청
     * @param response 호출자가 전달한 응답 ({@code null} 허용)
     */
    protected void beforeHandle(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {
        // 기본 전처리 없음.
    }

    /**
     * 사용자 정의 처리에서 반환된 객체에 대한 후처리를 수행한다.
     *
     * @param userInfo 사용자 정의 처리 결과
     * @param request 호출자가 전달한 요청
     * @param response 호출자가 전달한 응답 ({@code null} 허용)
     * @param sid 성공 이력 기록 직전에 연결할 발급 SID
     */
    protected void afterHandle(
            CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid) {
        // 기본 후처리 없음.
    }

    /**
     * 로그인 성공에 필요한 구현체별 처리를 수행한다.
     *
     * @param userInfo 원본 사용자 정보
     * @param request 호출자가 전달한 요청
     * @param response 호출자가 전달한 응답 ({@code null} 허용)
     * @return 후처리와 호출자에게 전달할 사용자 정보 (null 불가)
     */
    protected abstract CmUserInfo doHandle(
            CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response);
}
