package com.nowone.web.cm.http.action;

import com.nowone.cm.exception.CmException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Set;
import org.springframework.ui.Model;

/**
 * HttpAction 파라미터
 */
public interface HttpParam {

    /** 현재 Servlet 요청을 반환한다. */
    HttpServletRequest getRequest();

    /** 현재 Servlet 응답을 반환한다. */
    HttpServletResponse getResponse();

    /** HTTP 메서드를 반환한다. */
    String getMethod();

    /** 지정한 파라미터의 첫 값 또는 값이 없으면 {@code null}을 반환한다. */
    String getParam(String name);

    /** 지정한 파라미터의 모든 값을 요청 순서로 반환하며, 값이 없으면 {@code null}을 반환한다. */
    String[] getParams(String name);

    /** 각 요청 파라미터의 첫 값을 변경할 수 없는 맵으로 반환한다. */
    Map<String, String> getParamMap();

    /** 요청 처리에 사용하는 뷰 모델을 반환한다. */
    Model getModel();

    /** 요청 속성을 지정한 타입으로 읽으며, 없으면 {@code null}을 반환한다. */
    <T> T getAttr(String name, Class<T> clazz);

    /** 지정한 이름으로 요청 속성을 설정한다. */
    void setAttr(String name, Object value);

    /** 지정한 요청 속성을 제거한다. */
    void removeAttr(String name);

    /** 세션을 새로 만들지 않고 기존 세션에서 속성을 읽으며, 세션 또는 속성이 없으면 {@code null}을 반환한다. */
    <T> T getSessionAttr(String name, Class<T> clazz);

    /**
     * 값이 {@code null}이 아니면 필요 시 세션을 생성하여 속성을 설정한다.
     * 값이 {@code null}이면 기존 세션의 속성만 제거하며 새 세션은 만들지 않는다.
     */
    void setSessionAttr(String name, Object value);

    /** 세션을 새로 만들지 않고 지정한 세션 속성을 제거한다. */
    void removeSessionAttr(String name);

    /**
     * 요청 파라미터를 입력 전용 DTO에 바인딩하는 호환 메서드다.
     * 호출자는 외부 입력으로 설정해도 되는 속성만 가진 DTO를 전달해야 한다.
     * 필드를 제한해야 한다면 {@link #bindAllowed(Class, boolean, Set)}을 사용한다.
     *
     * @param clazz 입력 DTO 클래스
     * @param isValidate 바인딩 성공 후 검증기가 등록되어 있을 때 실행할지 여부
     * @param <T> 입력 DTO 타입
     * @return 바인딩한 입력 DTO
     * @throws CmException DTO 생성 또는 바인딩에 실패하거나, 실행한 검증기가 오류를 보고한 경우.
     *     타입 변환 오류는 {@code isValidate} 값과 무관하게 실패한다.
     */
    <T> T bind(Class<T> clazz, boolean isValidate);

    /**
     * 요청 파라미터 중 허용 목록과 대소문자까지 일치하는 쓰기 가능한 최상위 속성만 바인딩한다.
     * 목록 밖의 입력은 반영하지 않는다.
     *
     * @param clazz 입력 DTO 클래스
     * @param isValidate 바인딩 성공 후 검증기가 등록되어 있을 때 실행할지 여부
     * @param allowedFields 비어 있지 않은 허용 속성 이름 집합
     * @param <T> 입력 DTO 타입
     * @return 바인딩한 입력 DTO
     * @throws CmException DTO 생성 또는 바인딩에 실패하거나, 실행한 검증기가 오류를 보고한 경우.
     *     타입 변환 오류는 {@code isValidate} 값과 무관하게 실패한다.
     * @throws IllegalArgumentException 허용 목록이 없거나 유효하지 않은 경우
     * @throws UnsupportedOperationException 구현체가 허용 목록 바인딩을 지원하지 않는 경우
     */
    default <T> T bindAllowed(Class<T> clazz, boolean isValidate, Set<String> allowedFields) {
        throw new UnsupportedOperationException("Allowlist binding is not supported");
    }
}
