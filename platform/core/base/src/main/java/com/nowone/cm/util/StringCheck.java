/*
 * Copyright 2022 NowOne ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 * http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

/**
 * 문자열 검사 유틸리티.
 */
public final class StringCheck {

    private StringCheck() {
        throw new AssertionError("No StringCheck instances");
    }

    /**
     * null 또는 빈 문자열(공백 포함)을 검사한다.
     *
     * @param value 문자열
     * @return true이면 null 또는 빈 문자열
     */
    public static boolean isEmpty(String value) {
        return isEmpty(value, true);
    }

    /**
     * null 또는 빈 문자열을 검사한다.
     *
     * @param value 문자열
     * @param trim 공백 제거 후 검사 여부
     * @return true이면 null 또는 빈 문자열
     */
    public static boolean isEmpty(String value, boolean trim) {
        if (value == null) {
            return true;
        }

        return trim ? value.trim().isEmpty() : value.isEmpty();
    }

    /**
     * null도 아니고 빈 문자열도 아닌지 검사한다.
     *
     * @param value 문자열
     * @return true이면 값이 존재함
     */
    public static boolean isNotEmpty(String value) {
        return isNotEmpty(value, true);
    }

    /**
     * null도 아니고 빈 문자열도 아닌지 검사한다.
     *
     * @param value 문자열
     * @param trim 공백 제거 후 검사 여부
     * @return true이면 값이 존재함
     */
    public static boolean isNotEmpty(String value, boolean trim) {
        return !isEmpty(value, trim);
    }
}
