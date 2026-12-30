package com.nowone.cm.action;

/**
 * 등록된 액션을 이름으로 찾아 실행하고 결과를 반환하는 실행기 계약입니다.
 *
 * <p>실행 대상 이름({@code actionName})의 허용 규칙·{@code null} 처리, 입력 파라미터({@code param})
 * 전달 및 예외 코드({@link com.nowone.cm.exception.CmException} 등) 전파, 반환값 정책은
 * 구현체 및 대상 액션 계약에 따릅니다.</p>
 *
 * @param <T> 액션 요청 파라미터 타입
 * @param <R> 액션 실행 결과 반환 타입
 */
public interface CmActionExecutor<T, R> {

    /**
     * 지정된 이름의 액션을 파라미터로 실행하고 결과를 반환한다.
     *
     * @param actionName 실행할 액션 이름({@code null} 또는 공백 이름 허용 여부·예외는 구현체 계약 따름)
     * @param param 액션에 전달할 요청 파라미터(구현체·액션 계약에 따른 {@code null} 허용 여부 준수)
     * @return 액션 실행 결과(구현체·액션 계약에 따른 반환 객체 또는 {@code null})
     * @throws IllegalArgumentException {@code actionName}이나 {@code param}이 허용되지 않는 값인 경우(구현체 계약 따름)
     * @throws com.nowone.cm.exception.CmException 대상 액션 미존재 또는 실행 실패 시(관련 예외 코드 포함)
     * @throws RuntimeException 액션 실행 중 발생한 그 밖의 비검사 예외
     */
    R execute(String actionName, T param);
}
