package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.hr.service.HrUserService;
import com.nowone.hr.service.HrUserStatusService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrUserStatusService")
public class DefaultHrUserStatusService implements HrUserStatusService {

    protected final HrUserRepository hrUserRepository;

    protected final HrGroupUserService hrGroupUserService;

    protected final HrUserMetaService hrUserMetaService;

    protected final HrGroupService hrGroupService;

    private final HrUserService hrUserService;
    private final EventPublisher eventPublisher;

    public DefaultHrUserStatusService(
            HrUserRepository hrUserRepository,
            HrGroupUserService hrGroupUserService,
            HrUserMetaService hrUserMetaService,
            HrGroupService hrGroupService,
            HrUserService hrUserService,
            EventPublisher eventPublisher) {
        this.hrUserService = hrUserService;
        this.eventPublisher = eventPublisher;
        this.hrUserRepository = hrUserRepository;
        this.hrGroupUserService = hrGroupUserService;
        this.hrUserMetaService = hrUserMetaService;
        this.hrGroupService = hrGroupService;
    }

    /** 후보 검증과 정리에 동일한 목록을 사용한다. 뒤늦게 추가된 메타까지 삭제하지 않는다. */
    private List<HrUserMeta.DTO> activePlans(String userOid) {
        List<HrUserMeta.DTO> entries = hrUserMetaService.listUser(userOid);
        if (entries == null) {
            return List.of();
        }
        return entries.stream()
                .filter(meta -> HrConst.UserMeta.PLANNED_DEPT.equals(meta.getMetaType()))
                .filter(meta -> CmConst.ItemStatus.ENABLED.equals(meta.getItemStatus()))
                .toList();
    }

    /** 협력자에게 명시한 부서가 있으면 우선하며 그 외에는 모든 후보가 일치해야 한다. */
    private String department(String requested, List<HrUserMeta.DTO> plans, boolean contractor) {
        if (contractor && StringCheck.isNotEmpty(requested)) {
            return requested;
        }
        String candidate = requested;
        for (HrUserMeta.DTO plan : plans) {
            String value = plan.getMetaValue();
            if (StringCheck.isEmpty(value) || (StringCheck.isNotEmpty(candidate) && !candidate.equals(value))) {
                throw new CmException("plannedDept", CmErrorCode.DATA_VALIDATE_ERROR);
            }
            candidate = value;
        }
        if (!contractor && StringCheck.isEmpty(candidate)) {
            throw new CmException("representativeDepartmentCandidate", CmErrorCode.DATA_VALIDATE_ERROR);
        }
        return candidate;
    }

    protected void validateDept(String candidateDeptOid) {
        HrGroup.DTO candidateDept = hrGroupService.get(candidateDeptOid);

        if (candidateDept == null || !candidateDept.isUse() || !GroupType.DEPT.isEquals(candidateDept.getGroupType())) {
            throw new CmException(
                    "representativeDepartmentCandidate", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {candidateDeptOid
                    });
        }
    }

    @Override
    @Transactional
    public HrUser.DTO confirmAdmission(String userOid, String payloadDeptOid, String updateUser) {
        HrUserTransitionPolicy.requireActor(updateUser);
        HrUser.DTO beforeDTO = hrUserRepository.getForUpdate(userOid);
        if (HrUserTransitionPolicy.isAdmissionRetry(beforeDTO, payloadDeptOid)) {
            return beforeDTO;
        }
        List<HrUserMeta.DTO> plans = activePlans(userOid);
        String candidateDeptOid =
                department(payloadDeptOid, plans, UserDivisionType.CONTRACTOR.isEquals(beforeDTO.getDivision()));
        boolean hasDepartment = StringCheck.isNotEmpty(candidateDeptOid);

        if (hasDepartment) {
            validateDept(candidateDeptOid);
        }

        // 마스킹된 연락처를 다시 암호화하지 않도록 전환에 필요한 필드만 보낸다.
        HrUser.DTO activeDTO = HrUser.DTO
                .builder()
                .oid(userOid)
                .userStatus(UserStatusType.ACTIVE.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .deptOid(hasDepartment ? candidateDeptOid : null)
                .updateUser(updateUser)
                .build();

        HrUser.DTO savedDTO = hrUserRepository.edit(activeDTO);

        if (hasDepartment) {
            hrGroupUserService.add(HrGroupUser.DTO
                    .builder()
                    .userOid(userOid)
                    .groupOid(candidateDeptOid)
                    .orgYn(CmConst.YES)
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .insertUser(updateUser)
                    .updateUser(updateUser)
                    .build());
        }

        // 예정 부서의 과거 수정자 대신 이번 입사 확정 처리자를 기록한다.
        for (HrUserMeta.DTO plan : plans) {
            hrUserMetaService.remove(plan.toBuilder().updateUser(updateUser).build());
        }
        eventPublisher.publish(new HrUser.Event(HrUser.Event.EDIT, savedDTO, beforeDTO));

        return savedDTO;
    }

    /** 전용 퇴사와 관리자 OUT 수정이 동일한 검증과 잠금 순서를 따르도록 위임한다. */
    @Override
    @Transactional
    public void resign(String userOid, String updateUser) {
        HrUserTransitionPolicy.requireActor(updateUser);
        hrUserService.edit(HrUser.DTO
                .builder()
                .oid(userOid)
                .userStatus(UserStatusType.OUT.name())
                .updateUser(updateUser)
                .build());
    }
}
