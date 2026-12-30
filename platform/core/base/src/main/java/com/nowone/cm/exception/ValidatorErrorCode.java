/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.exception;

public enum ValidatorErrorCode implements ErrorCode {

    // value is null
    VALIDATOR_VALUE_IS_NULL("error.validator.value.is.null"),

    // argument is null
    VALIDATOR_ARGUMENT_IS_NULL("error.validator.argument.is.null"),

    // 최대 크기 초과 에러
    VALIDATOR_MAX_LENGTH_ERROR("error.validator.max.length.error"),

    // 최소 크기 미만시에러
    VALIDATOR_MIN_LENGTH_ERROR("error.validator.min.length.error"),

    // 정규식(Pattern) 검사 에러
    VALIDATOR_PATTERN_ERROR("error.validator.pattern.error"),

    // 알파벳 대문자 최소 개수 에러
    VALIDATOR_UPPER_CASE_COUNT_ERROR("error.validator.upper.case.count.error"),

    // 알파벳 소문자 최소 개수 에러
    VALIDATOR_LOWER_CASE_COUNT_ERROR("error.validator.lower.case.count.error"),

    // 문자열(aa, bbb) 반복 에러
    VALIDATOR_CHAR_REPEAT_COUNT_ERROR("error.validator.char.repeat.count.error"),

    // 문자열(abc, 123) 연속된 문자 에러
    VALIDATOR_CHAR_CONTINUE_COUNT_ERROR("error.validator.char.continue.count.error"),

    // 특정한 문자열이 포함되어 있는지 여부
    VALIDATOR_CHAR_CONTAIN_ERROR("error.validator.char.contain.error"),

    // 아이디 생성 규칙 에러
    VALIDATOR_ID_GEN_RULES_ERROR("error.validator.id.gen.rules.error"),

    // 시작 문자가 영어 알파벳인 개수
    VALIDATOR_FIRST_ENGLISH_COUNT_ERROR("error.validator.first.english.count.error"),

    // 특정한 문자열이 포함 안되어 있는지 여부
    VALIDATOR_CHAR_NOT_CONTAIN_ERROR("error.validator.char.not.contain.error"),

    // 특수 문자 최소 개수 에러
    VALIDATOR_SPECIAL_CHAR_COUNT_ERROR("error.validator.special.char.count.error"),

    // 알파벳 숫자 특수 문자만 입력 가능합니다.
    VALIDATOR_ALPHA_NUM_SPECIAL_CHAR_ERROR("error.validator.alpha.num.special.char.error"),

    // 숫자 최소 개수 에러
    VALIDATOR_NUMBER_COUNT_ERROR("error.validator.number.count.error");

    private String msgId;

    private ValidatorErrorCode(String msgId) {
        this.msgId = msgId;
    }

    @Override
    public String getErrorId() {
        return this.name();
    }

    @Override
    public String getMsgId() {
        return msgId;
    }

    @Override
    public boolean isEqual(String error) {
        return this.getErrorId().equals(error);
    }
}
