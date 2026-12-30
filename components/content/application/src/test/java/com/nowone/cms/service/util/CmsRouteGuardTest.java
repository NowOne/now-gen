package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsRoute;
import org.junit.jupiter.api.Test;

/** 라우트 서비스 진입점의 정규화·검증·소유권 계약을 검증한다. */
class CmsRouteGuardTest {

    @Test
    void 경로는_정규화한_결과를_반환한다() {
        // 저장 직전 반환값을 사용해야 후행 슬래시로 중복을 우회할 수 없다.
        assertEquals("/a", CmsRouteGuard.normalizeAndValidatePath("/a/"));
    }

    @Test
    void 비어_있거나_길이를_초과한_경로는_거부한다() {
        // 경로는 필수이며 DBML 최대 길이 300자를 초과할 수 없다.
        for (String path : new String[] {null, "   ", "/" + "a".repeat(300)}) {
            CmException exception = assertThrows(CmException.class, () -> CmsRouteGuard.normalizeAndValidatePath(path));
            assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        }
        assertEquals("/" + "a".repeat(299), CmsRouteGuard.normalizeAndValidatePath("/" + "a".repeat(299)));
    }

    @Test
    void 로케일은_정규화한_결과를_반환한다() {
        // 대소문자와 구분자 차이를 저장 전에 제거한다.
        assertEquals("ko-kr", CmsRouteGuard.normalizeAndValidateLocale("ko_KR"));
    }

    @Test
    void 비어_있거나_형식과_길이가_잘못된_로케일은_거부한다() {
        // 11자 태그는 형식 검증을 통과하더라도 저장 길이 검증에서 거부해야 한다.
        for (String locale : new String[] {null, "", "1ko", "abc-defghij"}) {
            CmException exception =
                    assertThrows(CmException.class, () -> CmsRouteGuard.normalizeAndValidateLocale(locale));
            assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        }
    }

    @Test
    void 기본_라우트_여부는_대문자_값만_허용한다() {
        // GLOSSARY의 Y/N 계약은 소문자나 null을 기본값으로 바꾸지 않는다.
        CmsRouteGuard.validatePrimaryYn("Y");
        CmsRouteGuard.validatePrimaryYn("N");
        for (String primaryYn : new String[] {"y", "X", null}) {
            CmException exception = assertThrows(CmException.class, () -> CmsRouteGuard.validatePrimaryYn(primaryYn));
            assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        }
    }

    @Test
    void 라우트는_회사_값과_무관하게_존재만_확인한다() {
        // 회사는 스키마로 구분하므로 라우트 가드는 존재 여부만 확인한다.
        CmsRoute.DTO route = CmsRoute.DTO.builder().compOid("comp-1").build();
        CmsRouteGuard.assertRouteOwned(route);
    }

    @Test
    void 존재하지_않는_라우트는_찾을_수_없음으로_처리한다() {
        // 소유권 비교보다 존재 확인이 먼저이므로 null 참조 예외를 내지 않는다.
        CmException exception = assertThrows(CmException.class, () -> CmsRouteGuard.assertRouteOwned(null));
        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), exception.getErrorId());
    }
}
