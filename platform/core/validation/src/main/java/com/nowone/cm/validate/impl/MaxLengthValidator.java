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

public class MaxLengthValidator extends AbstractValidator {

    public MaxLengthValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "MAX_LENGTH";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);

        char[] value = validParam.getValue();
        String arg0 = validParam.getArg0();

        int maxLength = parseThreshold(arg0, 0);

        int length = value.length;

        if (length > maxLength) {
            throw validationError(validParam, ValidatorErrorCode.VALIDATOR_MAX_LENGTH_ERROR, arg0);
        }

        return true;
    }
}
