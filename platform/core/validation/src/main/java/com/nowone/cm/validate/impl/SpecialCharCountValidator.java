/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.validate.impl;

import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.validate.abst.AbstractValidator;
import com.nowone.cm.validate.dto.ValidParam;

/** 지정된 특수 문자의 최소 개수를 검사한다. */
public class SpecialCharCountValidator extends AbstractValidator {

    public SpecialCharCountValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "SPECIAL_CHAR_COUNT";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);
        String specialChars = validParam.getArg1();
        if (specialChars == null) {
            throw validationError(validParam, ValidatorErrorCode.VALIDATOR_ARGUMENT_IS_NULL, "arg1");
        }
        return checkMinimumCount(
                validParam, c -> specialChars.indexOf(c) >= 0, ValidatorErrorCode.VALIDATOR_SPECIAL_CHAR_COUNT_ERROR);
    }
}
