/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.util.CmsTaxonTreePath;

/**
 * 분류(Taxon) 속성의 순수 검증 규칙.
 *
 * <p>순환 판정과 경로 재계산은 상위 공통 트리 서비스가 담당한다.</p>
 */
public final class CmsTaxonGuard {

    private CmsTaxonGuard() {
        throw new AssertionError("No CmsTaxonGuard instances");
    }

    /**
     * 저장 경로의 형식·길이와 최대 깊이 16 을 검증한다.
     *
     * @param fullPath OID 구조 경로
     */
    public static void validateDepth(String fullPath) {
        if (!CmsTaxonTreePath.isValidFullPath(fullPath) || CmsTaxonTreePath.isTooDeep(fullPath)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"fullPath"});
        }
    }

    /**
     * 자손 경로의 최대 깊이 초과를 판정한다.
     *
     * <p>이동 시 대상의 새 깊이와 자손 수만큼의 깊이가 더해지므로, 이동 전에 초과 여부를
     * 판정해 전체를 롤백할 수 있게 한다.</p>
     *
     * @param fullPath 이동 후 대상의 경로
     * @param depthOffset 이동 전 대비 깊이 변화량
     * @return 자손까지 포함해 최대 깊이를 초과하면 true
     */
    public static boolean exceedsMaxDepth(String fullPath, int depthOffset) {
        long depth = CmsTaxonTreePath.resolveDepth(fullPath) + depthOffset;
        return depth > CmsConst.Taxon.MAX_TREE_DEPTH;
    }

    /**
     * nullable 속성을 유지하면서 각 DBML 컬럼의 최대 길이를 검증한다.
     *
     * @param taxonName 분류 표시명
     * @param taxonSlug 분류 슬러그
     * @param taxonCode 분류 비즈니스 코드
     * @param taxonType 분류 타입
     */
    public static void validateLengths(String taxonName, String taxonSlug, String taxonCode, String taxonType) {
        validateLength(taxonName, CmsConst.Taxon.MAX_NAME_LENGTH, "taxonName");
        validateLength(taxonSlug, CmsConst.Taxon.MAX_SLUG_LENGTH, "taxonSlug");
        validateLength(taxonCode, CmsConst.Taxon.MAX_CODE_LENGTH, "taxonCode");
        validateLength(taxonType, CmsConst.Taxon.MAX_TYPE_LENGTH, "taxonType");
    }

    /**
     * 선택 속성의 null 은 보존하고 길이 초과만 거부한다.
     *
     * @param value 검증 대상 값
     * @param maxLength 최대 길이
     * @param field 오류 대상 필드명
     */
    private static void validateLength(String value, int maxLength, String field) {
        if (value != null && value.length() > maxLength) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {field});
        }
    }
}
