package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import org.junit.jupiter.api.Test;

/**
 * {@link CmsPreviewTokenGuard} 의 검증 규칙 검증.
 *
 * <p>§5.10.3(경로 scope 정확 일치·prefix 우회 차단) · §5.10.5(만료 시각 규칙) ·
 * §5.10.6(오류 통합) 규칙이 실제로 지켜지는지 고정한다.</p>
 */
class CmsPreviewTokenGuardTest {

    private static final long NOW = 1_700_000_000_000L;

    /** 로케일은 발급·비교 전에 같은 규칙으로 정규화된다. */
    @Test
    void 로케일을_정규화한다() {
        assertEquals("ko-kr", CmsPreviewTokenGuard.normalizeLocale("KO_KR"));
        assertEquals("en", CmsPreviewTokenGuard.normalizeLocale(" en "));
    }

    /** 경로는 발급·비교 전에 같은 규칙으로 정규화된다. */
    @Test
    void 경로를_정규화한다() {
        assertEquals("/news", CmsPreviewTokenGuard.normalizePath("/news/"));
        assertEquals("/news/private", CmsPreviewTokenGuard.normalizePath("/news//private/"));
    }

    /** 잘못된 로케일 형식은 발급 시점 입력 형식 오류로 거부한다. */
    @Test
    void 잘못된_로케일_형식은_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> CmsPreviewTokenGuard.normalizeLocale("한국어"));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    /** 로케일 누락은 필수값 오류로 구분한다. */
    @Test
    void 로케일_누락은_필수값_오류다() {
        CmException exception = assertThrows(CmException.class, () -> CmsPreviewTokenGuard.normalizeLocale("  "));

        assertEquals(CmErrorCode.REQUIRED_ERROR.getErrorId(), exception.getErrorId());
    }

    /** 만료 시각이 없으면 기본 TTL(24시간)을 적용한다. */
    @Test
    void 만료시각이_없으면_기본TTL을_적용한다() {
        assertEquals(NOW + CmsConst.PreviewToken.DEFAULT_TTL_MILLIS, CmsPreviewTokenGuard.resolveExpireTime(null, NOW));
    }

    /** 최대 TTL(30일)을 넘는 만료 시각은 최대값으로 제한한다. */
    @Test
    void 만료시각이_최대TTL을_넘으면_제한한다() {
        long tooLong = NOW + CmsConst.PreviewToken.MAX_TTL_MILLIS + 1;

        assertEquals(NOW + CmsConst.PreviewToken.MAX_TTL_MILLIS, CmsPreviewTokenGuard.resolveExpireTime(tooLong, NOW));
    }

    /** 이미 지난 만료 시각은 거부한다. */
    @Test
    void 지난_만료시각은_거부한다() {
        CmException exception =
                assertThrows(CmException.class, () -> CmsPreviewTokenGuard.resolveExpireTime(NOW - 1, NOW));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    /** 토큰 원문 형식이 맞지 않으면 조기 거부한다. */
    @Test
    void 토큰_형식이_맞지않으면_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> CmsPreviewTokenGuard.validateTokenFormat("짧은값"));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 정규화 후 같은 로케일·경로는 scope 일치로 통과한다. */
    @Test
    void scope가_정확히_일치하면_통과한다() {
        CmsPreviewTokenGuard.validateScope("KO_KR", "/news/", "ko-kr", "/news");
    }

    /** prefix 비교를 하지 않으므로 하위 경로는 통과하지 않는다. */
    @Test
    void 하위_경로로의_우회는_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> CmsPreviewTokenGuard.validateScope("ko-kr", "/news/private", "ko-kr", "/news"));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 로케일이 다르면 경로가 같아도 거부한다. */
    @Test
    void 로케일이_다르면_거부한다() {
        CmException exception = assertThrows(
                CmException.class, () -> CmsPreviewTokenGuard.validateScope("en", "/news", "ko-kr", "/news"));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 콘텐츠 OID 누락은 필수값 오류로 구분한다. */
    @Test
    void 콘텐츠_OID_누락은_필수값_오류다() {
        CmException exception = assertThrows(CmException.class, () -> CmsPreviewTokenGuard.validateCntOid(null));

        assertEquals(CmErrorCode.REQUIRED_ERROR.getErrorId(), exception.getErrorId());
    }

    /** 콘텐츠 OID 길이 초과는 입력 형식 오류로 거부한다. */
    @Test
    void 콘텐츠_OID_길이_초과는_거부한다() {
        String tooLong = "a".repeat(CmsConst.PreviewToken.MAX_CNT_OID_LENGTH + 1);

        CmException exception = assertThrows(CmException.class, () -> CmsPreviewTokenGuard.validateCntOid(tooLong));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }
}
