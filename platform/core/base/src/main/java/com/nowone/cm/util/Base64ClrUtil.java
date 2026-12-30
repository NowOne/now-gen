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

/**
 * 내부의 메모리 내용 모두 삭제
 * 참고 https://github.com/chdh/base64coder-java
 *
 * @author nowon
 *
 */
public class Base64ClrUtil {

    private static final char[] map1 = new char[64];

    static {
        int i = 0;
        for (char c = 'A'; c <= 'Z'; c++) map1[i++] = c;
        for (char c = 'a'; c <= 'z'; c++) map1[i++] = c;
        for (char c = '0'; c <= '9'; c++) map1[i++] = c;
        map1[i++] = '+';
        map1[i++] = '/';
    }

    private static final byte[] map2 = new byte[128];

    static {
        for (int i = 0; i < map2.length; i++) map2[i] = -1;
        for (int i = 0; i < 64; i++) map2[map1[i]] = (byte) i;
    }

    public static char[] encodeRaw(byte[] in) {
        int iOff = 0;
        int iLen = in.length;
        int oDataLen = (iLen * 4 + 2) / 3; // output length without padding
        int oLen = ((iLen + 2) / 3) * 4; // output length including padding
        char[] out = new char[oLen];
        int ip = iOff;
        int iEnd = iOff + iLen;
        int op = 0;
        while (ip < iEnd) {
            int i0 = in[ip++] & 0xff;
            int i1 = ip < iEnd ? in[ip++] & 0xff : 0;
            int i2 = ip < iEnd ? in[ip++] & 0xff : 0;
            int o0 = i0 >>> 2;
            int o1 = ((i0 & 3) << 4) | (i1 >>> 4);
            int o2 = ((i1 & 0xf) << 2) | (i2 >>> 6);
            int o3 = i2 & 0x3F;
            out[op++] = map1[o0];
            out[op++] = map1[o1];
            out[op] = op < oDataLen ? map1[o2] : '=';
            op++;
            out[op] = op < oDataLen ? map1[o3] : '=';
            op++;
        }

        return out;
    }

    public static char[] encodeUrlRaw(byte[] in) {
        char[] out = encodeRaw(in);

        int index = 0;

        for (int i = 0; i < out.length; i++) {
            if (out[i] == '+') {
                out[i] = '-';
            }

            if (out[i] == '/') {
                out[i] = '_';
            }

            if (index == 0 && out[i] == '=') {
                index = i;
            }
        }

        if (index == 0) {
            return out;
        }

        char[] urlOut = new char[index];

        System.arraycopy(out, 0, urlOut, 0, urlOut.length);
        ClrUtil.clear(out);

        return urlOut;
    }

    public static byte[] decodeRaw(byte[] bytes) {

        char[] charArray = ByteUtil.bytesToChars(bytes);

        try {
            return decodeRaw(charArray);
        } finally {
            ClrUtil.clear(charArray);
        }
    }

    public static byte[] decodeRaw(char[] in) {
        int iOff = 0;
        int iLen = in.length;
        if (iLen % 4 != 0) {
            throw new IllegalArgumentException("Length of Base64 encoded input string is not a multiple of 4.");
        }

        while (iLen > 0 && in[iOff + iLen - 1] == '=') {
            iLen--;
        }

        int oLen = (iLen * 3) / 4;
        byte[] out = new byte[oLen];
        int ip = iOff;
        int iEnd = iOff + iLen;
        int op = 0;
        while (ip < iEnd) {
            int i0 = in[ip++];
            int i1 = in[ip++];
            int i2 = ip < iEnd ? in[ip++] : 'A';
            int i3 = ip < iEnd ? in[ip++] : 'A';
            if (i0 > 127 || i1 > 127 || i2 > 127 || i3 > 127)
                throw new IllegalArgumentException("Illegal character in Base64 encoded data.");
            int b0 = map2[i0];
            int b1 = map2[i1];
            int b2 = map2[i2];
            int b3 = map2[i3];
            if (b0 < 0 || b1 < 0 || b2 < 0 || b3 < 0)
                throw new IllegalArgumentException("Illegal character in Base64 encoded data.");
            int o0 = (b0 << 2) | (b1 >>> 4);
            int o1 = ((b1 & 0xf) << 4) | (b2 >>> 2);
            int o2 = ((b2 & 3) << 6) | b3;
            out[op++] = (byte) o0;
            if (op < oLen) out[op++] = (byte) o1;
            if (op < oLen) out[op++] = (byte) o2;
        }

        return out;
    }

    public static byte[] decodeUrlRaw(byte[] bytes) {

        char[] charArray = ByteUtil.bytesToChars(bytes);

        try {
            return decodeUrlRaw(charArray);
        } finally {
            ClrUtil.clear(charArray);
        }
    }

    public static byte[] decodeUrlRaw(char[] in) {
        for (int i = 0; i < in.length; i++) {
            if (in[i] == '-') {
                in[i] = '+';
            }

            if (in[i] == '_') {
                in[i] = '/';
            }
        }

        final int modulus = in.length % 4;
        final int numberOfPaddingChars = 4 - modulus;
        if (modulus == 0) {
            return decodeRaw(in);
        }

        char[] base64In = new char[in.length + numberOfPaddingChars];
        System.arraycopy(in, 0, base64In, 0, in.length);
        for (int i = 0; i < numberOfPaddingChars; i++) {
            base64In[in.length + i] = '=';
        }

        byte[] resultBytes = decodeRaw(base64In);

        ClrUtil.clear(base64In);

        return resultBytes;
    }
}
