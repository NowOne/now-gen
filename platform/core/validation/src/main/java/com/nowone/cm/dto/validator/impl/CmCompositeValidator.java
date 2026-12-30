package com.nowone.cm.dto.validator.impl;

import com.nowone.cm.dto.validator.CmValidator;
import java.util.Collections;
import java.util.List;

/**
 * 여러 Validator를 순서대로 검증하는 Validator
 * @param <D>
 */
public class CmCompositeValidator<D> implements CmValidator<D> {

    private final List<CmValidator<D>> validators;

    @SafeVarargs
    public CmCompositeValidator(CmValidator<D>... validators) {
        this(validators == null ? Collections.emptyList() : List.of(validators));
    }

    public CmCompositeValidator(List<CmValidator<D>> validators) {
        this.validators = validators != null ? List.copyOf(validators) : Collections.emptyList();
    }

    @Override
    public void validate(D target, String type) {
        for (CmValidator<D> validator : validators) {
            validator.validate(target, type);
        }
    }
}
