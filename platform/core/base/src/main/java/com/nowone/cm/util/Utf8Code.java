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

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class Utf8Code {
    private static final Charset CHARSET = StandardCharsets.UTF_8;

    private Utf8Code() {}

    /**
     * Get the bytes of the String in UTF-8 encoded form.
     * @param string
     * @return
     */
    public static byte[] encode(CharSequence cs) {
        try {
            CharBuffer charBuffer = CharBuffer.wrap(cs);
            ByteBuffer byteBuffer = CHARSET.newEncoder().encode(charBuffer);
            byte[] bytesCopy = new byte[byteBuffer.limit()];
            System.arraycopy(byteBuffer.array(), 0, bytesCopy, 0, byteBuffer.limit());

            ClrUtil.clear(byteBuffer.array());
            byteBuffer = null;

            return bytesCopy;
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("Encoding failed", e);
        }
    }

    /**
     * Decode the bytes in UTF-8 form into a String.
     * @param bytes
     * @return
     */
    public static String decode(byte[] bytes) {
        try {

            CharBuffer charBuffer = CHARSET.newDecoder().decode(ByteBuffer.wrap(bytes));
            String result = charBuffer.toString();

            ClrUtil.clear(charBuffer.array());
            charBuffer = null;

            return result;
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("Decoding failed", e);
        }
    }
}
