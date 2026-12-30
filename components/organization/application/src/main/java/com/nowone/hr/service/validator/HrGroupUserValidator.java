package com.nowone.hr.service.validator;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrGroupUser.DTO;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrUserRepository;

public class HrGroupUserValidator implements CmValidator<ValidTarget<HrGroupUser.DTO>> {

    private final HrGroupRepository hrGroupRepository;

    private final HrUserRepository hrUserRepository;

    public HrGroupUserValidator(HrGroupRepository hrGroupRepository, HrUserRepository hrUserRepository) {
        this.hrGroupRepository = hrGroupRepository;
        this.hrUserRepository = hrUserRepository;
    }

    /**
     * 대표 부서 검증
     */
    protected void validateRepresentativeDept(DTO dto) {
        validateRepresentativeDeptUser(dto);
        validateRepresentativeDeptGroup(dto);
    }

    protected void validateRepresentativeDeptUser(DTO dto) {
        HrUser.DTO user = hrUserRepository.get(dto.getUserOid());

        if (user == null || isSystemUser(user) || UserStatusType.OUT.isEquals(user.getUserStatus())) {
            throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getUserOid()});
        }
    }

    protected boolean isSystemUser(HrUser.DTO user) {
        return UserDivisionType.SYSTEM.name().equals(user.getDivision());
    }

    protected void validateRepresentativeDeptGroup(DTO dto) {
        HrGroup.DTO dept = hrGroupRepository.get(dto.getGroupOid());

        if (dept == null
                || !GroupType.DEPT.name().equals(dept.getGroupType())
                || !CmConst.ItemStatus.ENABLED.equals(dept.getItemStatus())) {
            throw new CmException("deptGroupOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getGroupOid()});
        }
    }

    @Override
    public void validate(ValidTarget<DTO> target, String type) {
        HrGroupUser.DTO dto = target.dto;

        if (CmConst.YES.equals(dto.getOrgYn())) {
            validateRepresentativeDept(dto);
            return;
        }
        if (dto.getOrgYn() != null && !CmConst.NO.equals(dto.getOrgYn())) {
            throw new CmException("orgYn", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getOrgYn()});
        }
        validateAdditionalOwner(dto);
        if (CmConst.NO.equals(dto.getOrgYn())) {
            validatePeriod(dto);
        }
    }

    private void validateAdditionalOwner(DTO dto) {
        // 잠근 최종 소유자를 기준으로 일반 소속의 가입·이관·재활성화를 검사한다.
        if (CmConst.ItemStatus.ENABLED.equals(dto.getItemStatus())) {
            HrUser.DTO owner = hrUserRepository.get(dto.getUserOid());
            if (owner != null && UserStatusType.OUT.isEquals(owner.getUserStatus())) {
                throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR);
            }
        }
    }

    private void validatePeriod(DTO dto) {
        if (dto.getStartTime() == null) {
            throw new CmException("startTime", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getUserOid()});
        }

        if (dto.getEndTime() != null
                && !dto.getEndTime().equals(CmConst.Date.START_TIME)
                && dto.getStartTime() >= dto.getEndTime()) {
            throw new CmException("period", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getUserOid()});
        }
    }
}
