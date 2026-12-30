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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 문자열을 바이트를 문자열로 만들기 위한 util
 * @author nowone
 *
 */
public class StringByteUtil {

    private static final Charset CHARSET = StandardCharsets.UTF_8;

    private StringByteUtil() {}

    public static byte[] toBytes(String source) {
        return toBytes(source, CHARSET);
    }

    public static byte[] toBytes(String source, Charset charset) {
        if (source == null) {
            return null;
        }

        if (charset == null) {
            charset = CHARSET;
        }

        return source.getBytes(charset);
    }

    public static String toStr(byte[] sourceBytes) {
        return toStr(sourceBytes, CHARSET);
    }

    public static String toStr(byte[] sourceBytes, Charset charset) {
        if (sourceBytes == null) {
            return null;
        }

        if (charset == null) {
            charset = CHARSET;
        }

        return new String(sourceBytes, charset);
    }
}
