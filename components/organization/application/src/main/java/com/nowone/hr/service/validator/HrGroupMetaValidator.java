package com.nowone.hr.service.validator;

import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrGroupMeta.DTO;
import com.nowone.hr.persistence.HrGroupRepository;

public class HrGroupMetaValidator implements CmValidator<ValidTarget<HrGroupMeta.DTO>> {

    private final HrGroupRepository hrGroupRepository;

    public HrGroupMetaValidator(HrGroupRepository hrGroupRepository) {
        this.hrGroupRepository = hrGroupRepository;
    }

    @Override
    public void validate(ValidTarget<DTO> target, String type) {}
}
