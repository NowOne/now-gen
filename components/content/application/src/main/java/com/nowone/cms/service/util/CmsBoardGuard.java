package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.util.CmsBoardPath;

/** 게시판 속성의 순수 검증 규칙. 순환 판정은 상위 트리 서비스가 담당한다. */
public final class CmsBoardGuard {
    private CmsBoardGuard() {}

    /** 경로 SSOT의 형식·길이 및 최대 깊이 8을 검증한다. */
    public static void validateDepth(String fullPath) {
        if (!CmsBoardPath.isValidFullPath(fullPath) || CmsBoardPath.isTooDeep(fullPath)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"fullPath"});
        }
    }

    /** 게시판 이름은 DBML의 유일한 필수 업무 속성이며 공백도 누락으로 취급한다. */
    public static void validateRequired(String boardName) {
        if (boardName == null || boardName.isBlank()) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"boardName"});
        }
    }

    /** nullable 속성을 유지하면서 각 DBML 컬럼의 최대 길이를 검증한다. */
    public static void validateLengths(
            String boardName, String boardSlug, String boardCode, String boardType, String boardDesc) {
        validateLength(boardName, CmsConst.BoardTree.MAX_NAME_LENGTH, "boardName");
        validateLength(boardSlug, CmsConst.BoardTree.MAX_SLUG_LENGTH, "boardSlug");
        validateLength(boardCode, CmsConst.BoardTree.MAX_CODE_LENGTH, "boardCode");
        validateLength(boardType, CmsConst.BoardTree.MAX_TYPE_LENGTH, "boardType");
        validateLength(boardDesc, CmsConst.BoardTree.MAX_DESC_LENGTH, "boardDesc");
    }

    /** 입력 미지정(null)은 DBML 기본값 N으로 정규화할 수 있으므로 허용하고, 명시 값은 Y/N만 허용한다. */
    public static void validateDefaultYn(String defaultYn) {
        if (defaultYn != null && !CmsConst.BoardDefault.isValid(defaultYn)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"defaultYn"});
        }
    }

    /** connect의 미지정 기본안 N과 일치하도록 null을 허용하며, 명시 값은 Y/N만 허용한다. */
    public static void validatePrimaryYn(String primaryYn) {
        if (primaryYn != null && !CmsConst.BoardPrimary.isValid(primaryYn)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"primaryYn"});
        }
    }

    /** 선택 속성의 null은 보존하고 길이 초과만 거부한다. */
    private static void validateLength(String value, int maxLength, String field) {
        if (value != null && value.length() > maxLength) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {field});
        }
    }
}
