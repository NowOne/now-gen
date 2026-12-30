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

/**
 * value에 특정한 문자가 포함 안되어 있는지 검사
 * @author nowone
 *
 */
public class CharNotContainValidator extends AbstractValidator {

    public CharNotContainValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "CHAR_NOT_CONTAIN";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);
        String forbidden = validParam.getArg0();
        for (char c : validParam.getValue()) {
            if (forbidden.indexOf(c) >= 0) {
                throw validationError(validParam, ValidatorErrorCode.VALIDATOR_CHAR_NOT_CONTAIN_ERROR, forbidden);
            }
        }
        return true;
    }
}
