/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.share.inter.ShareCodeInterService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrGroupUserService")
public class DefaultHrGroupUserService extends AbstractCmService<HrGroupUser.DTO, String, HrGroupUserRepository>
        implements HrGroupUserService {

    protected final CmValidator<ValidTarget<HrGroupUser.DTO>> hrGroupUserValidator;

    protected final EventPublisher eventPublisher;

    private final Optional<ShareCodeInterService> codes;

    public DefaultHrGroupUserService(
            IdGenerator idGenerator,
            HrGroupUserRepository hrGroupUserRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrGroupUser.DTO>> hrGroupUserValidator) {
        this(idGenerator, hrGroupUserRepository, eventPublisher, hrGroupUserValidator, Optional.empty());
    }

    @Autowired
    public DefaultHrGroupUserService(
            IdGenerator idGenerator,
            HrGroupUserRepository hrGroupUserRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrGroupUser.DTO>> hrGroupUserValidator,
            Optional<ShareCodeInterService> codes) {
        super(idGenerator, hrGroupUserRepository);
        this.codes = codes;
        this.eventPublisher = eventPublisher;
        this.hrGroupUserValidator = hrGroupUserValidator;
    }

    /** 복직 시 기존 대표를 교체하지 않고 신규 지정과 동일한 활성 DEPT 검증을 수행한다. */
    @Override
    @Transactional
    public void validateRepresentativeDept(String userOid) {
        HrGroupUser.DTO current = repository.findRepresentativeForUpdate(userOid);
        if (!isCurrentRepresentativeDept(current)) {
            throw new CmException("representativeDepartmentCandidate", CmErrorCode.DATA_VALIDATE_ERROR);
        }
        hrGroupUserValidator.validate(new ValidTarget<>(current), "edit");
    }

    protected boolean isCurrentRepresentativeDept(HrGroupUser.DTO dto) {
        return dto != null
                && CmConst.YES.equals(dto.getOrgYn())
                && CmConst.ItemStatus.ENABLED.equals(dto.getItemStatus());
    }

    protected HrGroupUser.DTO normalizeAddPeriod(HrGroupUser.DTO dto) {
        return HrGroupUserPeriodPolicy.normalizeAddPeriod(dto);
    }

    protected HrGroupUser.DTO normalizeEditPeriod(HrGroupUser.DTO dto) {
        return HrGroupUserPeriodPolicy.normalizeEditPeriod(dto);
    }

    /**
     * 부분 수정에서 생략된 필드를 기존 값으로 채워 대표 자격과 기간을 검증한다.
     * 저장소는 null인 필드를 유지하므로 이 검증용 객체를 그대로 저장하지 않는다.
     */
    private HrGroupUser.DTO resolveEditTarget(HrGroupUser.DTO input) {
        HrGroupUser.DTO current = repository.getForMembershipChange(input.getOid(), input.getUserOid());
        if (current == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (isCurrentRepresentativeDept(current)
                && input.getUserOid() != null
                && !input.getUserOid().equals(current.getUserOid())) {
            throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {input.getUserOid()});
        }
        HrCodeReferences.validate(codes, "JOB", current.getJobOid(), input.getJobOid());
        return input.toBuilder()
                .userOid(input.getUserOid() != null ? input.getUserOid() : current.getUserOid())
                .groupOid(input.getGroupOid() != null ? input.getGroupOid() : current.getGroupOid())
                .orgYn(input.getOrgYn() != null ? input.getOrgYn() : current.getOrgYn())
                .itemStatus(input.getItemStatus() != null ? input.getItemStatus() : current.getItemStatus())
                .startTime(input.getStartTime() != null ? input.getStartTime() : current.getStartTime())
                .endTime(input.getEndTime() != null ? input.getEndTime() : current.getEndTime())
                .build();
    }

    /**
     * 같은 사용자와 그룹의 활성 일반 소속끼리 기간이 겹치는지 확인한다.
     * 종료 시각은 구간에 포함하지 않으므로 한 소속이 끝나는 시각에 다른 소속이 시작될 수 있다.
     *
     * @param dto 등록 또는 수정 후 적용될 소속
     * @param excludeSelf 수정할 때만 현재 소속의 OID를 중복 집계에서 제외할지 여부
     */
    protected void validateNoPeriodOverlap(HrGroupUser.DTO dto, boolean excludeSelf) {
        if (!CmConst.NO.equals(dto.getOrgYn()) || !CmConst.ItemStatus.ENABLED.equals(dto.getItemStatus())) {
            return;
        }

        checkOverlap(dto, excludeSelf ? dto.getOid() : null);
    }

    private void validateItemStatus(HrGroupUser.DTO target) {
        if (!CmConst.ItemStatus.isExist(target.getItemStatus())) {
            throw new CmException("itemStatus", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {target.getItemStatus()});
        }
    }

    private void checkOverlap(HrGroupUser.DTO dto, String excludeOid) {
        long startTime = dto.getStartTime() == null ? CmConst.Date.START_TIME : dto.getStartTime();
        long endTime = effectiveEndTime(dto);

        long overlaps = repository.countOverlappingAdditionalGroup(
                dto.getUserOid(), dto.getGroupOid(), startTime, endTime, excludeOid);

        if (overlaps > 0) {
            throw new CmException("periodOverlap", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {
                dto.getUserOid(), dto.getGroupOid(), dto.getGroupOid()
            });
        }
    }

    /**
     * 대표 자격 검증을 통과한 뒤 새 대표를 저장하기 전에 기존 대표를 해제한다.
     * 같은 부서에서도 소속 행이 바뀌면 기존 대표를 해제해야 활성 대표가 하나만 남는다.
     *
     * @return 부서 변경 이벤트에 담을 기존 대표 소속. 최초 지정이거나 부서가 같으면 null
     */
    private HrGroupUser.DTO prepareRepresentativeDeptChange(HrGroupUser.DTO target, boolean editing) {
        if (!isCurrentRepresentativeDept(target)) {
            return null;
        }
        HrGroupUser.DTO previous = repository.findRepresentativeForUpdate(target.getUserOid());
        if (previous == null) {
            return null;
        }

        boolean changedDept = !Objects.equals(target.getGroupOid(), previous.getGroupOid());
        // 같은 행에서 부서만 변경하면 일반 소속이 남지 않으므로 직접 갱신한다.
        if (!Objects.equals(target.getOid(), previous.getOid())) {
            // 이전 대표가 일반 소속으로 남는다. 이번에 대표로 승격될 행만 일반 소속 집계에서 빠진다.
            checkOverlap(previous, editing ? target.getOid() : null);
            repository.invalidateCurrentRepresentativeDept(target.getUserOid(), previous.getOid());
        }
        return changedDept ? previous : null;
    }

    protected boolean overlaps(HrGroupUser.DTO existing, HrGroupUser.DTO target) {
        return existing.getStartTime() < effectiveEndTime(target) && target.getStartTime() < effectiveEndTime(existing);
    }

    protected long effectiveEndTime(HrGroupUser.DTO dto) {
        return HrGroupUserPeriodPolicy.effectiveEndTime(dto);
    }

    protected void publishRepresentativeDeptChangeEvent(
            HrGroupUser.DTO previousRepresentativeDept,
            HrGroupUser.DTO savedRepresentativeDept,
            String actorUserOid,
            String sourceType,
            String changeReason) {
        if (eventPublisher == null || savedRepresentativeDept == null) {
            return;
        }

        String resolvedSourceType = StringCheck.isEmpty(sourceType, true) ? "SERVICE" : sourceType;
        Map<String, Object> params = new HashMap<>();
        params.put("actorUserOid", actorUserOid);
        params.put("sourceType", resolvedSourceType);
        params.put("changeReason", changeReason);

        // 이력 예약은 소속 리스너가 담당하므로 서비스에서는 이벤트만 발행한다.
        eventPublisher.publish(new HrGroupUser.Event(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                savedRepresentativeDept,
                previousRepresentativeDept,
                params));
    }

    protected HrGroupUser.DTO invalidateRelation(HrGroupUser.DTO relation, String actorUserOid) {
        return relation.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser(actorUserOid)
                .updateTime(DateUtil.currentTime())
                .build();
    }

    protected HrGroupUser.DTO terminateRelation(HrGroupUser.DTO relation, Long endTime, String actorUserOid) {
        return relation.toBuilder()
                .endTime(endTime)
                .updateUser(actorUserOid)
                .updateTime(DateUtil.currentTime())
                .build();
    }

    protected boolean isStartedAt(HrGroupUser.DTO relation, Long baseTime) {
        return relation.getStartTime() < baseTime && baseTime < effectiveEndTime(relation);
    }

    protected boolean isFutureReservedAt(HrGroupUser.DTO relation, Long baseTime) {
        return relation.getStartTime() > baseTime;
    }

    protected void validateExistingRelation(HrGroupUser.DTO relation, String groupUserOid) {
        if (relation == null) {
            throw new CmException("groupUserNotFound", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupUserOid});
        }
    }

    protected void validateAdditionalGroupRelation(HrGroupUser.DTO relation, String groupUserOid) {
        validateExistingRelation(relation, groupUserOid);

        if (!CmConst.NO.equals(relation.getOrgYn())) {
            throw new CmException(
                    "notAdditionalGroupRelation", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupUserOid});
        }
    }

    protected void publishFutureReservedRelationInvalidatedEvent(
            HrGroupUser.DTO beforeRelation, HrGroupUser.DTO invalidatedRelation, String actorUserOid, Long outTime) {
        if (eventPublisher == null || invalidatedRelation == null) {
            return;
        }

        Map<String, Object> params = new HashMap<>();
        params.put("actorUserOid", actorUserOid);
        params.put("outTime", outTime);

        eventPublisher.publish(new HrGroupUser.Event(
                HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED, invalidatedRelation, beforeRelation, params));
    }

    /** 서로 반대 순서로 일괄 등록해도 교착하지 않도록 사용자 잠금만 정렬하고 저장은 입력 순서를 따른다. */
    @Override
    @Transactional
    public void addAll(List<HrGroupUser.DTO> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }
        dtoList.stream()
                .map(HrGroupUser.DTO::getUserOid)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(repository::lockUserForMembershipChange);
        super.addAll(dtoList);
    }

    /** 등록할 소속의 기간과 대표 자격을 검증하고, 대표 부서가 바뀌면 저장 후 변경 이벤트를 발행한다. */
    @Override
    @Transactional
    public HrGroupUser.DTO add(HrGroupUser.DTO dto) {

        // 무기한으로 등록해도 시작 시각은 저장할 종료 기준값보다 앞서야 한다.
        HrGroupUser.DTO normalizedDTO = normalizeAddPeriod(dto);
        validateItemStatus(normalizedDTO);
        repository.lockUserForMembershipChange(normalizedDTO.getUserOid());
        hrGroupUserValidator.validate(new ValidTarget<>(normalizedDTO), "add");
        HrCodeReferences.validate(codes, "JOB", null, normalizedDTO.getJobOid());
        validateNoPeriodOverlap(normalizedDTO, false);
        if (StringCheck.isEmpty(normalizedDTO.getOid(), true)) {
            normalizedDTO = normalizedDTO.toBuilder().oid(newOid()).build();
        }

        HrGroupUser.DTO previous = prepareRepresentativeDeptChange(normalizedDTO, false);
        HrGroupUser.DTO saved = super.add(normalizedDTO);
        if (previous != null) {
            // 신규 소속에 수정자가 없으면 등록자를 대표 변경의 처리자로 기록한다.
            String actor = dto.getUpdateUser() != null ? dto.getUpdateUser() : dto.getInsertUser();
            publishRepresentativeDeptChangeEvent(previous, saved, actor, "SERVICE", null);
        }
        return saved;
    }

    /** 수정 후의 소속으로 자격과 기간을 검증하고, 요청한 필드와 기간 규칙에 필요한 값만 저장한다. */
    @Override
    @Transactional
    public HrGroupUser.DTO edit(HrGroupUser.DTO dto) {
        HrGroupUser.DTO target = normalizeEditPeriod(resolveEditTarget(dto));
        // 기존 기간·대표 자격 오류를 우선 반환하고 상태를 확인한 뒤에만 중복 검사를 진행한다.
        hrGroupUserValidator.validate(new ValidTarget<>(target), "edit");
        validateItemStatus(target);
        validateNoPeriodOverlap(target, true);

        dto = HrGroupUserPeriodPolicy.editPatch(dto, target);

        HrGroupUser.DTO previous = prepareRepresentativeDeptChange(target, true);
        HrGroupUser.DTO saved = super.edit(dto);
        if (previous != null) {
            publishRepresentativeDeptChangeEvent(previous, saved, dto.getUpdateUser(), "SERVICE", null);
        }
        return saved;
    }

    @Override
    public List<KeyValueDTO<Long>> getUserCount(String groupType) {

        return repository.getUserCount(groupType);
    }

    @Override
    public List<HrGroupUser.DTO> groupList(String groupType, String userOid) {
        SearchParam sp = SearchParam.builder()
                .addColumn("userOid", userOid)
                // 그룹 연관 경로는 어댑터에서 결정하고 이력 조회에는 기간·상태 조건을 추가하지 않는다.
                .addColumn("groupType", groupType)
                .build();

        return repository.list(sp);
    }

    /** 행과 기간을 보존하고 대표가 해제된 경우에만 변경 이벤트를 발행한다. */
    @Override
    @Transactional
    public HrGroupUser.DTO remove(HrGroupUser.DTO dto) {
        String oid = dto.getOid();
        String updateUser = dto.getUpdateUser();

        HrGroupUser.DTO groupUser = repository.getForMembershipChange(oid, null);
        validateExistingRelation(groupUser, oid);

        HrGroupUser.DTO invalidatedRelation = repository.edit(invalidateRelation(groupUser, updateUser));
        if (isCurrentRepresentativeDept(groupUser)) {
            publishRepresentativeDeptChangeEvent(groupUser, invalidatedRelation, updateUser, "REMOVE", null);
        }

        return invalidatedRelation;
    }

    @Override
    @Transactional
    public HrGroupUser.DTO terminateAdditionalGroupRelation(String groupUserOid, Long endTime, String actorUserOid) {
        HrGroupUser.DTO groupUser = repository.getForMembershipChange(groupUserOid, null);
        validateAdditionalGroupRelation(groupUser, groupUserOid);

        HrGroupUser.DTO terminated = normalizeEditPeriod(terminateRelation(groupUser, endTime, actorUserOid));
        hrGroupUserValidator.validate(new ValidTarget<>(terminated), "edit");
        validateNoPeriodOverlap(terminated, true);
        return repository.edit(terminated);
    }

    @Override
    @Transactional
    public List<HrGroupUser.DTO> cleanupForOut(String userOid, Long outTime, String updateUser) {
        repository.lockUserForMembershipChange(userOid);
        // 대표를 활성 일반 소속으로 바꾸는 교체 절차는 퇴사에 사용하지 않는다.
        HrGroupUser.DTO representative = repository.findRepresentativeForUpdate(userOid);
        if (representative != null) {
            HrGroupUser.DTO disabled = repository.edit(invalidateRelation(representative, updateUser));
            publishRepresentativeDeptChangeEvent(representative, disabled, updateUser, "OUT", null);
        }
        return cleanupAdditionalRelationsForOut(userOid, outTime, updateUser);
    }

    /** 사용자 잠금과 대표 해제 이후에 일반 소속만 정리하고 저장한 순서대로 반환한다. */
    private List<HrGroupUser.DTO> cleanupAdditionalRelationsForOut(String userOid, Long outTime, String updateUser) {
        List<HrGroupUser.DTO> changedRelations = new ArrayList<>();
        for (HrGroupUser.DTO relation : repository.findActiveAdditionalForUpdate(userOid)) {
            // 이미 종료된 이력과 시작 시각을 알 수 없는 기존 소속은 보존한다.
            if (effectiveEndTime(relation) <= outTime || relation.getStartTime() == null) {
                continue;
            }
            if (isStartedAt(relation, outTime)) {
                changedRelations.add(repository.edit(terminateRelation(relation, outTime, updateUser)));
            } else if (Objects.equals(relation.getStartTime(), outTime)) {
                // 같은 시각에 시작하면 빈 기간을 만들지 않고 무효화만 한다. 예약 이력은 발행하지 않는다.
                changedRelations.add(repository.edit(invalidateRelation(relation, updateUser)));
            } else if (isFutureReservedAt(relation, outTime)) {
                HrGroupUser.DTO saved = repository.edit(invalidateRelation(relation, updateUser));
                changedRelations.add(saved);
                publishFutureReservedRelationInvalidatedEvent(relation, saved, updateUser, outTime);
            }
        }
        return changedRelations;
    }
}
