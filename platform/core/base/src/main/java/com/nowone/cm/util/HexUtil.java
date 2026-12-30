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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * Hex 문자열과 UTF-8 문자열/byte[] 간 변환 유틸리티.
 *
 * <p>정책:
 * <ul>
 *   <li>null 또는 빈 문자열 입력 시 null 반환</li>
 *   <li>잘못된 Hex 문자열은 null 반환</li>
 * </ul>
 */
public final class HexUtil {

    /** UTF-8 Charset */
    private static final Charset UTF8 = StandardCharsets.UTF_8;

    /** Hex Formatter (소문자) */
    private static final HexFormat HEX = HexFormat.of();

    private HexUtil() {
        throw new AssertionError("No HexUtil instances");
    }

    /**
     * 문자열이 null 또는 빈 문자열인지 확인한다.
     *
     * @param value 문자열
     * @return true : null 또는 빈 문자열
     */
    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    /**
     * UTF-8 문자열을 Hex 문자열로 변환한다.
     *
     * @param value 문자열
     * @return Hex 문자열, 입력이 null 또는 빈 문자열이면 null
     */
    public static String strToHex(String value) {
        if (isEmpty(value)) {
            return null;
        }

        return HEX.formatHex(value.getBytes(UTF8));
    }

    /**
     * Hex 문자열을 UTF-8 문자열로 변환한다.
     *
     * @param hexStr Hex 문자열
     * @return 문자열, 입력이 null/빈 문자열이거나 잘못된 Hex이면 null
     */
    public static String hexToStr(String hexStr) {
        if (isEmpty(hexStr)) {
            return null;
        }

        try {
            return new String(HEX.parseHex(hexStr), UTF8);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * byte[]를 Hex 문자열로 변환한다.
     *
     * @param bytes byte 배열
     * @return Hex 문자열, 입력이 null 또는 빈 배열이면 null
     */
    public static String toHex(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }

        return HEX.formatHex(bytes);
    }

    /**
     * Hex 문자열을 byte[]로 변환한다.
     *
     * @param hexStr Hex 문자열
     * @return byte[], 입력이 null/빈 문자열이거나 잘못된 Hex이면 null
     */
    public static byte[] fromHex(String hexStr) {
        if (isEmpty(hexStr)) {
            return null;
        }

        try {
            return HEX.parseHex(hexStr);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 문자열이 올바른 Hex 형식인지 확인한다.
     *
     * @param hexStr Hex 문자열
     * @return true이면 올바른 Hex 문자열
     */
    public static boolean isHex(String hexStr) {
        if (isEmpty(hexStr) || (hexStr.length() & 1) != 0) {
            return false;
        }

        try {
            HEX.parseHex(hexStr);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
