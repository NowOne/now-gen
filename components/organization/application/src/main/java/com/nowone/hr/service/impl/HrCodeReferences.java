package com.nowone.hr.service.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.share.inter.ShareCodeInterService;
import java.util.Optional;

/** 신규 지정만 최신 코드 상태로 검증한다. 수정 전 값은 잠근 업무 행에서 읽은 값이다. */
final class HrCodeReferences {
    private HrCodeReferences() {}

    static void validateUser(Optional<ShareCodeInterService> codes, HrUser.DTO before, HrUser.DTO input) {
        validate(codes, "POSITION", before == null ? null : before.getPositionOid(), input.getPositionOid());
        validate(codes, "GRADE", before == null ? null : before.getGradeOid(), input.getGradeOid());
        validate(codes, "DUTY", before == null ? null : before.getDutyOid(), input.getDutyOid());
    }

    static void validate(Optional<ShareCodeInterService> codes, String type, String before, String requested) {
        if (requested == null || requested.equals(before)) {
            return;
        }
        codes.orElseThrow(() -> new CmException("codeOid", CmErrorCode.DATA_VALIDATE_ERROR))
                .requireSelectable(type, requested);
    }
}
