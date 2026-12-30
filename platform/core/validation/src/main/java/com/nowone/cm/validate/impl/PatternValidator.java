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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class PatternValidator extends AbstractValidator {

    private final ValidatorErrorCode errorCode;

    private static final Map<String, Pattern> PATTERN_CACHE = new ConcurrentHashMap<>();

    public PatternValidator(String nameMsgId) {
        this(nameMsgId, ValidatorErrorCode.VALIDATOR_PATTERN_ERROR);
    }

    public PatternValidator(String nameMsgId, ValidatorErrorCode errorCode) {
        super(nameMsgId);
        this.errorCode = errorCode;
    }

    @Override
    public String getName() {
        return "PATTERN";
    }

    protected boolean checkPattern(CharSequence value, String pattern) {
        return PATTERN_CACHE
                .computeIfAbsent(pattern, PatternValidator::compilePolicyPattern)
                .matcher(value)
                .matches();
    }

    /** 잘못된 정규식의 원문과 파서 예외를 진단에 포함하지 않는다. */
    private static Pattern compilePolicyPattern(String pattern) {
        try {
            return Pattern.compile(pattern);
        } catch (PatternSyntaxException ignored) {
            throw new IllegalArgumentException("Validation policy arg0 must be a valid regular expression.");
        }
    }

    @Override
    public boolean check(ValidParam validParam) {
        checkNull(validParam, true);

        char[] value = validParam.getValue();
        String arg0 = validParam.getArg0();

        if (!checkPattern(java.nio.CharBuffer.wrap(value), arg0)) {
            throw validationError(validParam, errorCode);
        }

        return true;
    }
}
