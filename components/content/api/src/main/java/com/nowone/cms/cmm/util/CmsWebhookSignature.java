/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.util;

import com.nowone.cm.util.HexUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 웹훅 HMAC 서명 유틸.
 *
 * <p>웹훅 요청 본문에 HMAC-SHA256 서명을 붙여 외부 시스템이 수신 무결성을
 * 검증할 수 있게 한다. 서명 입력은 {@code timestamp + "." + body}다. 타임스탬프를
 * 포함하므로 같은 본문을 재전송한 요청의 서명 값이 달라진다.</p>
 *
 * <p>{@code javax.crypto.Mac}는 JDK 내장 API이므로 별도 의존성이 필요 없다.</p>
 */
public final class CmsWebhookSignature {

    /** HMAC 알고리즘. */
    public static final String ALGORITHM = "HmacSHA256";

    /** 서명값 접두사. */
    public static final String PREFIX = "sha256=";

    private CmsWebhookSignature() {}

    /**
     * HMAC-SHA256 서명값을 계산한다.
     *
     * @param secret 서명 secret
     * @param timestamp 서명 입력에 포함할 타임스탬프
     * @param body 요청 본문
     * @return {@code sha256=<hex>} 형태의 서명값. secret이 없으면 null
     */
    public static String sign(String secret, String timestamp, String body) {
        if (secret == null || secret.isBlank()) {
            // secret이 없으면 서명하지 않는다.
            return null;
        }

        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));

            byte[] signature = mac.doFinal(signingInput(timestamp, body).getBytes(StandardCharsets.UTF_8));

            return PREFIX + HexUtil.toHex(signature);
        } catch (Exception e) {
            throw new IllegalStateException("웹훅 서명 계산에 실패했습니다: " + e.getMessage(), e);
        }
    }

    /**
     * 서명을 검증한다.
     *
     * <p>비교는 {@link MessageDigest#isEqual(byte[], byte[])}로 수행한다. 이 메서드는
     * 내용에 따라 비교 시간이 달라지지 않아 타이밍 공격으로 서명값을 추측하는 것을
     * 막는다.</p>
     *
     * @param secret 서명 secret
     * @param timestamp 서명 입력에 포함된 타임스탬프
     * @param body 요청 본문
     * @param signature 검증할 서명값
     * @return 서명이 일치하면 true
     */
    public static boolean verify(String secret, String timestamp, String body, String signature) {
        if (secret == null || secret.isBlank() || signature == null || signature.isEmpty()) {
            return false;
        }

        String expected = sign(secret, timestamp, body);

        if (expected == null) {
            return false;
        }

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 서명 입력 문자열을 만든다.
     *
     * @param timestamp 타임스탬프
     * @param body 요청 본문
     * @return {@code timestamp + "." + body}
     */
    protected static String signingInput(String timestamp, String body) {
        String ts = timestamp == null ? "" : timestamp;
        String content = body == null ? "" : body;

        return ts + "." + content;
    }
}
