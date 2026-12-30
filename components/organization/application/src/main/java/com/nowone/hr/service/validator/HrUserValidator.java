package com.nowone.hr.service.validator;

import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.dto.HrUser;

public class HrUserValidator implements CmValidator<ValidTarget<HrUser.DTO>> {

    @Override
    public void validate(ValidTarget<HrUser.DTO> target, String type) {
        HrUser.DTO dto = target.dto;
        if (StringCheck.isNotEmpty(dto.getDivision())) {
            try {
                UserDivisionType.valueOf(dto.getDivision());
            } catch (IllegalArgumentException e) {
                throw new CmException(
                        "userDivision", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getDivision()});
            }
        }

        if (StringCheck.isNotEmpty(dto.getUserStatus())) {
            try {
                UserStatusType.valueOf(dto.getUserStatus());
            } catch (IllegalArgumentException e) {
                throw new CmException(
                        "userStatus", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getUserStatus()});
            }
        }

        if (UserDivisionType.SYSTEM.isEquals(dto.getDivision()) && UserStatusType.INIT.isEquals(dto.getUserStatus())) {
            throw new CmException("systemInitUser", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {
                dto.getDivision(), dto.getUserStatus()
            });
        }
        // 일반 외부회원에게 임직원/계약직의 입사 대기 절차를 새로 부여하지 않는다.
        if (UserDivisionType.EXTERNAL.isEquals(dto.getDivision())
                && UserStatusType.INIT.isEquals(dto.getUserStatus())) {
            throw new CmException("externalInitUser", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {
                dto.getDivision(), dto.getUserStatus()
            });
        }
    }
}
