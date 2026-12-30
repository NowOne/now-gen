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
 * 연속 문자 검사 (abc, bcd, 234, 12345)
 * @author nowone
 *
 */
public class ContinueCountValidator extends AbstractValidator {

    public ContinueCountValidator(String nameMsgId) {
        super(nameMsgId);
    }

    @Override
    public String getName() {
        return "CONTINUE_COUNT";
    }

    @Override
    public boolean check(ValidParam validParam) {

        checkNull(validParam, true);

        char[] value = validParam.getValue();
        String arg0 = validParam.getArg0();

        // 오름차순 연속 문자를 거부하는 임계값
        int minCount = parseThreshold(arg0, 2);

        int repeatCount = 1;
        char preChar = ' ';
        for (int i = 0, length = value.length; i < length; i++) {
            char thisChar = value[i];

            if (!isEnglishNumber(thisChar)) {
                repeatCount = 1;
                preChar = ' ';

                continue;
            }

            if (thisChar == (preChar + 1)) {
                repeatCount++;
            } else {
                repeatCount = 1;
            }

            if (repeatCount >= minCount) {
                throw validationError(validParam, ValidatorErrorCode.VALIDATOR_CHAR_CONTINUE_COUNT_ERROR, arg0);
            }

            preChar = thisChar;
        }

        return true;
    }
}
