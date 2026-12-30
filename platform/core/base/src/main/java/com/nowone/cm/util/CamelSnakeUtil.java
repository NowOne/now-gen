/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

public class CamelSnakeUtil {

    /**
     * 입력을 소문자 스네이크 표기로 변환한다. 자세한 규칙은 {@link #toSnake(String, boolean)}을 따른다.
     *
     * @param source 변환할 문자열
     * @return 변환된 문자열. {@code null}과 빈 문자열은 그대로 반환한다.
     */
    public static String toSnake(String source) {
        return toSnake(source, false);
    }

    /**
     * 첫 문자는 구분자 없이 대소문자만 변환하고, 이후 원본의 대문자 앞에는 {@code _}를 추가한다.
     * 기존 밑줄(연속·후행 포함)과 공백은 정규화하지 않으며, 약어는 한 글자씩 분리한다
     * (예: 소문자 변환 시 {@code userID} → {@code user_i_d}).
     *
     * @param source 변환할 문자열
     * @param upper {@code true}면 대문자, {@code false}면 소문자로 변환
     * @return 변환된 문자열. {@code null}과 빈 문자열은 그대로 반환한다.
     */
    public static String toSnake(String source, boolean upper) {
        StringBuilder stringBuilder = new StringBuilder();

        if (source == null) {
            return source;
        }

        boolean isFirst = true;
        for (char c : source.toCharArray()) {
            char nc = upper ? Character.toUpperCase(c) : Character.toLowerCase(c);

            if (isFirst) {
                stringBuilder.append(nc);
                isFirst = false;
                continue;
            }

            if (Character.isUpperCase(c)) {
                stringBuilder.append('_').append(nc);
            } else {
                stringBuilder.append(nc);
            }
        }
        return stringBuilder.toString();
    }

    /**
     * 밑줄을 제거하고 그 다음 문자를 대문자로 바꾼다. 그 외 문자의 대소문자는 유지한다.
     *
     * @param source 변환할 문자열
     * @return 변환된 문자열. {@code null}과 빈 문자열은 그대로 반환한다.
     */
    public static String toCamel(String source) {
        return toCamel(source, false);
    }

    /**
     * 선행·후행 밑줄을 제거하고 연속한 밑줄은 하나의 구분자로 취급한다.
     * 구분자 다음 문자는 대문자로 바꾸므로 {@code _user}는 {@code User}가 된다.
     *
     * @param source 변환할 문자열
     * @param capitalizeFirstLetter {@code true}면 구분자 처리 후 비어 있지 않은 결과의 첫 글자를 대문자로 변환
     * @return 변환된 문자열. {@code null}은 그대로 반환하고, 빈 문자열이나 밑줄만 있는 입력은 빈 문자열을 반환한다.
     */
    public static String toCamel(String source, final boolean capitalizeFirstLetter) {
        if (source == null || source.isEmpty()) {
            return source;
        }

        StringBuilder builder = new StringBuilder(source.length());
        boolean capitalizeNext = false;
        for (int i = 0; i < source.length(); i++) {
            char current = source.charAt(i);
            if (current == '_') {
                capitalizeNext = true;
            } else {
                builder.append(capitalizeNext ? Character.toUpperCase(current) : current);
                capitalizeNext = false;
            }
        }

        String result = builder.toString();
        return capitalizeFirstLetter ? toCapital(result) : result;
    }

    /**
     * 첫 글자만 대문자로 바꾸고 나머지는 보존한다.
     *
     * @param source 변환할 문자열
     * @return 변환된 문자열. {@code null}과 빈 문자열은 그대로 반환한다.
     */
    public static String toCapital(String source) {
        if (source == null || source.isEmpty()) {
            return source;
        }

        return source.substring(0, 1).toUpperCase() + source.substring(1);
    }

    /**
     * 첫 글자만 소문자로 바꾸고 나머지는 보존한다.
     *
     * @param source 변환할 문자열
     * @return 변환된 문자열. {@code null}과 빈 문자열은 그대로 반환한다.
     */
    public static String toLower(String source) {
        if (source == null || source.isEmpty()) {
            return source;
        }

        return source.substring(0, 1).toLowerCase() + source.substring(1);
    }
}
