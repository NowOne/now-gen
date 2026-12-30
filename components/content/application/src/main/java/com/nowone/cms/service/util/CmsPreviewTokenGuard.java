/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-09
 */

package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.util.CmsPreviewTokenHash;
import com.nowone.cms.cmm.util.CmsRoutePath;

/**
 * 미리보기 토큰의 순수 검증 규칙.
 *
 * <p>이 클래스는 입력 형식·범위 정규화·scope 일치 판정만 담당한다. 토큰 발급·저장·조회와
 * 소유권 판정은 서비스 계층이 담당한다.</p>
 *
 * <p>오류 코드는 §5.10.6 규칙을 따른다.</p>
 * <ul>
 *   <li><b>발급 시점</b>의 입력 형식 오류(로케일·경로 형식)는 {@code DATA_VALIDATE_ERROR}</li>
 *   <li><b>검증 시점</b>의 만료·폐기·변조·범위 불일치는 모두 같은 {@code ACCESS_DENIED}</li>
 * </ul>
 */
public final class CmsPreviewTokenGuard {

    private CmsPreviewTokenGuard() {
        throw new AssertionError("No CmsPreviewTokenGuard instances");
    }

    /**
     * 대상 콘텐츠 OID 를 검증한다.
     *
     * @param cntOid 콘텐츠 OID
     */
    public static void validateCntOid(String cntOid) {
        if (StringCheck.isEmpty(cntOid, true)) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"cntOid"});
        }
        if (cntOid.length() > CmsConst.PreviewToken.MAX_CNT_OID_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntOid"});
        }
    }

    /**
     * 미리보기 로케일을 정규화한다.
     *
     * <p>{@code CmsRoutePath.normalizeLocale} 규칙을 그대로 사용한다. 비교·저장 전에
     * 양쪽을 같은 규칙으로 정규화해야 정확 일치 판정이 성립한다.</p>
     *
     * @param locale 원본 로케일
     * @return 정규화된 로케일
     * @throws CmException 누락·형식 오류·길이 초과 시 {@code DATA_VALIDATE_ERROR} 또는 {@code REQUIRED_ERROR}
     */
    public static String normalizeLocale(String locale) {
        if (StringCheck.isEmpty(locale, true)) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"cntLocale"});
        }

        String normalized = CmsRoutePath.normalizeLocale(locale);
        if (normalized == null || normalized.length() > CmsConst.PreviewToken.MAX_CNT_LOCALE_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntLocale"});
        }

        return normalized;
    }

    /**
     * 미리보기 경로를 정규화한다.
     *
     * <p>{@code CmsRoutePath.normalizePath} 규칙을 그대로 사용한다.</p>
     *
     * @param path 원본 경로
     * @return 정규화된 경로
     * @throws CmException 누락·형식 오류·길이 초과 시 {@code DATA_VALIDATE_ERROR} 또는 {@code REQUIRED_ERROR}
     */
    public static String normalizePath(String path) {
        if (StringCheck.isEmpty(path, true)) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"cntPath"});
        }

        String normalized = CmsRoutePath.normalizePath(path);
        if (normalized == null
                || normalized.isEmpty()
                || normalized.length() > CmsConst.PreviewToken.MAX_CNT_PATH_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntPath"});
        }

        return normalized;
    }

    /**
     * 만료 시각을 결정한다.
     *
     * <p>지정되지 않으면 기본 TTL(24시간), 지정되면 최대 TTL(30일)로 제한한다. 이미 지난
     * 시각은 거부한다.</p>
     *
     * @param expireTime 요청한 만료 시각 (epoch millis). null 이면 기본 TTL 적용
     * @param now 기준 시각 (epoch millis)
     * @return 확정된 만료 시각 (epoch millis)
     * @throws CmException 이미 지난 시각이면 {@code DATA_VALIDATE_ERROR}
     */
    public static long resolveExpireTime(Long expireTime, long now) {
        if (expireTime == null) {
            return now + CmsConst.PreviewToken.DEFAULT_TTL_MILLIS;
        }

        if (expireTime <= now) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"expireTime"});
        }

        long maxExpireTime = now + CmsConst.PreviewToken.MAX_TTL_MILLIS;

        return Math.min(expireTime, maxExpireTime);
    }

    /**
     * 검증 요청의 토큰 원문 형식을 검사한다.
     *
     * <p>형식이 맞지 않으면 해시 계산 전에 걸러 조기 거부한다. 검증 시점의 형식 불일치는
     * 변조와 구분하지 않고 같은 {@code ACCESS_DENIED} 로 거부한다(§5.10.6).</p>
     *
     * @param token 토큰 원문
     * @throws CmException 형식이 맞지 않으면 {@code ACCESS_DENIED}
     */
    public static void validateTokenFormat(String token) {
        if (!CmsPreviewTokenHash.isValidTokenFormat(token)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }
    }

    /**
     * 요청한 로케일·경로가 토큰의 범위와 정확히 일치하는지 판정한다.
     *
     * <p>양쪽을 각각 정규화한 뒤 정확 비교한다. <b>prefix 비교를 사용하지 않는다.</b>
     * {@code /news} 토큰으로 {@code /news/private} 를 열 수 없어야 한다(§5.10.3).</p>
     *
     * @param requestedLocale 요청 로케일
     * @param requestedPath 요청 경로
     * @param tokenLocale 토큰에 저장된 로케일
     * @param tokenPath 토큰에 저장된 경로
     * @throws CmException 범위가 다르면 {@code ACCESS_DENIED}
     */
    public static void validateScope(
            String requestedLocale, String requestedPath, String tokenLocale, String tokenPath) {
        String normalizedRequestedLocale = CmsRoutePath.normalizeLocale(requestedLocale);
        String normalizedRequestedPath = CmsRoutePath.normalizePath(requestedPath);
        String normalizedTokenLocale = CmsRoutePath.normalizeLocale(tokenLocale);
        String normalizedTokenPath = CmsRoutePath.normalizePath(tokenPath);

        boolean localeMatched =
                normalizedRequestedLocale != null && normalizedRequestedLocale.equals(normalizedTokenLocale);
        boolean pathMatched = normalizedRequestedPath != null && normalizedRequestedPath.equals(normalizedTokenPath);

        if (!localeMatched || !pathMatched) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }
    }
}
