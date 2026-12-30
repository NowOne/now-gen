/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.validate.abst;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.validate.Validator;
import com.nowone.cm.validate.dto.ValidParam;
import java.util.function.IntPredicate;

public abstract class AbstractValidator implements Validator {

    /** 검사하는 필드 이름 id */
    protected final String nameMsgId;

    protected AbstractValidator(String nameMsgId) {
        this.nameMsgId = nameMsgId;
    }

    protected boolean isNumber(char c) {
        return c >= '0' && c <= '9';
    }

    protected boolean isEnglishLowerCase(char c) {
        return c >= 'a' && c <= 'z';
    }

    protected boolean isEnglishUpperCase(char c) {
        return c >= 'A' && c <= 'Z';
    }

    protected boolean isEnglish(char c) {
        return isEnglishLowerCase(c) || isEnglishUpperCase(c);
    }

    protected boolean isEnglishNumber(char c) {
        return isEnglishLowerCase(c) || isEnglishUpperCase(c) || isNumber(c);
    }

    protected String getNameMsgId() {
        return this.nameMsgId;
    }

    protected long countMatching(char[] value, IntPredicate pred) {
        long n = 0;
        for (char c : value) {
            if (pred.test(c)) {
                n++;
            }
        }

        return n;
    }

    protected boolean isUpper(char c) {
        return isEnglishUpperCase(c);
    }

    /** null 검사 후 정책 인자를 정수로 해석한다. 파서 예외의 원문은 전달하지 않는다. */
    protected static int parseThreshold(String argument) {
        try {
            return Integer.parseInt(argument);
        } catch (NumberFormatException ignored) {
            throw new IllegalArgumentException("Validation policy arg0 must be a 32-bit integer.");
        }
    }

    /** 최솟값이 정해진 규칙에는 파싱 후 범위 검사를 적용한다. */
    protected static int parseThreshold(String argument, int minimum) {
        int threshold = parseThreshold(argument);
        if (threshold < minimum) {
            throw new IllegalArgumentException("Validation policy threshold is below the allowed minimum.");
        }
        return threshold;
    }

    protected void checkNull(ValidParam validParam, boolean isCheckArg0) {
        if (validParam.getValue() == null) {
            throw validationError(validParam, ValidatorErrorCode.VALIDATOR_VALUE_IS_NULL);
        }
        if (isCheckArg0 && validParam.getArg0() == null) {
            throw validationError(validParam, ValidatorErrorCode.VALIDATOR_ARGUMENT_IS_NULL, "arg0");
        }
    }

    /** 필수 인자가 확인된 문자 개수 규칙에 적용한다. 0 이하인 규칙은 기존처럼 건너뛴다. */
    protected boolean checkMinimumCount(ValidParam param, IntPredicate matches, ValidatorErrorCode code) {
        int minimum = parseThreshold(param.getArg0());
        if (minimum > 0 && countMatching(param.getValue(), matches) < minimum) {
            throw validationError(param, code, param.getArg0());
        }
        return true;
    }

    private String fieldName(ValidParam param) {
        return param.getNameMsgId() != null ? param.getNameMsgId() : getNameMsgId();
    }

    protected CmException validationError(ValidParam param, ValidatorErrorCode code) {
        String field = fieldName(param);
        return new CmException(field, code, new String[] {field});
    }

    /** 두 번째 인자가 null인 경우에도 필드명만 전달하는 규칙과 구분한다. */
    protected CmException validationError(ValidParam param, ValidatorErrorCode code, String argument) {
        String field = fieldName(param);
        return new CmException(field, code, new String[] {field, argument});
    }
}
