/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.util.CmsBoardGuard;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsBoardService")
public class DefaultCmsBoardService extends AbstractTreeService<CmsBoard.DTO, CmsBoardRepository>
        implements CmsBoardService {

    protected final EventPublisher eventPublisher;

    private final CmsStaffAccess cmsStaffAccess;

    public DefaultCmsBoardService(
            IdGenerator idGenerator, CmsBoardRepository cmsBoardRepository, EventPublisher eventPublisher) {
        this(idGenerator, cmsBoardRepository, eventPublisher, null);
    }

    @Autowired
    public DefaultCmsBoardService(
            IdGenerator idGenerator,
            CmsBoardRepository cmsBoardRepository,
            EventPublisher eventPublisher,
            CmsStaffAccess cmsStaffAccess) {
        super(idGenerator, cmsBoardRepository);

        this.eventPublisher = eventPublisher;
        this.cmsStaffAccess = cmsStaffAccess;
    }

    @Override
    @Transactional
    public CmsBoard.DTO add(CmsBoard.DTO dto) {
        // 경로·깊이·형제 정렬 계산은 상위 processAdd를 그대로 재사용한다.
        CmsBoardGuard.validateRequired(dto.getBoardName());
        validateAttributes(dto);
        validateAudience(dto, null);
        if (CmsBoardPath.isStaff(dto.getBoardType())) {
            dto = dto.toBuilder().ownerUserOid(dto.getInsertUser()).build();
        }
        String parentOid = parent(dto.getParentOid());
        validatedParent(parentOid);
        CmsBoard.DTO prepared = processAdd(dto.toBuilder().parentOid(parentOid).build()).toBuilder()
                .defaultYn(dto.getDefaultYn() == null ? "N" : dto.getDefaultYn())
                .build();
        CmsBoardGuard.validateDepth(prepared.getFullPath());
        validateSlug(prepared);
        CmsBoard.DTO saved = super.add(prepared);
        if ("Y".equals(saved.getDefaultYn())) {
            saved = setDefault(saved.getOid());
        }
        publish(CmsBoard.Event.ADD, saved, dto);
        return saved;
    }

    @Override
    @Transactional
    public CmsBoard.DTO edit(CmsBoard.DTO dto) {
        // 구조 변경은 move에만 맡기며 compOid는 일반 저장 속성으로 취급한다.
        CmsBoard.DTO before = requiredBoard(dto.getOid());
        if (!Objects.equals(parent(dto.getParentOid()), before.getParentOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
        }
        validateAttributes(dto);
        if (dto.getBoardName() != null) {
            CmsBoardGuard.validateRequired(dto.getBoardName());
        }
        // 부분 수정의 null은 기존 값을 보존하며 구조 값의 임의 수정을 차단한다.
        CmsBoard.DTO prepared = processEdit(dto.toBuilder()
                .parentOid(before.getParentOid())
                .fullPath(before.getFullPath())
                .nodeDepth(before.getNodeDepth())
                .itemStatus(before.getItemStatus())
                .defaultYn(dto.getDefaultYn() == null ? before.getDefaultYn() : dto.getDefaultYn())
                .build());
        CmsBoard.DTO duplicateCheck = prepared.toBuilder()
                .boardType(dto.getBoardType() == null ? before.getBoardType() : dto.getBoardType())
                .boardSlug(dto.getBoardSlug() == null ? before.getBoardSlug() : dto.getBoardSlug())
                .build();
        validateAudience(duplicateCheck, before);
        if (CmsBoardPath.isStaff(before.getBoardType())) {
            prepared = duplicateCheck.toBuilder()
                    .ownerUserOid(before.getOwnerUserOid())
                    .build();
        }
        validateSlug(duplicateCheck);
        CmsBoard.DTO saved = super.edit(prepared);
        if ("Y".equals(saved.getDefaultYn())) {
            saved = setDefault(saved.getOid());
        }
        publish(CmsBoard.Event.EDIT, saved, before);
        return saved;
    }

    @Override
    @Transactional
    public CmsBoard.DTO remove(CmsBoard.DTO dto) {
        // 기존 자식 존재 규칙을 검증하고 DELETED로 마킹한다.
        CmsBoard.DTO beforeDTO = requiredBoard(dto.getOid());
        requireManager(beforeDTO, dto.getUpdateUser());

        CmsBoard.DTO psDTO = processRemove(beforeDTO, true);
        // 삭제된 행은 목록에서 보이지 않으므로 기본 지정을 남겨 두면 보이지 않는 기본 슬롯을 차지한다.
        // 어댑터 상태 제한 때문에 자기 정리(findDefaults) 대상이 되지 않으므로 삭제 시점에 함께 해제한다.
        CmsBoard.DTO removeDTO =
                psDTO.toBuilder().defaultYn(CmsConst.BoardDefault.N).build();
        // 어댑터 remove는 물리 삭제이므로 계약의 DELETED 마킹은 edit로 영속화한다.
        CmsBoard.DTO savedDTO = super.edit(removeDTO);

        // 이벤트 발행
        eventPublisher.publish(new CmsBoard.Event(CmsBoard.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    /**
     * 부모 이동의 유일한 구현이다.
     *
     * <p>게시판은 형제 순서 변경을 제공하지 않으므로 {@code preOid} 는 무시한다.
     * {@code sort_order} 는 이동해도 변하지 않는다(§5.7.2). {@code move} 가 이 메서드에 위임한다.</p>
     *
     * @param oid 이동 대상 게시판 OID
     * @param parentOid 새 부모 OID. null/공백이면 루트
     * @param preOid 범위 밖 인자. 무시된다
     * @return 이동된 게시판
     */
    @Override
    @Transactional
    public CmsBoard.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        CmsBoard.DTO before = repository.lockByOid(oid);
        if (CmsBoardPath.isStaff(before.getBoardType())) throw new CmException(CmErrorCode.INVALID_STATUS);
        String normalizedParent = parent(parentOid);
        validatedParent(normalizedParent);
        if (Objects.equals(before.getParentOid(), normalizedParent)) {
            CmsBoardGuard.validateDepth(before.getFullPath());
            return before;
        }
        // 루트 이동에서는 base onCheck가 호출되지 않는다. 깊이는 줄어들지만 검증을 생략하지 않는다.
        if (normalizedParent == null) {
            CmsBoardGuard.validateDepth(genFullPath(null, oid));
        }
        return processChangeParentOrder(
                oid,
                normalizedParent,
                null,
                (prepared, parentDTO) -> {
                    requireEnabled(parentDTO);
                    CmsBoardGuard.validateDepth(prepared.getFullPath());
                    // 자손 깊이 상한은 base 갱신 전에 카운트로 사전 검증한다.
                    // 경로·깊이 재계산은 base updateChildrenPath가 담당한다.
                    int depthOffset = prepared.getNodeDepth() - before.getNodeDepth();
                    SearchParam searchParam = SearchParam.builder()
                            .addColumn("fullPath", before.getFullPath() + "/", OpType.LIKE_LAST)
                            .addColumn("nodeDepth", CmsConst.BoardTree.MAX_DEPTH - depthOffset, OpType.GT)
                            .build();
                    if (repository.count(searchParam) > 0) {
                        throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"fullPath"});
                    }
                    return prepared;
                },
                (saved, previous) -> publish(CmsBoard.Event.PATH_CHANGE, saved, previous));
    }

    /**
     * 상태 전환의 유일한 구현이다.
     *
     * <p>{@code "Y"} 는 활성화, {@code "N"} 는 비활성화다. {@code disable} · {@code enable} 이 이 메서드에 위임한다.
     * 비활성화는 자손까지 함께 비활성화하고(§5.7.3) 비활성 기본 게시판의 지정을 해제한다.</p>
     *
     * @param oid 대상 게시판 OID
     * @param useYn {@code "Y"} 또는 {@code "N"}
     * @return 상태가 변경된 게시판
     */
    @Override
    @Transactional
    public CmsBoard.DTO changeUseYn(String oid, String useYn) {
        if (!CmConst.YES.equals(useYn) && !CmConst.NO.equals(useYn)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"useYn"});
        }
        repository.lockByOid(oid);
        CmsBoard.DTO changed =
                processChangeUseYn(oid, useYn, (saved, before) -> publish(CmsBoard.Event.USE_YN_CHANGE, saved, before));
        if (CmConst.NO.equals(useYn)) {
            // 비활성화된 기본 게시판은 더 이상 기본으로 남을 수 없다.
            // 목록 조회는 어댑터 상태 제한을 받으므로 정리 대상은 명시 조건으로 조회한다.
            for (CmsBoard.DTO board : findDisabledDefaults()) {
                saveDefault(board, CmsConst.BoardDefault.N);
            }
            return requiredBoard(oid);
        }
        return changed;
    }

    /** 게시판과 자손을 비활성화하고 비활성 기본 게시판의 지정을 해제한다. */
    @Override
    @Transactional
    public CmsBoard.DTO disable(String oid) {
        // 하위 게시판 일괄 비활성화는 base processChangeUseYn(changeSelfAndChildrenUseYn)이 수행한다.
        // 부모가 비활성화된 뒤 자식이 활성으로 남으면 실제로는 사용할 수 없는 고아가 되므로,
        // 도메인 요구에 부합하는 base 동작을 그대로 사용한다.
        return changeUseYn(oid, CmConst.NO);
    }

    /** 상위 메소드가 모든 부모의 활성 상태를 확인하며 자손은 자동 활성화하지 않는다. */
    @Override
    @Transactional
    public CmsBoard.DTO enable(String oid) {
        return changeUseYn(oid, CmConst.YES);
    }

    /**
     * 대상과 현재 기본 행을 OID 순으로 잠그고 해제·지정·최종 자기 조정을 수행한다.
     * 속성 변경이므로 기존 EDIT 이벤트를 사용한다.
     * 기존 기본이 없는 서로 다른 대상 동시 지정은 공통 잠금 앵커가 없어
     * 자기 조정의 가시성 한계로 일시적으로 기본 2건이 관측될 수 있다. 완전 직렬화를 보장하지 않는다.
     */
    @Override
    @Transactional
    public CmsBoard.DTO setDefault(String oid) {
        if (CmsBoardPath.isStaff(requiredBoard(oid).getBoardType())) throw new CmException(CmErrorCode.INVALID_STATUS);
        List<CmsBoard.DTO> previousDefaults = findDefaults();
        List<String> locks = new ArrayList<>();
        locks.add(oid);
        for (CmsBoard.DTO previous : previousDefaults) {
            if (!oid.equals(previous.getOid())) {
                locks.add(previous.getOid());
            }
        }
        locks.sort(String::compareTo);
        CmsBoard.DTO target = null;
        for (String lockOid : locks) {
            CmsBoard.DTO locked = repository.lockByOid(lockOid);
            if (oid.equals(lockOid)) {
                target = locked;
            }
        }
        requireEnabled(target);
        for (CmsBoard.DTO previous : previousDefaults) {
            if (!oid.equals(previous.getOid())) {
                saveDefault(previous, "N");
            }
        }
        if (!"Y".equals(target.getDefaultYn())) {
            saveDefault(target, "Y");
        }
        // 마지막 저장 단계: 보이는 기본 중 등록 시각·OID가 가장 앞선 한 건만 보존한다.
        List<CmsBoard.DTO> defaults = findDefaults();
        for (int index = 1; index < defaults.size(); index++) {
            saveDefault(defaults.get(index), "N");
        }
        return requiredBoard(oid);
    }

    /** 기본 속성 변경도 기존 EDIT 이벤트로 알린다. */
    private void saveDefault(CmsBoard.DTO before, String value) {
        CmsBoard.DTO saved = super.edit(before.toBuilder().defaultYn(value).build());
        publish(CmsBoard.Event.EDIT, saved, before);
    }

    /** 잠금·순환 판정·자손 경로 갱신은 changeParentOrder 에 위임한다. */
    @Override
    @Transactional
    public CmsBoard.DTO move(String oid, String parentOid) {
        return changeParentOrder(oid, parentOid, null);
    }

    /** 경로·깊이는 상위 결과를 사용하고 이동 대상의 정렬 속성만 보존한다. */
    @Override
    protected CmsBoard.DTO processParentOrder(
            String oid, String parentOid, CmsBoard.DTO preDTO, boolean isParentChange) {
        Long sortOrder = requiredBoard(oid).getSortOrder();
        // 경로·깊이는 base processParentOrder 결과를 사용하고, 도메인 계약(§5.7.2)에 따라
        // sort_order만 이동 전 값으로 복원한다. base의 plusSiblingSortOrder(+1) 때문에
        // 형제 sort_order에 빈 구간이 생길 수 있으나 형제 사이의 정렬 순서는 유지된다.
        return super.processParentOrder(oid, parentOid, preDTO, isParentChange).toBuilder()
                .sortOrder(sortOrder)
                .build();
    }

    /** 부모가 지정되면 존재를 확인하며 null/공백은 루트 조회로 위임한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsBoard.DTO> listByParent(String parentOid) {
        String normalizedParent = parent(parentOid);
        if (normalizedParent != null) {
            requiredBoard(normalizedParent);
        }
        SearchParam.Builder builder = SearchParam.builder();
        if (normalizedParent == null) {
            builder.addColumn("parentOid", null, OpType.NULL);
        } else {
            builder.addColumn("parentOid", normalizedParent);
        }
        return list(builder.addSort("sortOrder", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build());
    }

    /** 자손 prefix 조회 결과를 부모별로 묶어 형제 정렬 값·OID 순의 DFS 전위 순회로 반환한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsBoard.DTO> listTree(String rootOid) {
        List<CmsBoard.DTO> roots = blank(rootOid) ? listByParent(null) : List.of(requiredBoard(rootOid));
        List<CmsBoard.DTO> result = new ArrayList<>();
        for (CmsBoard.DTO root : roots) {
            List<CmsBoard.DTO> descendants = descendants(root.getFullPath());
            Map<String, List<CmsBoard.DTO>> children = new HashMap<>();
            for (CmsBoard.DTO child : descendants) {
                children.computeIfAbsent(child.getParentOid(), key -> new ArrayList<>())
                        .add(child);
            }
            appendTree(root, children, result);
        }
        return result;
    }

    /**
     * 경로 경계를 포함하여 자기 자신과 유사 prefix의 다른 트리를 제외한 자손을 조회한다.
     *
     * @param fullPath 루트 경로
     * @return 깊이·형제 순서·OID 순으로 정렬된 자손 목록
     */
    private List<CmsBoard.DTO> descendants(String fullPath) {
        if (blank(fullPath)) {
            return List.of();
        }
        String prefix = fullPath.trim() + CmsConst.BoardTree.PATH_SEPARATOR;
        SearchParam searchParam = SearchParam.builder()
                .addColumn("fullPath", prefix, OpType.LIKE_LAST)
                .addSort("nodeDepth", SortOrderType.ASC)
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /** 기본 게시판 목록을 등록 시각·OID 순으로 읽어 중복 기본 상태도 자기 조정할 수 있게 한다. */
    private List<CmsBoard.DTO> findDefaults() {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("defaultYn", CmsConst.BoardDefault.Y)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 비활성화된 기본 게시판 정리용 조회.
     *
     * <p>기본 지정 정리는 어댑터의 목록 상태 제한과 무관하게 동작해야 하므로
     * {@code defaultYn='Y'} 와 {@code itemStatus='DISABLED'} 를 명시 조건으로 넣는다.
     * 어댑터 상태 제한과의 교집합이 되므로 정확히 비활성 기본 게시판만 잡힌다.</p>
     */
    private List<CmsBoard.DTO> findDisabledDefaults() {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("defaultYn", CmsConst.BoardDefault.Y)
                .addColumn("itemStatus", CmConst.ItemStatus.DISABLED)
                .build();
        return list(searchParam);
    }

    /** DB 반환 순서에 의존하지 않는 결정적 전위 순회다. */
    private void appendTree(CmsBoard.DTO node, Map<String, List<CmsBoard.DTO>> children, List<CmsBoard.DTO> result) {
        result.add(node);
        List<CmsBoard.DTO> siblings = children.getOrDefault(node.getOid(), new ArrayList<>());
        siblings.sort(Comparator.comparing(CmsBoard.DTO::getSortOrder).thenComparing(CmsBoard.DTO::getOid));
        for (CmsBoard.DTO child : siblings) {
            appendTree(child, children, result);
        }
    }

    /** 부모의 존재와 활성 상태를 경로 계산 전에 확인한다. */
    private CmsBoard.DTO validatedParent(String parentOid) {
        if (parentOid == null) {
            return null;
        }
        CmsBoard.DTO found = requiredBoard(parentOid);
        if (CmsBoardPath.isStaff(found.getBoardType())) throw new CmException(CmErrorCode.INVALID_STATUS);
        requireEnabled(found);
        return found;
    }

    /** nullable 슬러그는 검사하지 않으며 자기 자신의 조합은 중복이 아니다. */
    private void validateSlug(CmsBoard.DTO dto) {
        if (dto.getBoardSlug() == null) {
            return;
        }
        SearchParam.Builder builder = SearchParam.builder().addColumn("boardSlug", dto.getBoardSlug());
        if (dto.getBoardType() == null) {
            builder.addColumn("boardType", null, OpType.NULL);
        } else {
            builder.addColumn("boardType", dto.getBoardType());
        }
        for (CmsBoard.DTO existing : list(builder.build())) {
            if (!Objects.equals(existing.getOid(), dto.getOid())) {
                throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"boardSlug"});
            }
        }
    }

    /** 업무 속성 길이와 기본 여부를 공통 규칙 계층에서 검증한다. */
    private void requireManager(CmsBoard.DTO board, String user) {
        if (CmsBoardPath.isStaff(board.getBoardType()) && (blank(user) || !user.equals(board.getOwnerUserOid())))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    /** 기존 공개 연결을 둔 채 독자 범위를 바꾸거나 사내 글을 공개 유형으로 바꾸지 못하게 한다. */
    private void validateAudience(CmsBoard.DTO dto, CmsBoard.DTO before) {
        boolean staff = CmsBoardPath.isStaff(dto.getBoardType());
        if (before != null) {
            requireManager(before, dto.getUpdateUser());
            if (staff != CmsBoardPath.isStaff(before.getBoardType())) throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        if (!staff) {
            if (!blank(dto.getDeptOid()) || !blank(dto.getWriteYn()) || !blank(dto.getCommentYn()))
                throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"boardType"});
            return;
        }
        if (before == null && blank(dto.getInsertUser())) throw new CmException(CmErrorCode.ACCESS_DENIED);
        if (!blank(dto.getParentOid())
                || "Y".equals(dto.getDefaultYn())
                || !CmsConst.BoardDefault.isValid(dto.getWriteYn())
                || !CmsConst.BoardDefault.isValid(dto.getCommentYn()))
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"boardType"});
        boolean department = "STAFF_DEPT".equals(dto.getBoardType());
        if (department
                ? blank(dto.getDeptOid()) || cmsStaffAccess == null || !cmsStaffAccess.isDepartment(dto.getDeptOid())
                : !blank(dto.getDeptOid()))
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"deptOid"});
    }

    private void validateAttributes(CmsBoard.DTO dto) {
        CmsBoardGuard.validateLengths(
                dto.getBoardName(), dto.getBoardSlug(), dto.getBoardCode(), dto.getBoardType(), dto.getBoardDesc());
        CmsBoardGuard.validateDefaultYn(dto.getDefaultYn());
    }

    /** 존재 확인은 상위 get을 재사용하고 부재만 도메인 오류로 변환한다. */
    private CmsBoard.DTO requiredBoard(String oid) {
        CmsBoard.DTO dto = get(oid);
        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        return dto;
    }

    /** 활성 게시판만 부모 또는 기본 지정 대상으로 사용할 수 있다. */
    private void requireEnabled(CmsBoard.DTO dto) {
        if (!"ENABLED".equals(dto.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
    }

    /** null과 공백 부모는 실제 NULL 루트로 정규화한다. */
    private String parent(String oid) {
        return blank(oid) ? null : oid;
    }

    /** 입력의 공백 여부를 판단한다. */
    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    /** 기존 게시판 이벤트 계약을 유지한다. */
    private void publish(String type, CmsBoard.DTO saved, CmsBoard.DTO before) {
        eventPublisher.publish(new CmsBoard.Event(type, saved, before));
    }
}
