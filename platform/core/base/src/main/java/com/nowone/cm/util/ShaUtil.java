package com.nowone.cm.util;

import com.nowone.cm.exception.CmException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class ShaUtil {

    public static byte[] digest(byte[] bytes, String algo) {
        try {
            MessageDigest md = MessageDigest.getInstance(algo);
            md.update(bytes);

            return md.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new CmException(e);
        } catch (Exception e) {
            throw new CmException(e);
        }
    }

    public static byte[] toMD5(byte[] bytes) {
        return digest(bytes, "MD5");
    }

    public static String toMD5Hex(byte[] bytes) {
        return toHex(toMD5(bytes));
    }

    public static byte[] toSha256(byte[] bytes) {
        return digest(bytes, "SHA-256");
    }

    public static String toSha256Hex(byte[] bytes) {
        return toHex(toSha256(bytes));
    }

    public static byte[] toSha512(byte[] bytes) {
        return digest(bytes, "SHA-512");
    }

    public static String toSha512Hex(byte[] bytes) {
        return toHex(toSha512(bytes));
    }

    public static String toHex(byte[] bytes) {
        return HexUtil.toHex(bytes);
    }
}
