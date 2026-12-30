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

import java.util.Locale;

/**
 * Locale 관련 유틸리티.
 */
public final class LocaleUtil {

    private static final Locale DEFAULT_LOCALE = Locale.getDefault();

    private LocaleUtil() {
        throw new AssertionError("No LocaleUtil instances");
    }

    /**
     * 문자열을 Locale로 변환한다.
     *
     * <pre>
     * ko
     * ko_KR
     * ko-KR
     * en
     * en_US
     * en-US
     * </pre>
     *
     * 유효하지 않거나 빈 문자열인 경우 시스템 기본 Locale을 반환한다.
     *
     * @param localeString Locale 문자열
     * @return Locale
     */
    public static Locale getLocale(String localeString) {
        if (localeString == null) {
            return DEFAULT_LOCALE;
        }

        String tag = localeString.trim();
        if (tag.isEmpty()) {
            return DEFAULT_LOCALE;
        }

        tag = tag.replace('_', '-');

        Locale locale = Locale.forLanguageTag(tag);

        return locale.getLanguage().isEmpty() ? DEFAULT_LOCALE : locale;
    }

    /**
     * Locale을 문자열로 저장
     * Locale.KOREA : ko-KR
     * Locale.US: en-US
     *
     * @param locale
     * @return
     */
    public static String toLanguageTag(Locale locale) {

        if (locale == null) {
            return null;
        }

        return locale.toLanguageTag();
    }
}
