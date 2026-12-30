package com.nowone.hr.service.validator;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import java.util.List;

/** 그룹 유형 검증과 비활성화·삭제 시 지켜야 할 소속 제약을 구분한다. */
public class HrGroupValidator implements CmValidator<ValidTarget<HrGroup.DTO>> {

    protected final HrGroupRepository hrGroupRepository;
    protected final HrGroupUserRepository hrGroupUserRepository;

    public HrGroupValidator(HrGroupRepository hrGroupRepository, HrGroupUserRepository hrGroupUserRepository) {
        this.hrGroupRepository = hrGroupRepository;
        this.hrGroupUserRepository = hrGroupUserRepository;
    }

    @Override
    public void validate(ValidTarget<HrGroup.DTO> validParam, String type) {
        if ("add".equals(type) || "edit".equals(type)) {
            if ("add".equals(type) && StringCheck.isEmpty(validParam.dto.getGroupType(), true)) {
                throw new CmException("groupType", CmErrorCode.DATA_VALIDATE_ERROR);
            }
            validateGroupType(validParam.dto);
        } else if ("remove".equals(type)) {
            validateRemove(validParam);
        } else if ("changeUseYn".equals(type)) {
            validateChangeUseYn(validParam.dto);
        }
    }

    /** 비활성화는 현재 부서뿐 아니라 활성 하위 경로의 대표 소속까지 확인한다. */
    protected void validateChangeUseYn(HrGroup.DTO dto) {
        validateNotCurrentRepresentativeDept(dto);
        validateNoCurrentRepresentativeDeptInTree(dto);
    }

    protected void validateGroupType(HrGroup.DTO dto) {
        if (StringCheck.isNotEmpty(dto.getGroupType())) {
            try {
                GroupType.valueOf(dto.getGroupType());
            } catch (IllegalArgumentException e) {
                throw new CmException("groupType", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getGroupType()});
            }
        }
    }

    /** 부서 삭제는 자식과 대표 사용 여부, 가상그룹 삭제는 활성 소속을 검사한다. */
    protected void validateRemove(ValidTarget<HrGroup.DTO> validParam) {

        HrGroup.DTO dto = validParam.dto;

        if (GroupType.DEPT.isEquals(dto.getGroupType()) && hasChildDept(dto.getOid())) {
            throw new CmException("childDept", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getOid()});
        }

        validateNotCurrentRepresentativeDept(dto);
        validateNoGroupUserForVgDeletion(dto);
    }

    private boolean hasChildDept(String oid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("parentOid", oid)
                .addColumn("groupType", GroupType.DEPT.name())
                .build();

        return hrGroupRepository.count(searchParam) > 0;
    }

    private void validateNotCurrentRepresentativeDept(HrGroup.DTO dto) {
        if (!GroupType.DEPT.isEquals(dto.getGroupType())) {
            return;
        }

        SearchParam searchParam = SearchParam.builder()
                .addColumn("groupOid", dto.getOid())
                .addColumn("orgYn", CmConst.YES)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        if (hrGroupUserRepository.count(searchParam) > 0) {
            throw new CmException(
                    "currentRepresentativeDept", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getOid()});
        }
    }

    private void validateNoGroupUserForVgDeletion(HrGroup.DTO dto) {
        if (!GroupType.VG.isEquals(dto.getGroupType())) {
            return;
        }

        SearchParam searchParam = SearchParam.builder()
                .addColumn("groupOid", dto.getOid())
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        if (hrGroupUserRepository.count(searchParam) > 0) {
            throw new CmException("vgGroupUser", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getOid()});
        }
    }

    private void validateNoCurrentRepresentativeDeptInTree(HrGroup.DTO dto) {
        if (!GroupType.DEPT.isEquals(dto.getGroupType())) {
            return;
        }

        SearchParam groupSp = SearchParam.builder()
                .isAll(true)
                .addColumn("fullPath", dto.getFullPath(), OpType.LIKE_LAST)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<String> groupOidList = hrGroupRepository.list(groupSp).stream()
                .map((item) -> item.getOid())
                .toList();

        if (groupOidList.isEmpty()) {
            return;
        }

        SearchParam groupUserSp = SearchParam.builder()
                .addColumn("groupOid", groupOidList, OpType.IN)
                .addColumn("orgYn", CmConst.YES)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        if (hrGroupUserRepository.count(groupUserSp) > 0) {
            throw new CmException(
                    "currentRepresentativeDeptInTree", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {dto.getOid()});
        }
    }
}
