/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.util;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CMS 라우트 경로·로케일 정규화 유틸.
 *
 * <p>경로는 <strong>raw(percent-encoding 미적용)</strong> 정규화 form으로 저장한다.
 * DB의 UNIQUE 제약 {@code (cnt_locale, cnt_path)}이 정규화된 raw path를
 * 기준으로 동작해야 대소문자나 인코딩 차이로 중복을 우회할 수 없기 때문이다.
 * 인코딩은 URL 조합 시점에 수행하며, 조회 시에는 입력값을 동일한 규칙으로 정규화한
 * 뒤 저장값과 비교한다. 따라서 {@code /한글}과 {@code /%ED%95%9C%EA%B8%80}은
 * 같은 경로로 취급된다.</p>
 *
 * <p>percent-decoding은 query/fragment 제거보다 먼저 수행하고 {@code +}를 보존한다.
 * {@code ..} 세그먼트는 직전 세그먼트를 제거하며 루트를 넘지 않고, {@code .}는 제거한다.</p>
 */
public final class CmsRoutePath {

    /** DBML `cnt_path VARCHAR(300)`과 일치하는 최대 길이. */
    public static final int MAX_PATH_LENGTH = 300;

    /** DBML `cnt_locale VARCHAR(10)`과 일치하는 최대 길이. */
    public static final int MAX_LOCALE_LENGTH = 10;

    /** 공개 주소 입력에는 정규화로 의미가 바뀌지 않는 경로만 허용한다. */
    public static boolean isSitePath(String path) {
        return path != null
                && path.length() <= MAX_PATH_LENGTH
                && path.matches("(/[\\p{L}\\p{N}._~-]+)+")
                && path.equals(normalizePath(path));
    }

    /** 정적 유틸리티의 인스턴스 생성을 막는다. */
    private CmsRoutePath() {
        throw new AssertionError("No CmsRoutePath instances");
    }

    /**
     * 경로를 정규화한다.
     *
     * <p>처리 순서:</p>
     * <ol>
     *   <li>앞뒤 공백 제거</li>
     *   <li>percent-encoding을 UTF-8로 해제(저장 형태는 raw, {@code +} 보존)</li>
     *   <li>query({@code ?...})와 fragment({@code #...}) 제거</li>
     *   <li>스킴과 authority 제거({@code http://host/path} → {@code /path})</li>
     *   <li>{@code ..}는 직전 세그먼트를 제거하되 루트를 넘지 않고, {@code .}는 제거</li>
     *   <li>{@code /}로 시작하도록 보정</li>
     *   <li>연속된 {@code /}를 하나로 축약</li>
     *   <li>trailing slash 제거(루트 경로 {@code /}는 유지)</li>
     * </ol>
     *
     * @param path 원본 경로
     * @return 정규화된 경로. 입력이 null이거나 공백이면 null.
     */
    public static String normalizePath(String path) {
        if (path == null) {
            return null;
        }

        String value = path.trim();

        if (value.isEmpty()) {
            return null;
        }

        // percent-decoding을 먼저 수행하므로 인코딩된 query/fragment 구분자도 제거된다.
        value = decode(value);

        // query와 fragment 제거
        int cut = value.length();
        int queryIndex = value.indexOf('?');
        if (queryIndex >= 0) {
            cut = queryIndex;
        }

        int fragmentIndex = value.indexOf('#');
        if (fragmentIndex >= 0) {
            cut = Math.min(cut, fragmentIndex);
        }

        value = value.substring(0, cut);

        // 스킴과 authority 제거
        int schemeIndex = value.indexOf("://");
        if (schemeIndex >= 0) {
            int pathIndex = value.indexOf('/', schemeIndex + 3);
            value = pathIndex == -1 ? "" : value.substring(pathIndex);
        }

        // 세그먼트 단위로 탐색을 해석하고 루트 위로는 이동하지 않는다.
        List<String> segments = new ArrayList<>();
        for (String segment : value.split("/", -1)) {
            if ("..".equals(segment)) {
                while (!segments.isEmpty() && segments.getLast().isEmpty()) {
                    segments.removeLast();
                }
                if (!segments.isEmpty()) {
                    segments.removeLast();
                }
            } else if (!".".equals(segment)) {
                segments.add(segment);
            }
        }
        value = String.join("/", segments);

        // 루트 보장
        if (!value.startsWith("/")) {
            value = "/" + value;
        }

        // 연속 슬래시 축약
        value = value.replaceAll("/{2,}", "/");

        // trailing slash 제거 (루트는 유지)
        while (value.length() > 1 && value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }

        return value;
    }

