/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:53:59
 */

package com.nowone.share.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.ShareGroupRepository;
import com.nowone.share.service.ShareGroupService;
import java.util.Objects;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareGroupService")
public class DefaultShareGroupService extends AbstractTreeService<ShareGroup.DTO, ShareGroupRepository>
        implements ShareGroupService {

    protected final EventPublisher eventPublisher;

    public DefaultShareGroupService(
            IdGenerator idGenerator, ShareGroupRepository shareGroupRepository, EventPublisher eventPublisher) {
        this(idGenerator, shareGroupRepository, eventPublisher, java.util.Optional.empty(), java.util.Optional.empty());
    }

    private final java.util.Optional<com.nowone.cm.service.LoggedInfoService> loggedInfoService;
    private final java.util.Optional<com.nowone.cm.service.CmAccessChecker> cmAccessChecker;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultShareGroupService(
            IdGenerator idGenerator,
            ShareGroupRepository shareGroupRepository,
            EventPublisher eventPublisher,
            java.util.Optional<com.nowone.cm.service.LoggedInfoService> loggedInfoService,
            @org.springframework.beans.factory.annotation.Qualifier("gqlAmAccessChecker")
                    java.util.Optional<com.nowone.cm.service.CmAccessChecker> cmAccessChecker) {
        super(idGenerator, shareGroupRepository);
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.eventPublisher = eventPublisher;
    }

    /** 루트에는 잠글 부모 행이 없으므로 현재 스키마의 루트 순번을 잠근다. */
    @Override
    protected void lockParentScope(String parentOid) {
        if (normalizeParentOid(parentOid) == null) {
            repository.lockRootOrder();
            return;
        }
        super.lockParentScope(parentOid);
    }

    @Override
    @Transactional
    public ShareGroup.DTO add(ShareGroup.DTO dto) {
        String parentOid = normalizeParentOid(dto.getParentOid());
        if (parentOid == null) {
            lockParentScope(null);
        } else {
            ShareGroup.DTO parent = repository.lockByOid(parentOid);
            validateParent(dto, parent);
        }
        ShareGroup.DTO psDTO = processAdd(dto);

        ShareGroup.DTO savedDTO = super.add(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public ShareGroup.DTO edit(ShareGroup.DTO dto) {

        ShareGroup.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        if (CmConst.ItemStatus.DELETED.equals(beforeDTO.getItemStatus())
                || CmConst.ItemStatus.DELETED.equals(dto.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        if (dto.getGroupType() != null && !Objects.equals(dto.getGroupType(), beforeDTO.getGroupType())) {
            throw new CmException(CmErrorCode.TYPE_MISMATCH, new String[] {"groupType"});
        }
        String parentOid = dto.getParentOid();
        if (parentOid != null
                && !Objects.equals(normalizeParentOid(parentOid), normalizeParentOid(beforeDTO.getParentOid()))) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
        }

        // 트리 구조 변경은 changeParentOrder에서만 처리한다.
        ShareGroup.DTO editDTO = dto.toBuilder()
                .parentOid(beforeDTO.getParentOid())
                .fullPath(beforeDTO.getFullPath())
                .nodeDepth(beforeDTO.getNodeDepth())
                .sortOrder(beforeDTO.getSortOrder())
                .build();
        ShareGroup.DTO savedDTO = super.edit(editDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public ShareGroup.DTO remove(ShareGroup.DTO dto) {
        return markDeleted(dto, java.util.UUID.randomUUID().toString());
    }

    private ShareGroup.DTO markDeleted(ShareGroup.DTO dto, String operation) {
        ShareGroup.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        // 추가·이동이 잠그는 부모와 같은 행을 잠근 뒤 삭제되지 않은 모든 직계 자식을 확인한다.
        beforeDTO = repository.lockByOid(beforeDTO.getOid());
        SearchParam children = SearchParam.builder()
                .addColumn("parentOid", beforeDTO.getOid())
                .addColumn("itemStatus", CmConst.ItemStatus.DELETED, OpType.NOT_EQUAL)
                .build();
        if (repository.count(children) > 0) {
            throw new CmException(CmErrorCode.HAS_CHILDREN, new String[] {beforeDTO.getOid()});
        }
        if (CmConst.ItemStatus.DELETED.equals(beforeDTO.getItemStatus()))
            throw new CmException(CmErrorCode.INVALID_STATUS);
        ShareGroup.DTO psDTO = processRemove(beforeDTO, false).toBuilder()
                .deletionId(operation)
                .priorStatus(beforeDTO.getItemStatus())
                .build();

        ShareGroup.DTO savedDTO = super.edit(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public ShareGroup.DTO removeWithChildren(ShareGroup.DTO dto, java.util.Map<String, ChildPlan> plan) {
        ShareGroup.DTO parent = repository.lockByOid(dto.getOid());
        if (parent == null || CmConst.ItemStatus.DELETED.equals(parent.getItemStatus())) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        java.util.List<ShareGroup.DTO> children = repository.list(SearchParam.builder()
                .addColumn("parentOid", parent.getOid())
                .addColumn("itemStatus", CmConst.ItemStatus.DELETED, OpType.NOT_EQUAL)
                .needPage(false)
                .build());
        if (plan == null
                || children.size() != plan.size()
                || children.stream().anyMatch(child -> plan.get(child.getOid()) == null)) {
            throw new CmException(CmErrorCode.HAS_CHILDREN, new String[] {parent.getOid()});
        }
        String operation = java.util.UUID.randomUUID().toString();
        for (ShareGroup.DTO child : children) {
            ShareGroup.DTO current = repository.lockByOid(child.getOid());
            ChildPlan instruction = plan.get(child.getOid());
            if (current == null || !parent.getOid().equals(current.getParentOid()) || instruction.action() == null) {
                throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
            }
            switch (instruction.action()) {
                case DELETE_LEAF -> markDeleted(current, operation);
                case PROMOTE -> changeParentOrder(current.getOid(), parent.getParentOid(), null);
                case MOVE -> {
                    String destination = normalizeParentOid(instruction.destination());
                    if (destination == null || destination.equals(parent.getOid()))
                        throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
                    changeParentOrder(current.getOid(), destination, null);
                }
            }
        }
        return markDeleted(parent, operation);
    }

    @Override
    @Transactional
    public int restore(String company, String oid, String alternative) {
        com.nowone.cm.context.CmRequestContext context = com.nowone.cm.context.CmScopedHelper.ctx();
        com.nowone.cm.dto.CmUserInfo user = loggedInfoService
                .filter(com.nowone.cm.service.LoggedInfoService::isLogin)
                .map(com.nowone.cm.service.LoggedInfoService::loginUser)
                .orElse(null);
        if (company == null
                || company.isBlank()
                || user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || context == null
                || context.getSchemaId().isBlank()
                || !company.equals(context.getCompOid())
                || !company.equals(user.getCompOid())
                || cmAccessChecker.isEmpty()
                || !cmAccessChecker.get().check(user.getOid(), "GQL:ShareGroupMutation.edit"))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        ShareGroup.DTO root = repository.lockByOid(oid);
        if (!CmConst.ItemStatus.DELETED.equals(root.getItemStatus()) || root.getDeletionId() == null)
            throw new CmException(CmErrorCode.INVALID_STATUS);
        String original = normalizeParentOid(root.getParentOid());
        ShareGroup.DTO parent = null;
        if (original == null) lockParentScope(null);
        else {
            if (get(original) != null) parent = repository.lockByOid(original);
            if (parent != null && root.getDeletionId().equals(parent.getDeletionId()))
                throw new CmException(CmErrorCode.INVALID_STATUS);
            if (parent == null || CmConst.ItemStatus.DELETED.equals(parent.getItemStatus())) {
                if (normalizeParentOid(alternative) == null
                        || !cmAccessChecker.get().check(user.getOid(), "GQL:ShareGroupMutation.changeParentOrder"))
                    throw new CmException(CmErrorCode.ACCESS_DENIED);
                parent = repository.lockByOid(alternative);
            }
            validateParent(root, parent);
            if ((parent.getFullPath() + "/").startsWith(root.getFullPath() + "/"))
                throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        return revive(root, parent, user.getOid());
    }

    private int revive(ShareGroup.DTO node, ShareGroup.DTO parent, String actor) {
        if (!CmConst.ItemStatus.DELETED.equals(node.getItemStatus()) || node.getPriorStatus() == null)
            throw new CmException(CmErrorCode.INVALID_STATUS);
        String destination = parent == null ? null : parent.getOid();
        long order =
                Objects.equals(destination, node.getParentOid()) ? node.getSortOrder() : nextSortOrder(destination);
        ShareGroup.DTO change = prepareTreePosition(node, parent, order).toBuilder()
                .deletionId(null)
                .priorStatus(null)
                .itemStatus(node.getPriorStatus())
                .updateUser(actor)
                .build();
        ShareGroup.DTO saved = super.edit(change);
        if (eventPublisher != null) eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.EDIT, saved, node));
        int count = 1;
        for (ShareGroup.DTO child : repository.list(SearchParam.builder()
                .isOr(false)
                .addColumn("parentOid", node.getOid())
                .addColumn("deletionId", node.getDeletionId())
                .isAll(true)
                .build())) {
            ShareGroup.DTO current = repository.lockByOid(child.getOid());
            if (!node.getDeletionId().equals(current.getDeletionId())
                    || !node.getOid().equals(current.getParentOid())) throw new CmException(CmErrorCode.INVALID_STATUS);
            count += revive(current, saved, actor);
        }
        return count;
    }

    private void validateParent(ShareGroup.DTO node, ShareGroup.DTO parent) {
        if (CmConst.ItemStatus.DELETED.equals(parent.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
        }
        if (!Objects.equals(node.getGroupType(), parent.getGroupType())) {
            throw new CmException(CmErrorCode.TYPE_MISMATCH, new String[] {"groupType"});
        }
    }

    @Override
    protected void validateTreeMove(
            String oid,
            String parentOid,
            String preOid,
            ShareGroup.DTO beforeDTO,
            ShareGroup.DTO parentDTO,
            ShareGroup.DTO preDTO) {
        super.validateTreeMove(oid, parentOid, preOid, beforeDTO, parentDTO, preDTO);
        if (parentDTO != null) validateParent(beforeDTO, parentDTO);
        if (preDTO != null && !Objects.equals(beforeDTO.getGroupType(), preDTO.getGroupType())) {
            throw new CmException(CmErrorCode.TYPE_MISMATCH, new String[] {"groupType"});
        }
    }

    @Override
    @Transactional
    public ShareGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {

        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                (psDTO, parentDTO) -> {
                    return psDTO.toBuilder()
                            .nodeDepth(parentDTO.getNodeDepth() + 1)
                            .groupType(parentDTO.getGroupType())
                            .build();
                },
                (savedDTO, beforeDTO) -> {
                    // 이벤트 발행
                    if (eventPublisher != null) {
                        eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.PATH_CHANGE, savedDTO, beforeDTO));
                    }
                });
    }

    /** 비활성 조상 아래의 노출은 조회에서 제한하며 자손의 개별 설정은 유지한다. */
    @Override
    protected boolean preservesChildStatus() {
        return true;
    }

    @Override
    protected ShareGroup.DTO processUseYn(ShareGroup.DTO current, String useYn, Consumer<ShareGroup.DTO> validate) {
        if (CmConst.ItemStatus.DELETED.equals(current.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        return super.processUseYn(current, useYn, validate);
    }

    @Override
    @Transactional
    public ShareGroup.DTO changeUseYn(String oid, String useYn) {

        if (!CmConst.YES.equals(useYn) && !CmConst.NO.equals(useYn)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"useYn"});
        }
        return processChangeUseYn(oid, useYn, (sDTO, oDTO) -> {
            // 이벤트 발행
            if (eventPublisher != null) {
                eventPublisher.publish(new ShareGroup.Event(ShareGroup.Event.USE_YN_CHANGE, sDTO, oDTO));
            }
        });
    }
}
