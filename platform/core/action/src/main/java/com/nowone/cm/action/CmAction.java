package com.nowone.cm.action;

/**
 * 일반화된 HTTP 커맨드 인터페이스.
 *
 * <p>전달받은 {@code param}을 바탕으로 단위 작업을 수행하며, {@code null} 처리와 예외 코드
 * 전달, 반환값 정책은 구현체 및 상위 호출 계약을 따릅니다.</p>
 *
 * @param <T> 요청 파라미터 타입
 * @param <R> 결과 반환 타입
 */
public interface CmAction<T, R> {

    /**
     * 액션을 수행한다.
     *
     * @param param 요청 파라미터({@code null} 허용 여부 및 필수 값 검증은 구현체 계약 따름)
     * @return 실행 결과(구현체 계약에 따른 결과 객체 또는 {@code null})
     * @throws RuntimeException 액션 실행 중 발생한 모든 비검사 예외({@link com.nowone.cm.exception.CmException} 및 예외 코드 포함 가능)
     */
    R perform(T param);
}
