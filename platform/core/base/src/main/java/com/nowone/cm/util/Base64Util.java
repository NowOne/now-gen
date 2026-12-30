package com.nowone.cm.util;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Base64Util {

    public static final Charset UTF_8 = StandardCharsets.UTF_8;
    private static final Charset ASCII = StandardCharsets.US_ASCII;

    private static final Base64.Encoder ENC = Base64.getEncoder();
    private static final Base64.Decoder DEC = Base64.getDecoder();

    // commons encodeBase64URLSafeString() 계열은 보통 padding 제거 성격이 있어
    // 기존 호환을 위해 withoutPadding() 권장
    private static final Base64.Encoder URL_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DEC = Base64.getUrlDecoder();

    private Base64Util() {}

    /* ---------- isBase64 (호환용: decode 시도) ---------- */

    public static boolean isBase64(String base64Str) {
        if (base64Str == null) return false;
        try {
            DEC.decode(base64Str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isBase64(byte[] base64Byte) {
        if (base64Byte == null) return false;
        try {
            DEC.decode(base64Byte);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /* ---------- decode ---------- */

    public static byte[] decode(byte[] base64Byte) {
        return DEC.decode(base64Byte);
    }

    // 기존 코드: decode(value.getBytes())였는데, 플랫폼 charset 위험.
    // base64 문자열은 ASCII로 해석해야 안전.
    public static byte[] decode(String value) {
        if (value == null) return new byte[0];

        if (value.indexOf('-') >= 0 || value.indexOf('_') >= 0) {
            return URL_DEC.decode(value);
        }
        // padding 유무는 DEC/URL_DEC 둘 다 대체로 처리 가능
        return DEC.decode(value);
    }

    /* ---------- encode ---------- */

    public static byte[] encode(byte[] msgByte) {
        return ENC.encode(msgByte);
    }

    public static String toBase64(String value) {
        return toBase64(value, UTF_8);
    }

    public static String toBase64(String value, Charset charset) {
        if (value == null) return "";
        return toBase64(value.getBytes(charset));
    }

    public static String toBase64(byte[] msgByte) {
        return new String(ENC.encode(msgByte), ASCII);
    }

    /* ---------- decode ---------- */

    public static byte[] decodeUrl(byte[] base64Byte) {
        return URL_DEC.decode(base64Byte);
    }

    // 기존 코드: decode(value.getBytes())였는데, 플랫폼 charset 위험.
    // base64 문자열은 ASCII로 해석해야 안전.
    public static byte[] decodeUrl(String value) {
        if (value == null) return new byte[0];
        return URL_DEC.decode(value);
    }

    /* ---------- URL-safe ---------- */

    public static byte[] encodeUrl(byte[] msgByte) {
        return URL_ENC.encode(msgByte);
    }

    public static String toBase64Url(String value) {
        return toBase64Url(value, UTF_8);
    }

    public static String toBase64Url(String value, Charset charset) {
        if (value == null) return "";
        return URL_ENC.encodeToString(value.getBytes(charset));
    }

    public static String toBase64Url(byte[] msgByte) {
        return new String(URL_ENC.encode(msgByte), ASCII);
    }

    /* ---------- base64 to string ---------- */

    public static String base64ToString(byte[] base64Byte) {
        return base64ToString(base64Byte, UTF_8);
    }

    public static String base64ToString(byte[] base64Byte, Charset charset) {
        return new String(DEC.decode(base64Byte), charset);
    }

    public static String base64ToString(String base64Str) {
        return base64ToString(base64Str, UTF_8);
    }

    public static String base64ToString(String base64Str, Charset charset) {
        return new String(DEC.decode(base64Str), charset);
    }

    /* ---------- conversions ---------- */

    // base64(일반) -> base64url
    public static String base64ToBase64Url(String base64Str) {
        byte[] b = DEC.decode(base64Str);
        return URL_ENC.encodeToString(b);
    }

    // base64url -> base64(일반)
    public static String base64UrlToBase64(String base64UrlStr) {
        byte[] b = URL_DEC.decode(base64UrlStr);
        return ENC.encodeToString(b);
    }
}
