package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;

/** 게시판·분류·미디어 연결에 공통인 필수 값과 정렬 순서 규칙. */
public final class CmsMappingGuard {
    private CmsMappingGuard() {}

    public static void validateSortOrder(Long sortOrder, boolean mandatory) {
        if (mandatory && sortOrder == null) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"sortOrder"});
        }
        if (sortOrder != null && sortOrder < 0) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"sortOrder"});
        }
    }

    /**
     * 누락과 공백을 모두 필수값 오류로 처리한다.
     *
     * @param value 검증 대상 값
     * @param field 오류 대상 필드명
     */
    public static void required(String value, String field) {
        if (StringCheck.isEmpty(value, true)) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {field});
        }
    }
}
