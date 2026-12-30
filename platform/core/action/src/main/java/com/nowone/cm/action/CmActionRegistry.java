package com.nowone.cm.action;

import com.nowone.cm.exception.CmException;

/**
 * 이름 기반으로 {@link CmAction} 구현체를 등록하고 조회하는 레지스트리 계약입니다.
 *
 * <p>액션 이름은 {@code null}이나 공백만으로 이루어질 수 없으며, 등록·조회 시
 * {@link CmException} 예외 코드({@code NULL_ERROR}, {@code ALREADY_NAME_EXIST},
 * {@code NOT_FOUND})로 실패 사유를 전달합니다.</p>
 *
 * @param <T> 액션 요청 파라미터 타입
 * @param <R> 액션 실행 결과 반환 타입
 */
public interface CmActionRegistry<T, R> {

    /**
     * 이름으로 액션을 등록한다. 이미 등록된 이름이면 기존 액션을 보존한다.
     *
     * @param name 비어 있거나 공백만으로 이루어지지 않은 액션 이름
     * @param action {@code null}이 아닌 등록할 액션
     * @throws CmException 이름이 {@code null}, 빈 문자열 또는 공백뿐이거나 액션이 {@code null}이면
     *     {@code NULL_ERROR}, 이미 등록된 이름이면 {@code ALREADY_NAME_EXIST}
     */
    void register(String name, CmAction<T, R> action);

    /**
     * 이름으로 등록된 액션을 조회한다.
     *
     * @param name 비어 있거나 공백만으로 이루어지지 않은 액션 이름
     * @return 등록 시 전달한 동일한 액션 인스턴스. {@code null}을 반환하지 않는다.
     * @throws CmException 이름이 {@code null}, 빈 문자열 또는 공백뿐이면 {@code NULL_ERROR},
     *     유효한 이름이지만 등록되지 않았으면 {@code NOT_FOUND}
     */
    CmAction<T, R> getAction(String name);
}
