package com.nowone.hr.service.validator;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.cmm.dto.HrUserMeta.DTO;
import com.nowone.hr.persistence.HrGroupRepository;

public class HrUserMetaValidator implements CmValidator<ValidTarget<HrUserMeta.DTO>> {

    private final HrGroupRepository hrGroupRepository;

    public HrUserMetaValidator(HrGroupRepository hrGroupRepository) {
        this.hrGroupRepository = hrGroupRepository;
    }

    protected boolean isActiveDeptMetaType(String metaType) {
        return HrConst.UserMeta.PLANNED_DEPT.equals(metaType) || HrConst.UserMeta.MANAGEMENT_DEPT.equals(metaType);
    }

    @Override
    public void validate(ValidTarget<DTO> target, String type) {
        HrUserMeta.DTO dto = target.dto;

        if (isActiveDeptMetaType(dto.getMetaType())) {
            validateActiveDeptReference(dto.getMetaType(), dto.getMetaValue());
        }
    }

    private void validateActiveDeptReference(String metaType, String groupOid) {
        if (StringCheck.isEmpty(groupOid)) {
            throw new CmException(metaType, CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupOid});
        }

        HrGroup.DTO group = hrGroupRepository.get(groupOid);
        if (group == null) {
            throw new CmException(metaType, CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupOid});
        }

        if (!GroupType.DEPT.name().equals(group.getGroupType())
                || !CmConst.ItemStatus.ENABLED.equals(group.getItemStatus())) {
            throw new CmException(metaType, CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupOid});
        }
    }
}
