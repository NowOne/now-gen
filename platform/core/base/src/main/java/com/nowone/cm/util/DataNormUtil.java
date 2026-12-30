package com.nowone.cm.util;

import java.util.regex.Pattern;

/**
 * Data normalized 유틸
 */
public final class DataNormUtil {

    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    private DataNormUtil() {}

    public static String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }

        return email.trim().toLowerCase();
    }

    /**
     * 전화번호에서 숫자만 추출
     *
     * 010-1234-5678 -> 01012345678
     * +82 10 1234 5678 -> 821012345678
     */
    public static String normalizPhone(String phone) {
        if (phone == null) {
            return "";
        }

        return NON_DIGIT.matcher(phone).replaceAll("");
    }

    /**
     * 숫자만 저장된 전화번호를 화면 표시용으로 변환
     *
     * 01012345678 -> 010-1234-5678
     * 0212345678  -> 02-1234-5678
     * 0311234567  -> 031-123-4567
     */
    public static String format(String phone) {
        String digits = normalizPhone(phone);
        int length = digits.length();
        boolean seoul = length <= 10 && digits.startsWith("02");
        if (length != 10 && length != 11 && !(length == 9 && seoul)) {
            return digits;
        }
        int prefix = seoul ? 2 : 3;
        int suffix = length - 4;
        return digits.substring(0, prefix) + "-" + digits.substring(prefix, suffix) + "-" + digits.substring(suffix);
    }
}
