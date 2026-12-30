/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.service.HrGroupService;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrGroupService")
public class DefaultHrGroupService extends AbstractTreeService<HrGroup.DTO, HrGroupRepository>
        implements HrGroupService {

    protected final EventPublisher eventPublisher;

    protected final CmValidator<ValidTarget<HrGroup.DTO>> hrGroupValidator;

    public DefaultHrGroupService(
            IdGenerator idGenerator,
            HrGroupRepository hrGroupRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrGroup.DTO>> hrGroupValidator) {
        super(idGenerator, hrGroupRepository);
        this.eventPublisher = eventPublisher;
        this.hrGroupValidator = hrGroupValidator;
    }

    @Override
    public HrGroup.DTO getByGroupId(String groupId) {
        SearchParam searchParam =
                SearchParam.builder().addColumn("groupId", groupId).build();
        return getFirst(searchParam);
    }

    @Override
    @Transactional
    public HrGroup.DTO add(HrGroup.DTO dto) {
        // 형제 순번을 정하기 위해 잠근 부모로 유형까지 검사해 서로 다른 계층이 섞이지 않게 한다.
        String parentOid = normalizeParentOid(dto.getParentOid());
        HrGroup.DTO parent = parentOid == null ? null : repository.lockByOid(parentOid);
        hrGroupValidator.validate(new ValidTarget<>(dto), "add");
        if (parent != null) {
            requireSameGroupType(parent.getGroupType(), dto.getGroupType());
        }
        HrGroup.DTO saved = super.add(processAdd(dto));
        publish(HrGroup.Event.ADD, saved, dto);
        return saved;
    }

    @Override
    public void repairDeptFullPath(String groupOid, Integer depthOffset) {
        HrGroup.DTO dto = get(groupOid);
        if (dto != null && GroupType.DEPT.name().equals(dto.getGroupType())) {
            repository.updateChildrenPath(groupOid, depthOffset);
        }
    }

    @Override
    @Transactional
    public HrGroup.DTO edit(HrGroup.DTO dto) {
        hrGroupValidator.validate(new ValidTarget<>(dto), "edit");
        HrGroup.DTO before = get(dto.getOid());
        if (before == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        // 대표 부서 보호와 하위 부서 처리를 거치는 changeUseYn·remove에서만 상태를 바꿀 수 있다.
        String requestedStatus = dto.getItemStatus();
        if (requestedStatus != null && !requestedStatus.equals(before.getItemStatus())) {
            throw new CmException("itemStatus", CmErrorCode.INVALID_STATUS);
        }

        if (dto.getGroupType() != null) {
            requireSameGroupType(before.getGroupType(), dto.getGroupType());
        }

        HrGroup.DTO saved = super.edit(prepareTreeEdit(before, dto));
        if (!Objects.equals(before.getParentOid(), saved.getParentOid())) {
            updateChildrenPath(saved.getOid(), saved.getNodeDepth() - before.getNodeDepth());
        }
        publish(HrGroup.Event.EDIT, saved, before);
        return saved;
    }

    /** 일반 수정의 부모 생략은 기존 위치를 유지한다. 실제 이동은 요청 경로 대신 저장된 두 그룹으로 검증한다. */
    private HrGroup.DTO prepareTreeEdit(HrGroup.DTO before, HrGroup.DTO dto) {
        // 일반 수정 화면의 기본 순서가 전용 정렬 결과를 덮어쓰지 않게 한다.
        HrGroup.DTO.DTOBuilder<?, ?> patch = dto.toBuilder().sortOrder(before.getSortOrder());
        String parentOid = dto.getParentOid();
        if (parentOid == null || parentOid.equals(before.getParentOid())) {
            return patch.fullPath(before.getFullPath())
                    .nodeDepth(before.getNodeDepth())
                    .build();
        }

        // 전용 정렬과 같은 부모를 먼저 잠근 뒤, 화면의 입력과 무관하게 저장 순번의 점유를 확인한다.
        HrGroup.DTO parent = repository.lockByOid(parentOid);
        validateTreeMove(before.getOid(), parentOid, null, before, parent, null);
        requireSameGroupType(before.getGroupType(), parent.getGroupType());
        Long order = before.getSortOrder();
        if (order != null && repository.isSortOrderOccupied(parentOid, order)) {
            throw new CmException("sortOrder", CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"sortOrder"});
        }
        return patch.fullPath(genFullPath(parent.getFullPath(), before.getOid()))
                .nodeDepth(parent.getNodeDepth() + 1)
                .build();
    }

    @Override
    @Transactional
    public HrGroup.DTO remove(HrGroup.DTO dto) {
        HrGroup.DTO before = get(dto.getOid());
        if (before == null) {
            return null;
        }

        // 요청에 생략될 수 있는 유형과 경로는 저장된 그룹에서 확인한다.
        hrGroupValidator.validate(new ValidTarget<>(before), "remove");
        HrGroup.DTO saved = super.edit(processRemove(before, true));
        publish(HrGroup.Event.REMOVE, saved, before);
        return saved;
    }

    @Override
    @Transactional
    public HrGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                this::placeUnderParent,
                (saved, before) -> publish(HrGroup.Event.PATH_CHANGE, saved, before));
    }

    /** 루트 이동과 동일 부모 정렬은 공통 트리 서비스에서 처리한다. */
    private HrGroup.DTO placeUnderParent(HrGroup.DTO child, HrGroup.DTO parent) {
        requireSameGroupType(child.getGroupType(), parent.getGroupType());
        int depth = parent.getNodeDepth() + 1;
        return child.toBuilder().nodeDepth(depth).build();
    }

    private void requireSameGroupType(String storedType, String otherType) {
        if (!Objects.equals(storedType, otherType)) {
            throw new CmException(CmErrorCode.TYPE_MISMATCH, new String[] {"groupType"});
        }
    }

    @Override
    @Transactional
    public HrGroup.DTO changeUseYn(String oid, String useYn) {
        boolean disabling = useYn != null && CmConst.ItemStatus.DISABLED.equals(CmConst.ItemStatus.fromUseYn(useYn));
        return processChangeUseYn(
                oid,
                useYn,
                disabling ? this::validateDisable : null,
                (saved, before) -> publish(HrGroup.Event.USE_YN_CHANGE, saved, before));
    }

    private void validateDisable(HrGroup.DTO before) {
        hrGroupValidator.validate(new ValidTarget<>(before), "changeUseYn");
    }

    /** 모든 변경 이벤트에 같은 회사의 캐시 정보를 담되 실제 발행 시점에만 구성한다. */
    private void publish(String type, HrGroup.DTO saved, HrGroup.DTO before) {
        if (eventPublisher != null) {
            eventPublisher.publish(new HrGroup.Event(type, saved, before, HrConst.CacheKey.groupEventParams()));
        }
    }
}
