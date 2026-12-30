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

import com.nowone.cm.dto.CharArrayTime;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

public class ByteUtil {

    private static final Charset UTF_8 = StandardCharsets.UTF_8;

    /**
     * UTF-8로 변환한 뒤 호출자가 전달한 문자 배열을 지운다. 원본을 보존하려면
     * {@link #charsToBytes(char[], boolean)}에 {@code isRemove=false}를 지정한다.
     */
    public static byte[] charsToBytes(char[] chars) {
        return charsToBytes(chars, true);
    }

    /**
     * 문자 배열을 CharSequence로 변경 한다.
     * @param chars
     * @return
     */
    public static CharSequence charsToCharSequence(char[] chars) {
        return CharBuffer.wrap(chars);
    }

    /**
     * 자바의 char는 내부적으로 2바이트(UTF-16).
     * 데이터 손실 없이 모든 비트를 byte[]로 옮김.
     * 호출자가 전달한 문자 배열은 지우지 않는다.
     * @param chars
     * @return
     */
    public byte[] charToBytesSecure(char[] chars) {
        if (chars == null) return new byte[0];

        byte[] bytes = new byte[chars.length * 2];
        for (int i = 0; i < chars.length; i++) {
            bytes[i * 2] = (byte) (chars[i] >> 8); // 상위 8비트
            bytes[i * 2 + 1] = (byte) chars[i]; // 하위 8비트
        }

        return bytes;
    }

    /**
     * 방식(2바이트 직접 복사)으로 변환된 byte[]를 다시 char[]로 복원하는 메소드
     * 호출자가 전달한 바이트 배열은 지우지 않는다.
     * @param bytes
     * @return
     */
    public char[] bytesToCharSecure(byte[] bytes) {
        if (bytes == null) return new char[0];

        if (bytes.length % 2 != 0) {
            throw new IllegalArgumentException("The byte array length must be even.");
        }

        char[] chars = new char[bytes.length / 2];
        for (int i = 0; i < chars.length; i++) {
            // 상위 8비트와 하위 8비트를 결합
            // (bytes[i*2] & 0xFF)는 부호 확장을 방지하기 위함입니다.
            chars[i] = (char) (((bytes[i * 2] & 0xFF) << 8) | (bytes[i * 2 + 1] & 0xFF));
        }

        return chars;
    }

    /**
     * 문자 배열을 UTF-8로 변환한다.
     * @param chars 변환할 문자 배열
     * @param isRemove {@code true}이면 변환 후 원본 배열을 지우고, {@code false}이면 보존한다.
     * @return 변환된 바이트 배열
     */
    public static byte[] charsToBytes(char[] chars, boolean isRemove) {
        if (chars == null) return new byte[0];

        CharBuffer charBuffer = CharBuffer.wrap(chars);
        ByteBuffer byteBuffer = UTF_8.encode(charBuffer);
        byte[] dest = Arrays.copyOf(byteBuffer.array(), byteBuffer.limit());

        if (byteBuffer.hasArray()) {
            ClrUtil.clear(byteBuffer.array());
        }

        if (isRemove) {
            ClrUtil.clear(chars);
        }

        return dest;
    }

    public static byte[] charsToBytes(CharBuffer charBuffer, boolean isRemove) {
        if (charBuffer == null) return new byte[0];

        ByteBuffer byteBuffer = UTF_8.encode(charBuffer);
        byte[] dest = Arrays.copyOf(byteBuffer.array(), byteBuffer.limit());

        if (byteBuffer.hasArray()) {
            ClrUtil.clear(byteBuffer.array());
        }

        if (isRemove) {
            ClrUtil.clear(charBuffer.array());
            charBuffer = null;
        }

        byteBuffer = null;

        return dest;
    }

    /**
     * UTF-8로 해석한 뒤 호출자가 전달한 바이트 배열을 지운다. 원본을 보존하려면
     * {@link #bytesToChars(byte[], boolean)}에 {@code isRemove=false}를 지정한다.
     */
    public static char[] bytesToChars(byte[] bytes) {
        return bytesToChars(bytes, true);
    }

