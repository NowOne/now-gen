package com.nowone.cms.service.util;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsRoutePath;

/**
 * 라우트의 경로·로케일과 입력·소유권 검증 헬퍼.
 *
 * <p>이 클래스는 경로·로케일 정규화 규칙만 판단한다. 저장·조회·트랜잭션 처리는 서비스 계층의
 * 책임이며 JPA를 직접 참조하지 않는다. 정규화 호출은 CMS 서비스 계층에서만 수행한다
 * ({@code components/content/GLOSSARY.md} §5.6).</p>
 */
public final class CmsRouteGuard {

    /** 정적 유틸리티의 인스턴스 생성을 막는다. */
    private CmsRouteGuard() {}

    /**
     * 삭제 상태에서 활성 상태 전환을 금지한다.
     * @param itemStatus 현재 상태
     * @throws CmException 휴지통 또는 삭제 상태인 경우
     */
    public static void assertStatusChangeAllowed(String itemStatus) {
        if (CmConst.ItemStatus.TRASHED.equals(itemStatus) || CmConst.ItemStatus.DELETED.equals(itemStatus)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
    }

    /**
     * 경로를 정규화하고 필수 값과 길이를 검사한다.
     *
     * @param path 원본 경로
     * @return 정규화된 경로
     * @throws CmException 경로가 비어 있거나 300자를 초과한 경우
     */
    public static String normalizeAndValidatePath(String path) {
        String normalized = CmsRoutePath.normalizePath(path);
        if (normalized == null || normalized.length() > CmsRoutePath.MAX_PATH_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntPath"});
        }
        return normalized;
    }

    /**
     * 로케일을 정규화하고 형식과 길이를 검사한다.
     *
     * @param locale 원본 로케일
     * @return 정규화된 로케일
     * @throws CmException 로케일이 비어 있거나 형식이 잘못되거나 10자를 초과한 경우
     */
    public static String normalizeAndValidateLocale(String locale) {
        String normalized = CmsRoutePath.normalizeLocale(locale);
        if (normalized == null || normalized.length() > CmsRoutePath.MAX_LOCALE_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntLocale"});
        }
        return normalized;
    }

    /**
     * 기본 라우트 여부가 대문자 Y 또는 N인지 검사한다.
     *
     * @param primaryYn 기본 라우트 여부
     * @throws CmException null이거나 허용된 값이 아닌 경우
     */
    public static void validatePrimaryYn(String primaryYn) {
        if (!CmsConst.RoutePrimary.isValid(primaryYn)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"primaryYn"});
        }
    }

    /**
     * 라우트의 존재를 검사한다. 테넌트 Schema 선택을 대신하지 않는다.
     *
     * <p>회사는 스키마로 구분하므로 같은 스키마 안의 라우트는 같은 회사 소유다. 따라서 DTO 의
     * 회사 값은 소유권 비교에 사용하지 않는다.</p>
     *
     * @param route 대상 라우트
     * @throws CmException 라우트가 없는 경우
     */
    public static void assertRouteOwned(CmsRoute.DTO route) {
        if (route == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
    }
}
