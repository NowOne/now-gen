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
 * 알파벳 숫자 특수 문자문 입력 가능
 * @author nowone
 *
 */
public class AlphaNumSpecialCharValidator extends AbstractValidator {

    public AlphaNumSpecialCharValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "ALPHA_NUM_SPECIAL_CHAR";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, false);
        String allowed = validParam.getArg0();
        for (char c : validParam.getValue()) {
            if (!isEnglishNumber(c) && (allowed == null || allowed.indexOf(c) < 0)) {
                throw validationError(validParam, ValidatorErrorCode.VALIDATOR_ALPHA_NUM_SPECIAL_CHAR_ERROR, allowed);
            }
        }
        return true;
    }
}
