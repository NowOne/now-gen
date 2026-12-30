/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.service.util;

/**
 * 콘텐츠-분류 매핑의 순수 검증 규칙.
 *
 * <p>리비전 귀속과 대상 존재 확인은 서비스 계층이 담당한다.</p>
 */
public final class CmsContentTaxonGuard {

    private CmsContentTaxonGuard() {
        throw new AssertionError("No CmsContentTaxonGuard instances");
    }

    /**
     * 매핑의 필수 식별자를 검증한다.
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 리비전 OID
     * @param taxonOid 분류 OID
     */
    public static void validateRequired(String cntOid, String revOid, String taxonOid) {
        CmsMappingGuard.required(cntOid, "cntOid");
        CmsMappingGuard.required(revOid, "revOid");
        CmsMappingGuard.required(taxonOid, "taxonOid");
    }

    /**
     * 정렬은 음수를 금지하며, 지정이 필요한 경우 null 도 거부한다.
     *
     * @param sortOrder 정렬 값
     * @param mandatory 지정 필수 여부
     */
    public static void validateSortOrder(Long sortOrder, boolean mandatory) {
        CmsMappingGuard.validateSortOrder(sortOrder, mandatory);
    }
}
