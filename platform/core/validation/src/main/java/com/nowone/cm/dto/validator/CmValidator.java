package com.nowone.cm.dto.validator;

/**
 * 유효성을 검증하는 인터페이스
 * @param <D>
 */
public interface CmValidator<D> {
    void validate(D target, String type);
}