    /**
     * percent-encoding을 해제한다.
     *
     * <p>UTF-8로 해제하며 {@code +}는 공백으로 바꾸지 않는다. 잘못된 percent 표기가 하나라도
     * 있으면 기존 계약대로 전체 원문을 유지한다.</p>
     *
     * @param value 원본 문자열
     * @return 해제된 문자열
     */
    protected static String decode(String value) {
        int index = value == null ? -1 : value.indexOf('%');
        if (index == -1) {
            return value;
        }
        StringBuilder decoded = new StringBuilder(value.length());
        int start = 0;
        while (index != -1) {
            decoded.append(value, start, index);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            // 첫 %를 이미 확인했다. 한 번에 한 바이트를 소비하거나 원문을 반환한다.
            do {
                if (index + 2 >= value.length()) {
                    return value;
                }
                int high = Character.digit(value.charAt(index + 1), 16);
                int low = Character.digit(value.charAt(index + 2), 16);
                if (high < 0 || low < 0) {
                    return value;
                }
                bytes.write((high << 4) + low);
                index += 3;
            } while (index < value.length() && value.charAt(index) == '%');
            decoded.append(bytes.toString(StandardCharsets.UTF_8));
            start = index;
            index = value.indexOf('%', start);
        }
        return decoded.append(value, start, value.length()).toString();
    }

    /**
     * 경로가 유효한지 검사한다.
     *
     * <p>정규화 결과가 존재하고 최대 길이를 넘지 않아야 한다.</p>
     *
     * @param path 원본 경로
     * @return 유효하면 true
     */
    public static boolean isValidPath(String path) {
        String normalized = normalizePath(path);

        return normalized != null && !normalized.isEmpty() && normalized.length() <= MAX_PATH_LENGTH;
    }

    /**
     * 경로 길이가 DBML 정의 범위를 넘는지 검사한다.
     *
     * @param path 원본 경로
     * @return 길이 초과이면 true
     */
    public static boolean isPathTooLong(String path) {
        String normalized = normalizePath(path);

        return normalized != null && normalized.length() > MAX_PATH_LENGTH;
    }

    /**
     * 로케일을 정규화한다.
     *
     * <p>trim → 소문자 → {@code _}를 {@code -}로 변환 → BCP-47 language tag 형태 검증.</p>
     *
     * @param locale 원본 로케일
     * @return 정규화된 로케일. 입력이 null, 공백 또는 잘못된 형식이면 null. 길이는 별도로 검증한다.
     */
    public static String normalizeLocale(String locale) {
        if (locale == null) {
            return null;
        }

        String value = locale.trim().toLowerCase(Locale.ROOT).replace('_', '-');

        if (!isLanguageTag(value)) {
            return null;
        }

        return value;
    }

    /**
     * 로케일이 유효한지 검사한다.
     *
     * @param locale 원본 로케일
     * @return 유효하면 true
     */
    public static boolean isValidLocale(String locale) {
        String normalized = normalizeLocale(locale);

        return normalized != null && normalized.length() <= MAX_LOCALE_LENGTH;
    }

    /**
     * BCP-47 language tag 형태인지 검사한다.
     *
     * <p>{@code ko}, {@code ko-kr}, {@code en-us}, {@code zh-hant-tw} 형태를 허용하고
     * 첫 언어는 영문자 2~8자, 하위 태그는 영숫자 1~8자만 허용한다.
     * 숫자로 시작하는 언어와 빈 세그먼트, 비 ASCII 문자는 거부한다.</p>
     *
     * @param value 검사 대상
     * @return 유효한 language tag이면 true
     */
    protected static boolean isLanguageTag(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }

        return value.matches("[a-zA-Z]{2,8}(-[a-zA-Z0-9]{1,8})*");
    }
}
