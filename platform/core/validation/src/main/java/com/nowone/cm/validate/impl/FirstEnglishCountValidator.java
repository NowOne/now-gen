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
 * 시작 문자가 영어 알파벳인 개수
 * @author nowone
 *
 */
public class FirstEnglishCountValidator extends AbstractValidator {

    public FirstEnglishCountValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "FIRST_ENGLISH_COUNT";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);

        char[] value = validParam.getValue();
        String arg0 = validParam.getArg0();

        int minCount = parseThreshold(arg0, 0);
        if (minCount > value.length) {
            // value의 길이가 minCount 길이 보다 크면
            minCount = value.length;
        }

        for (int i = 0; i < minCount; i++) {
            char c = value[i];
            if (!isEnglish(c)) {
                throw validationError(validParam, ValidatorErrorCode.VALIDATOR_FIRST_ENGLISH_COUNT_ERROR, arg0);
            }
        }

        return true;
    }
}
