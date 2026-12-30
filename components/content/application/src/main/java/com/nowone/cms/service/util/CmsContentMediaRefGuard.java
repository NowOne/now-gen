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
import com.nowone.cms.cmm.constant.CmsConst;

/**
 * 콘텐츠-미디어 참조의 순수 검증 규칙.
 *
 * <p>리비전 귀속·소유권·중복 판정은 서비스 계층이 담당한다.</p>
 */
public final class CmsContentMediaRefGuard {

    private CmsContentMediaRefGuard() {
        throw new AssertionError("No CmsContentMediaRefGuard instances");
    }

    /**
     * 참조의 필수 식별자를 검증한다.
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 리비전 OID
     * @param fieldKey 필드 키
     * @param mediaOid 미디어 OID
     */
    public static void validateRequired(String cntOid, String revOid, String fieldKey, String mediaOid) {
        CmsMappingGuard.required(cntOid, "cntOid");
        CmsMappingGuard.required(revOid, "revOid");
        validateFieldKey(fieldKey);
        validateMediaOid(mediaOid);
    }

    /**
     * 필드 키는 필수이며 DBML {@code field_key VARCHAR(100)} 길이를 넘을 수 없다.
     *
     * @param fieldKey 필드 키
     */
    public static void validateFieldKey(String fieldKey) {
        CmsMappingGuard.required(fieldKey, "fieldKey");
        if (fieldKey.length() > CmsConst.MediaRef.MAX_FIELD_KEY_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"fieldKey"});
        }
    }

    /**
     * 미디어 OID 는 필수이며 DBML {@code media_oid VARCHAR(50)} 길이를 넘을 수 없다.
     *
     * @param mediaOid 미디어 OID
     */
    public static void validateMediaOid(String mediaOid) {
        CmsMappingGuard.required(mediaOid, "mediaOid");
        if (mediaOid.length() > CmsConst.MediaRef.MAX_MEDIA_OID_LENGTH) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"mediaOid"});
        }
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
