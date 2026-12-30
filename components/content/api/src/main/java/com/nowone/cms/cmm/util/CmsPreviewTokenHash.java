/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.util;

import com.nowone.cm.util.RandomUtil;
import com.nowone.cm.util.ShaUtil;
import com.nowone.cms.cmm.constant.CmsConst;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * 미리보기 토큰 생성·해시 유틸.
 *
 * <p>미리보기 토큰 원문은 클라이언트만 보관하고 DB에는 SHA-256 해시만 저장한다.
 * 발급 응답에서만 원문을 노출하고, 이 유틸이 원문 생성과 해시 계산의 규칙을 한곳에서
 * 관리한다.</p>
 *
 * <p>토큰 원문은 {@code Base64URL} 인코딩된 256비트 난수다. Base64URL은 URL 안전
 * 문자만 사용하므로 공유 링크에 그대로 넣을 수 있다.</p>
 */
public final class CmsPreviewTokenHash {

    private static final Pattern TOKEN_REGEX = Pattern.compile(CmsConst.PreviewToken.TOKEN_PATTERN);

    private CmsPreviewTokenHash() {}

    /**
     * 미리보기 토큰 원문을 생성한다.
     *
     * @return Base64URL 인코딩된 256비트 난수 토큰
     */
    public static String generateToken() {
        return RandomUtil.getBase64Url(CmsConst.PreviewToken.TOKEN_RANDOM_BYTES);
    }

    /**
     * 토큰 원문을 SHA-256 해시로 변환한다.
     *
     * <p>해시는 64자 소문자 hex 문자열이다. DBML의 {@code token_hash VARCHAR(128)}에
     * 충분히 들어간다.</p>
     *
     * @param token 토큰 원문
     * @return SHA-256 hex 해시. 입력이 null이거나 공백이면 null
     */
    public static String hash(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        return ShaUtil.toSha256Hex(token.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 토큰 원문이 Base64URL 형식인지 검사한다.
     *
     * <p>형식이 맞지 않는 토큰은 해시 계산 전에 걸러서 불필요한 연산을 피한다.</p>
     *
     * @param token 토큰 원문
     * @return 형식이 맞으면 true
     */
    public static boolean isValidTokenFormat(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }

        return TOKEN_REGEX.matcher(token).matches();
    }
}
