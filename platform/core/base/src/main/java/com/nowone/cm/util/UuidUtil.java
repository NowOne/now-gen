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

import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.uuid.UuidCreator;
import com.github.f4b6a3.uuid.alt.GUID;
import java.nio.ByteBuffer;
import java.util.UUID;

public class UuidUtil {

    private UuidUtil() {}

    public static UUID v1() {
        return GUID.v1().toUUID();
    }

    public static UUID v2(byte localDomain, int localIdentifier) {
        return GUID.v2(localDomain, localIdentifier).toUUID();
    }

    public static UUID v3(GUID namespace, String name) {
        return GUID.v3(namespace, name).toUUID();
    }

    public static UUID v4() {
        return GUID.v4().toUUID();
    }

    public static String v4ToBase64Url() {
        return Base64Util.toBase64Url(GUID.v4().toBytes());
    }

    public static String v4ToCBase32() {
        return Ulid.from(v4()).toString();
    }

    public static UUID v5(GUID namespace, String name) {
        return GUID.v5(namespace, name).toUUID();
    }

    public static UUID v6() {
        return GUID.v6().toUUID();
    }

    public static UUID v7() {
        return UuidCreator.getTimeOrderedEpoch();
        // return GUID.v7().toUUID();
    }

    public static String v7ToBase64Url() {
        return Base64Util.toBase64Url(GUID.v7().toBytes());
    }

    public static String v7ToCBase32() {
        return Ulid.from(v7()).toString();
    }

    public static UUID base32ToUUID(String crockford26) {
        return Ulid.from(crockford26).toUuid();
    }

    /**
     * uuid 문자열을 이용해서 UUID로 변경한다.
     * @param value
     * @return
     */
    public static UUID fromString(String uuidStr) {
        return UuidCreator.fromString(uuidStr);
    }

    /**
     * uuid를 base64url로 변경한 문자열을 다시 UUID로 변경한다.
     * @param base64UrlStr
     * @return
     */
    public static UUID fromBase64Url(String base64UrlStr) {
        byte[] bytes = Base64Util.decodeUrl(base64UrlStr);

        return toUUID(bytes);
    }

    /**
     * 생성한 UUID를 url64 방식으로 변환하면 보다 안전한 문자열을 생성한다.
     *
     * @return
     */
    public static String toBase64Url(UUID uuid) {
        return Base64Util.toBase64Url(toBytes(uuid));
    }

    /**
     * UUID를 byte 배열로 변경
     * @param uuid
     * @return
     */
    public static byte[] toBytes(UUID uuid) {

        ByteBuffer uuidBytes = ByteBuffer.allocate(16);
        uuidBytes.putLong(uuid.getMostSignificantBits());
        uuidBytes.putLong(uuid.getLeastSignificantBits());

        return uuidBytes.array();
    }

    /**
     * UUID를 문자열로
     * @param uuid
     * @return
     */
    public static String toString(UUID uuid) {
        return uuid.toString();
    }

    /**
     * byte 배열을 UUID로 변경
     * @param bytes
     * @return
     */
    public static UUID toUUID(byte[] bytes) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        long high = byteBuffer.getLong();
        long low = byteBuffer.getLong();
        return new UUID(high, low);
    }

    /**
     * uuid byte를 문자열로
     * @param bytes
     * @return
     */
    public static String toString(byte[] bytes) {
        ByteBuffer bb = ByteBuffer.wrap(bytes);
        long msb = bb.getLong();
        long lsb = bb.getLong();
        return new UUID(msb, lsb).toString();
    }

    /**
     * uuid 문자열을 byte 배열로
     * @param uuidStr
     * @return
     */
    public static byte[] toBytes(String uuidStr) {
        UUID uuid = UUID.fromString(uuidStr);

        return toBytes(uuid);
    }
}
