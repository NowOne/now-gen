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
 * 동일 문자 반복 (aa, bbb, ccc)
 * @author nowone
 *
 */
public class RepeatCountValidator extends AbstractValidator {

    public RepeatCountValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "REPEAT_COUNT";
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);

        char[] value = validParam.getValue();
        String arg0 = validParam.getArg0();

        // 동일 문자의 연속 반복을 거부하는 임계값
        int minCount = parseThreshold(arg0, 2);

        char preChar = 0; // sentinel: char 기본값
        int repeatCount = 0;
        for (char c : value) {
            repeatCount = (c == preChar) ? repeatCount + 1 : 1;
            if (repeatCount >= minCount) {
                throw validationError(
                        validParam, ValidatorErrorCode.VALIDATOR_CHAR_REPEAT_COUNT_ERROR, String.valueOf(minCount));
            }
            preChar = c;
        }

        return true;
    }
}
