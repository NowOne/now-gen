package com.nowone.cm.util;

import java.util.regex.Pattern;

/**
 * 컬럼을 암호화하여 저장하는 경우, 검색 및 조회 편의성을 위해 별도의 마스킹 컬럼을 생성
 */
public final class MaskingUtil {

    private static final char DEFAULT_MASK_CHAR = '*';

    private MaskingUtil() {}

    // =========================================================
    // 공통 마스킹
    // =========================================================

    public static String mask(String value, int visiblePrefix, int visibleSuffix) {
        return mask(value, visiblePrefix, visibleSuffix, DEFAULT_MASK_CHAR);
    }

    public static String mask(String value, int visiblePrefix, int visibleSuffix, char maskChar) {

        if (isBlank(value)) {
            return value;
        }

        if (visiblePrefix < 0 || visibleSuffix < 0) {
            throw new IllegalArgumentException("visiblePrefix and visibleSuffix must be >= 0");
        }

        String text = value.trim();
        int length = text.length();

        if (length <= 1) {
            return text;
        }

        if (length <= visiblePrefix + visibleSuffix) {
            return text.substring(0, 1) + repeat(maskChar, length - 1);
        }

        String prefix = text.substring(0, visiblePrefix);
        String suffix = text.substring(length - visibleSuffix);
        int maskLength = length - visiblePrefix - visibleSuffix;

        return prefix + repeat(maskChar, maskLength) + suffix;
    }

    /**
     * 뒤 N자리만 노출하고 나머지는 마스킹
     *
     * maskLast("01012345678", 4)
     * -> *******5678
     *
     * maskLast("15881234", 4)
     * -> ****1234
     */
    public static String maskLast(String value, int visibleSuffix) {
        if (isBlank(value)) {
            return value;
        }

        if (visibleSuffix < 0) {
            visibleSuffix = 2;
        }

        String text = value.trim();

        int length = text.length();
        if (length <= visibleSuffix) {
            return text;
        }

        int maskLength = length - visibleSuffix;
        return repeat(DEFAULT_MASK_CHAR, maskLength) + text.substring(maskLength);
    }

    // =========================================================
    // 이름 마스킹
    // =========================================================

    public static String maskName(String name) {
        return maskName(name, 1, 1);
    }

    public static String maskName(String name, int visiblePrefix, int visibleSuffix) {
        return mask(name, visiblePrefix, visibleSuffix);
    }

    // =========================================================
    // 이메일 마스킹
    // =========================================================

    public static String maskEmail(String email) {
        return maskEmail(email, 1, 1);
    }

    public static String maskEmail(String email, int visiblePrefix, int visibleSuffix) {
        return maskEmail(email, visiblePrefix, visibleSuffix, DEFAULT_MASK_CHAR);
    }

    public static String maskEmail(String email, int visiblePrefix, int visibleSuffix, char maskChar) {

        if (isBlank(email)) {
            return email;
        }

        String text = email.trim();
        int atIndex = text.indexOf('@');

        if (atIndex <= 0) {
            return mask(text, visiblePrefix, visibleSuffix, maskChar);
        }

        String localPart = text.substring(0, atIndex);
        String domain = text.substring(atIndex);

        return mask(localPart, visiblePrefix, visibleSuffix, maskChar) + domain;
    }

    // =========================================================
    // 전화번호 마스킹
    // =========================================================

    public static String maskPhone(String phone) {
        if (isBlank(phone)) {
            return phone;
        }

        String text = phone.trim();

        if (text.contains("-")) {
            return maskPhoneWithDelimiter(text, "-");
        }

        String digits = DataNormUtil.normalizPhone(text);
        int prefixLength = digits.startsWith("02") ? 2 : 3;

        return mask(digits, prefixLength, 4);
    }

    public static String maskPhone(String phone, int visiblePrefix, int visibleSuffix) {
        if (isBlank(phone)) {
            return phone;
        }

        String digits = DataNormUtil.normalizPhone(phone);
        return mask(digits, visiblePrefix, visibleSuffix);
    }

    public static String maskPhoneWithDelimiter(String phone, String delimiter) {
        if (isBlank(phone)) {
            return phone;
        }

        String text = phone.trim();

        if (isBlank(delimiter) || !text.contains(delimiter)) {
            return maskPhone(text);
        }

        String[] parts = text.split(Pattern.quote(delimiter));

        if (parts.length != 3) {
            return maskPhone(DataNormUtil.normalizPhone(text));
        }

        String first = parts[0];
        String middle = parts[1];
        String last = parts[2];

        if (isBlank(first) || isBlank(middle) || isBlank(last)) {
            return maskPhone(DataNormUtil.normalizPhone(text));
        }

        return first + delimiter + repeat(DEFAULT_MASK_CHAR, middle.length()) + delimiter + last;
    }

    // =========================================================
    // 내부 유틸
    // =========================================================

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String repeat(char ch, int count) {
        return count <= 0 ? "" : String.valueOf(ch).repeat(count);
    }
}
