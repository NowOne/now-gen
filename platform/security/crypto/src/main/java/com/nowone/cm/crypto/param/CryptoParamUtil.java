package com.nowone.cm.crypto.param;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.HexUtil;
import com.nowone.cm.util.StringByteUtil;
import java.util.Arrays;

public class CryptoParamUtil {

    /**
     * key byte 길이가 길면
     * @param sourceByte
     * @param length
     * @return
     */
    public static byte[] getKeyByte(byte[] sourceByte, int length) {

        if (sourceByte == null) {
            return null;
        }

        if (sourceByte.length > length) {
            byte[] keyBytes = new byte[length];
            System.arraycopy(sourceByte, 0, keyBytes, 0, length);

            return keyBytes;
        } else {
            return sourceByte;
        }
    }

    /**
     * sourceIvBytes null 이면 keyBytes를 이용해서 iv플 만든다.
     * @param sourceIvBytes
     * @param length
     * @return
     */
    public static byte[] getIvByte(byte[] sourceIvBytes, int length) {

        if (sourceIvBytes == null) {
            return null;
        }

        if (sourceIvBytes.length > length) {
            byte[] ivBytes = new byte[length];
            int start = sourceIvBytes.length - length;
            System.arraycopy(sourceIvBytes, start, ivBytes, 0, length);
            return ivBytes;
        } else {
            return sourceIvBytes;
        }
    }

    /**
     * sourceIvBytes null 이면 keyBytes를 이용해서 iv플 만든다.
     * @param sourceIvBytes
     * @param keyBytes
     * @param length
     * @return
     */
    public static byte[] getIvByte(byte[] sourceIvBytes, byte[] keyBytes, int length) {

        if (sourceIvBytes != null) {
            if (sourceIvBytes.length > length) {
                byte[] ivBytes = new byte[length];
                int start = sourceIvBytes.length - length;
                System.arraycopy(sourceIvBytes, start, ivBytes, 0, length);
                return ivBytes;
            } else {
                return sourceIvBytes;
            }
        } else if (keyBytes != null) {

            byte[] ivBytes = new byte[length];

            int start = Math.max(0, keyBytes.length - length);

            if (start == 0) {
                Arrays.fill(ivBytes, (byte) 0); // 또는 별도 KDF
            }

            System.arraycopy(keyBytes, start, ivBytes, 0, Math.min(length, keyBytes.length));

            return ivBytes;
        }

        return null;
    }

    /**
     * byte[]를 문자열로 변
     * @param bytes
     * @param encoding
     * @return
     */
    public static String toStr(byte[] bytes, EncodeType encoding) {
        if (EncodeType.HEX == encoding) {
            return HexUtil.toHex(bytes);
        } else if (EncodeType.BASE64URL == encoding) {
            return Base64Util.toBase64Url(bytes);
        } else if (EncodeType.BASE64 == encoding) {
            return Base64Util.toBase64(bytes);
        }

        return StringByteUtil.toStr(bytes);
    }

    /**
     * 인코딩된 문자열을 byte로 변경
     * @param msg
     * @param encoding
     * @return
     */
    public static byte[] toBytes(String msg, EncodeType encoding) {

        if (msg == null) {
            return null;
        }

        if (EncodeType.HEX == encoding) {
            return HexUtil.fromHex(msg);
        } else if (EncodeType.BASE64 == encoding) {
            return Base64Util.decode(msg);
        } else if (EncodeType.BASE64URL == encoding) {
            return Base64Util.decodeUrl(msg);
        }

        return StringByteUtil.toBytes(msg);
    }

    public static byte[] copy(byte[] bytes) {
        if (bytes == null) {
            return null;
        }

        byte[] newBytes = new byte[bytes.length];
        System.arraycopy(bytes, 0, newBytes, 0, bytes.length);

        return newBytes;
    }

    public static char[] copy(char[] bytes) {
        if (bytes == null) {
            return null;
        }

        char[] newBytes = new char[bytes.length];
        System.arraycopy(bytes, 0, newBytes, 0, bytes.length);

        return newBytes;
    }
}