    /**
     * char 배열을 문자의 index를 찾는다.
     * @param data
     * @param delim
     * @return
     */
    public static int lastIndex(char[] data, char delim) {

        if (data == null || data.length == 0) return -1;

        for (int i = data.length - 1; i >= 0; i--) {
            if (data[i] == delim) return i;
        }

        return -1;
    }

    public static CharArrayTime splitTime(char[] data, char delim) {
        int lastIndex = lastIndex(data, delim);

        if (lastIndex == -1 || (lastIndex + 1) == data.length) {
            return new CharArrayTime(data.clone(), null);
        }

        char[] newData = new char[lastIndex];
        System.arraycopy(data, 0, newData, 0, lastIndex);

        int length = data.length - lastIndex - 1;
        char[] timeData = new char[length];
        System.arraycopy(data, lastIndex + 1, timeData, 0, length);

        return new CharArrayTime(newData, timeData);
    }

    public static CharSequence bytesToCharSequence(byte[] bytes, boolean isRemove) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        CharBuffer charBuffer = StandardCharsets.UTF_8.decode(byteBuffer);

        if (isRemove) {
            ClrUtil.clear(bytes);
        }

        return charBuffer;
    }

    /**
     * UTF-8 바이트 배열을 문자 배열로 변환한다.
     * @param bytes 변환할 바이트 배열
     * @param isRemove {@code true}이면 변환 후 원본 배열을 지우고, {@code false}이면 보존한다.
     * @return 변환된 문자 배열
     */
    public static char[] bytesToChars(byte[] bytes, boolean isRemove) {
        Charset charset = StandardCharsets.UTF_8;

        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        CharBuffer charBuffer = charset.decode(byteBuffer);
        char[] dest = Arrays.copyOf(charBuffer.array(), charBuffer.limit());

        if (charBuffer.hasArray()) {
            ClrUtil.clear(charBuffer.array());
        }

        if (isRemove) {
            ClrUtil.clear(bytes);
        }

        return dest;
    }

    public static byte[] merge(byte[] bytes1, byte[] bytes2) {
        if (bytes1 == null) bytes1 = new byte[0];
        if (bytes2 == null) bytes2 = new byte[0];

        byte[] dest = new byte[bytes1.length + bytes2.length];

        System.arraycopy(bytes1, 0, dest, 0, bytes1.length);
        System.arraycopy(bytes2, 0, dest, bytes1.length, bytes2.length);

        return dest;
    }

    public static char[] merge(char[] chars1, char[] chars2) {
        if (chars1 == null) chars1 = new char[0];
        if (chars2 == null) chars2 = new char[0];

        char[] dest = new char[chars1.length + chars2.length];

        System.arraycopy(chars1, 0, dest, 0, chars1.length);
        System.arraycopy(chars2, 0, dest, chars1.length, chars2.length);

        return dest;
    }

    public static char[] copy(char[] chars) {
        if (chars == null) return new char[0];

        return Arrays.copyOf(chars, chars.length);
    }

    public static byte[] copy(byte[] bytes) {
        if (bytes == null) return new byte[0];

        return Arrays.copyOf(bytes, bytes.length);
    }

    public static boolean equals(char[] chars1, char[] chars2) {
        return Arrays.equals(chars1, chars2);
    }

    public static boolean equals(byte[] bytes1, byte[] bytes2) {
        return MessageDigest.isEqual(bytes1, bytes2);
        // return Arrays.equals(bytes1, bytes2); //Timing Attack 방지 비교
    }

    public static boolean secureEquals(char[] a, char[] b) {
        if (a == null || b == null) return a == b;

        if (a.length != b.length) return false;

        int r = 0;
        for (int i = 0; i < a.length; i++) {
            r |= a[i] ^ b[i];
        }

        return r == 0;
    }
}
