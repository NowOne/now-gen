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

/** 영문 대문자의 최소 개수를 검사한다. */
public class UpperCaseCountValidator extends AbstractValidator {

    public UpperCaseCountValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "UPPER_CASE_COUNT";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);
        return checkMinimumCount(
                validParam, c -> isEnglishUpperCase((char) c), ValidatorErrorCode.VALIDATOR_UPPER_CASE_COUNT_ERROR);
    }
}
