package com.nowone.share.cmm.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareCode;
import java.util.ArrayList;
import java.util.List;

/** 사전 확인과 실제 저장에서 같은 제약을 사용한다. 오류에는 입력값을 넣지 않는다. */
public final class ShareCodeRules {
    private ShareCodeRules() {}

    public record Issue(int row, int column, String field, String reason) {}

    /** 독립적인 입력 오류를 코드 양식의 열 순서로 모은다. */
    public static List<Issue> issues(ShareCode.DTO dto, boolean creating, int row) {
        List<Issue> issues = new ArrayList<>();
        key(issues, row, 1, "codeType", dto.getCodeType(), 20, creating);
        key(issues, row, 2, "code", dto.getCode(), 200, creating);
        key(issues, row, 3, "codeName", dto.getCodeName(), 200, creating);
        String note = note(dto.getCodeNote());
        if (note != null && note.length() > 2000) issues.add(new Issue(row, 4, "codeNote", "maxLength"));
        if (Boolean.TRUE.equals(dto.getClearCodeNote()) && (creating || note != null))
            issues.add(new Issue(row, 4, "codeNote", "conflict"));
        if (Boolean.TRUE.equals(dto.getDefaultSortOrder()) && (creating || dto.getSortOrder() != null))
            issues.add(new Issue(row, 5, "sortOrder", "conflict"));
        return issues;
    }

    private static void key(
            List<Issue> issues, int row, int column, String field, String value, int max, boolean creating) {
        String normalized = normalized(value);
        if (normalized == null && creating) issues.add(new Issue(row, column, field, "required"));
        if (normalized != null && normalized.length() > max) issues.add(new Issue(row, column, field, "maxLength"));
    }

    private static String note(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String normalized(String value) {
        return note(value) == null ? null : value.strip();
    }

    /** 저장 직전의 실패는 기존 서비스와 같은 필드별 업무 예외로 반환한다. */
    public static ShareCode.DTO validate(ShareCode.DTO dto, boolean creating) {
        List<Issue> errors = issues(dto, creating, 1);
        if (!errors.isEmpty()) throw new CmException(errors.getFirst().field(), CmErrorCode.DATA_VALIDATE_ERROR);
        return dto.toBuilder()
                .codeType(normalized(dto.getCodeType()))
                .code(normalized(dto.getCode()))
                .codeName(normalized(dto.getCodeName()))
                .codeNote(note(dto.getCodeNote()))
                .sortOrder(Boolean.TRUE.equals(dto.getDefaultSortOrder()) ? Long.valueOf(0L) : dto.getSortOrder())
                .build();
    }
}
