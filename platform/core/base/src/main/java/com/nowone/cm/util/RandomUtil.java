package com.nowone.cm.util;

import java.security.SecureRandom;

public final class RandomUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final String CHAR_LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String CHAR_UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String NUMBER = "0123456789";

    private static final String ALPHA_CHARS = CHAR_LOWER + CHAR_UPPER;
    private static final String ALPHA_NUMBER_CHARS = ALPHA_CHARS + NUMBER;

    private static final int DEFAULT_BYTE_LENGTH = 32;
    private static final int MAX_BYTE_LENGTH = 90;

    private RandomUtil() {
        throw new AssertionError("No RandomUtil instances");
    }

    public static byte[] getByte() {
        return getByte(DEFAULT_BYTE_LENGTH);
    }

    public static byte[] getByte(int length) {
        if (length < 1) {
            return new byte[0];
        }

        byte[] bytes = new byte[length];
        SECURE_RANDOM.nextBytes(bytes);
        return bytes;
    }

    /**
     * 32 ~ 90 사이만 가능
     * @param length
     * @return
     */
    public static byte[] getLimitedByte(int length) {
        return getByte(limitLength(length));
    }

    public static String getBase64Url() {
        return getBase64Url(DEFAULT_BYTE_LENGTH);
    }

    public static String getBase64Url(int length) {
        return Base64Util.toBase64Url(getByte(length));
    }

    public static String getLimitedBase64Url(int length) {
        return Base64Util.toBase64Url(getLimitedByte(length));
    }

    public static String getAlphaNumber(int length) {
        return getBaseString(length, ALPHA_NUMBER_CHARS);
    }

    public static String getAlpha(int length) {
        return getBaseString(length, ALPHA_CHARS);
    }

    public static String getNumber(int length) {
        return getBaseString(length, NUMBER);
    }

    public static String getBaseString(int length, String limitChar) {
        if (length < 1 || limitChar == null || limitChar.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder(length);
        int bound = limitChar.length();

        for (int i = 0; i < length; i++) {
            sb.append(limitChar.charAt(SECURE_RANDOM.nextInt(bound)));
        }

        return sb.toString();
    }

    private static int limitLength(int length) {
        if (length < DEFAULT_BYTE_LENGTH) {
            return DEFAULT_BYTE_LENGTH;
        }

        return Math.min(length, MAX_BYTE_LENGTH);
    }
}
