/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-07-01 13:37:54
 */

package com.nowone.cm.service.abst;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.dto.CmmTree;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.cm.service.CmTreeService;
import com.nowone.cm.util.StringCheck;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import org.springframework.transaction.annotation.Transactional;

public abstract class AbstractTreeService<D extends CmmTree.DTO, R extends CmTreeRepository<D, String>>
        extends AbstractCmService<D, String, R> implements CmTreeService<D, String> {

    public AbstractTreeService(IdGenerator idGenerator, R repository) {
        super(idGenerator, repository);
    }

    protected boolean isRoot(String oid) {
        return CmmTree.isRoot(oid);
    }

    protected D getLastChild(String parentOid) {
        SearchParam.Builder builder = SearchParam.builder();

        if (parentOid == null) {
            // null 일 경우
            builder.addColumn("parentOid", parentOid, OpType.NULL);

        } else {
            builder.addColumn("parentOid", parentOid);
        }

        SearchParam searchParam =
                builder.addSort("sortOrder", SortOrderType.DESC).build();

        return getFirst(searchParam);
    }

    /** 조회/저장 없이 검증된 부모와 순서로 구조 값을 계산한다. */
    protected D prepareTreePosition(D dto, D parentDTO, long sortOrder) {
        CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder()
                .parentOid(parentDTO == null ? null : parentDTO.getOid())
                .sortOrder(sortOrder);
        setTreePath(builder, dto.getOid(), parentDTO);
        @SuppressWarnings("unchecked")
        D result = (D) builder.build();
        return result;
    }

    /**
     * 부모 노드(루트 제외)에 비관적 락을 시도한다.
     *
     * @implNote REST 구현체는 {@link UnsupportedOperationException}을 던진다.
     *           호출자는 분산 락을 별도 획득해야 한다.
     * @param parentOid 부모 OID. null/빈 문자열이면 no-op.
     */
    protected void lockParentScope(String parentOid) {
        if (StringCheck.isNotEmpty(parentOid)) {
            repository.lockByOid(parentOid);
            return;
        }
    }

    @Override
    @Transactional
    public void updateChildrenPath(String parentOid, Integer depthOffset) {
        repository.updateChildrenPath(parentOid, depthOffset);
    }

    private void setTreePath(CmmTree.DTO.DTOBuilder<?, ?> builder, String oid, D parentDTO) {
        builder.fullPath(genFullPath(parentDTO == null ? null : parentDTO.getFullPath(), oid))
                .nodeDepth(parentDTO == null ? 0 : parentDTO.getNodeDepth() + 1);
    }

    protected String genFullPath(String fullPath, String oid) {
        if (fullPath == null) {
            return getDelim() + oid;
        } else {
            return fullPath + getDelim() + oid;
        }
    }

    protected String normalizeParentOid(String parentOid) {
        if (StringCheck.isEmpty(parentOid)) {
            return null;
        }

        return parentOid;
    }

    protected boolean isDescendant(D dto, D parentDTO) {
        if (dto == null || parentDTO == null) return false;

        String fullPath = dto.getFullPath();
        String parentFullPath = parentDTO.getFullPath();
        if (StringCheck.isEmpty(fullPath) || StringCheck.isEmpty(parentFullPath)) return false;

        String delim = getDelim();
        if (StringCheck.isEmpty(delim)) {
            // delim 미정의 시 fullPath 단독 비교로 self-match 방지
            return parentFullPath.length() > fullPath.length() && parentFullPath.startsWith(fullPath);
        }
        return parentFullPath.startsWith(fullPath + delim);
    }

    /**
     * 트리 노드의 부모/순서 변경 전에 이동 가능 여부를 검증한다.
     * <p>
     * 트리 구조에서는 자기 자신을 부모로 지정하거나 자기 하위 노드를 부모로 지정하면
     * 순환 구조가 만들어져 fullPath, nodeDepth, recursive query 결과가 모두 깨질 수 있다.
     * 따라서 실제 정렬 변경({@code plusChildSortOrder})과 저장 전에 아래 조건을 먼저 차단한다.
     * </p>
     * <ul>
     * 	<li>이동 대상 노드가 존재하지 않는 경우</li>
     * 	<li>자기 자신을 parentOid로 지정한 경우</li>
     * 	<li>자기 자신을 preOid로 지정한 경우</li>
     * 	<li>parentOid가 이동 대상의 하위 노드인 경우</li>
     * 	<li>parentOid 또는 preOid가 존재하지 않는 경우</li>
     * 	<li>preOid가 지정 parent의 형제 노드가 아닌 경우</li>
     * </ul>
     * root 이동은 요청값이 {@code null} 또는 빈 문자열일 수 있으므로 검증 내부에서는
     * {@link #normalizeParentOid(String)}로 같은 의미의 root 값으로 정규화한다.
     *
     * @param oid 이동 대상 노드 OID
     * @param parentOid 새 부모 노드 OID. root 이동이면 null 또는 빈 문자열 가능
     * @param preOid 이동 후 바로 앞에 위치할 형제 노드 OID
     * @param beforeDTO 이동 전 대상 노드 DTO
     */
    protected void validateTreeMove(String oid, String parentOid, String preOid, D beforeDTO, D parentDTO, D preDTO) {
        if (beforeDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        if (Objects.equals(oid, parentOid)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
        }

        if (Objects.equals(oid, preOid)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"preOid"});
        }

        if (parentDTO == null && parentOid != null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"parentOid"});
        }

        if (parentDTO != null && isDescendant(beforeDTO, parentDTO)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
        }

        if (preDTO == null && preOid != null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"preOid"});
        }

        if (preDTO != null) {
            String preParentOid = normalizeParentOid(preDTO.getParentOid());
            if (!Objects.equals(parentOid, preParentOid)) {
                throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"preOid"});
            }
        }
    }

    /**
     * 부모의 마지막 sortOrder + 1 (없으면 0). null이면 root의 마지막.
     * @param parentOid
     * @return
     */
    protected long nextSortOrder(String parentOid) {
        D lastChild = getLastChild(parentOid);
        return (lastChild == null) ? 0L : lastChild.getSortOrder() + 1L;
    }

    /**
     * 입력
     * @param dto
     * @return
     */
    protected D processAdd(D dto) {

        CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        String oid = dto.getOid();
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            oid = newOid();
            builder.oid(oid);
        }

        String parentOid = dto.getParentOid();
        D parentDTO = null;
        if (StringCheck.isEmpty(parentOid)) {
            parentOid = null;
            builder.parentOid(null);
        } else {
            parentDTO = get(parentOid);
            if (parentDTO == null) {
                throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"parentOid"});
            }
        }
        setTreePath(builder, oid, parentDTO);
        builder.sortOrder(nextSortOrder(parentOid));

        @SuppressWarnings("unchecked")
        D result = (D) builder.build();

        return result;
    }

    /**
     * 수정
     * @param dto
     * @return
     */
    protected D processEdit(D dto) {

        D orgDTO = get(dto.getOid());

        if (orgDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        if (Objects.equals(dto.getParentOid(), orgDTO.getParentOid())) {
            return dto;
        }

        // 부모가 다르면 fullPath를 설정 한다.
        CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        D parentDTO = dto.getParentOid() == null ? null : Objects.requireNonNull(get(dto.getParentOid()));
        setTreePath(builder, dto.getOid(), parentDTO);

        @SuppressWarnings("unchecked")
        D result = (D) builder.build();

        return result;
    }

    /**
     * 삭제 대상 DTO를 가공한다.
     *
     * <p>현재 구현은 itemStatus='DELETED' 설정만 수행한다(soft delete).
     * 자식 노드 존재 여부 검증, 캐스케이드 정책 등은 도메인 Service에서
     * override하거나 {@code processRemoveChildren}를 통해 수행할 것.</p>
     *
     * @implSpec 자식 노드 일괄 삭제 / useYn='N' 전파가 필요한 경우
     *           하위 클래스에서 {@link CmTreeService#remove(D)} 호출 전에
     *           별도 트랜잭션 메서드로 처리할 것.
     * @param dto 삭제 대상 DTO
     * @return itemStatus=DELETED로 마킹된 DTO
     */
    protected D processRemove(D dto, boolean checkChildren) {

        if (dto == null) {
            return null;
        }

        if (checkChildren) {
            // 자식 노드 존재 검증
            SearchParam childSp = SearchParam.builder()
                    .addColumn("parentOid", dto.getOid())
                    .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                    .build();
            long childCount = repository.count(childSp);
            if (childCount > 0) {
                throw new CmException(CmErrorCode.HAS_CHILDREN, new String[] {dto.getOid()});
            }
        }

        CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder().itemStatus(CmConst.ItemStatus.DELETED);

        @SuppressWarnings("unchecked")
        D result = (D) builder.build();

        return result;
    }

    /**
     * 부모및 순서 변경
     * @param oid
     * @param parentOid
     * @param preOid
     * @param isParentChange
     * @return
     */
    protected D processParentOrder(String oid, String parentOid, D preDTO, boolean isParentChange) {
        D dto = get(oid);

        CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();
        if (isParentChange) {
            D parentDTO = parentOid == null ? null : Objects.requireNonNull(get(parentOid));
            setTreePath(builder, dto.getOid(), parentDTO);
        }

        // 이동 API는 루트 부모를 빈 문자열로 저장한다.
        builder.parentOid(parentOid == null ? "" : parentOid);
        builder.sortOrder(preDTO == null ? 0L : preDTO.getSortOrder() + 1);

        @SuppressWarnings("unchecked")
        D result = (D) builder.build();

        return result;
    }

    protected D processChangeParentOrder(
            String oid, String parentOid, String preOid, BiFunction<D, D, D> onCheck, BiConsumer<D, D> onAfter) {

        parentOid = normalizeParentOid(parentOid);
        if (parentOid == null) {
            repository.validateRootMoveSupported();
        }

        // lock을 설정 한다.
        lockParentScope(parentOid);

        D beforeDTO = get(oid);
        if (beforeDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        D parentDTO = (parentOid != null) ? get(parentOid) : null;
        D preDTO = (preOid != null) ? get(preOid) : null;

        validateTreeMove(oid, parentOid, preOid, beforeDTO, parentDTO, preDTO);

        String checkParentOid = parentOid;
        if (StringCheck.isEmpty(parentOid)) {
            // "" 빈문자열로 오면 검사할때는 null  변경
            checkParentOid = null;
        }

        boolean isParentChange = !Objects.equals(checkParentOid, beforeDTO.getParentOid());

        long changeSortOrder = (preDTO != null) ? preDTO.getSortOrder() : -1L;

        repository.plusSiblingSortOrder(parentOid, changeSortOrder, 1);

        D psDTO = processParentOrder(oid, parentOid, preDTO, isParentChange);

        if (isParentChange && StringCheck.isNotEmpty(parentOid) && onCheck != null) {
            psDTO = onCheck.apply(psDTO, parentDTO);
        }

        D savedDTO = super.edit(psDTO);

        if (isParentChange) {
            // 부모가 변경되 었으면
            int depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();

            // full_path + depth 함께 변경
            updateChildrenPath(savedDTO.getOid(), depthOffset);
        }

        if (onAfter != null && isParentChange) {
            onAfter.accept(savedDTO, beforeDTO);
        }

        return savedDTO;
    }

    /**
     * useYn 변경
     * @param oid
     * @param useYn
     * @return
     */
    protected D processUseYn(D orgDTO, String useYn, Consumer<D> validFunc) {

        if (orgDTO == null) {
            return null;
        }

        String itemStatus = CmConst.ItemStatus.fromUseYn(useYn);

        if (useYn == null || Objects.equals(orgDTO.getItemStatus(), itemStatus)) {
            return orgDTO;
        }

        if (validFunc != null) {
            // validate 검사
            validFunc.accept(orgDTO);
        }

        String oid = orgDTO.getOid();

        if (CmConst.ItemStatus.ENABLED.equals(itemStatus)) {
            // 부모중에    	itemStatus !='ENABLED' 인 개수를 가져온다 .
            long parentNCount = repository.countParentUseYn(oid, CmConst.NO);

            if (parentNCount > 0) {
                // 부모부터 useYn='Y'로 만들어야 함.
                return orgDTO;
            }
        } else if (!preservesChildStatus()) {
            repository.changeSelfAndChildrenUseYn(oid, useYn);
        }

        CmmTree.DTO.DTOBuilder<?, ?> builder = orgDTO.toBuilder().itemStatus(itemStatus);

        @SuppressWarnings("unchecked")
        D result = (D) builder.build();
        return result;
    }

    /** 조상 상태를 조회 때 적용하는 도메인만 자손의 저장 상태를 보존한다. */
    protected boolean preservesChildStatus() {
        return false;
    }

    protected D processChangeUseYn(String oid, String useYn, BiConsumer<D, D> onAfter) {
        return processChangeUseYn(oid, useYn, null, onAfter);
    }

    /**
     * 상태 변경을 요청하면 변경 전 DTO를 검증하고, 저장에 성공한 뒤 후처리한다.
     *
     * @param oid 변경 대상 노드의 OID
     * @param useYn 요청한 사용 여부
     * @param onBefore 불필요한 변경을 제외한 요청의 사전 검증(선택)
     * @param onAfter 저장된 DTO와 변경 전 DTO를 받는 후처리(선택)
     * @return 저장된 DTO, 변경이 없으면 기존 DTO, 대상이 없으면 {@code null}
     */
    protected D processChangeUseYn(String oid, String useYn, Consumer<D> onBefore, BiConsumer<D, D> onAfter) {

        D beforeDTO = get(oid);

        if (beforeDTO == null) return null;

        String itemStatus = CmConst.ItemStatus.fromUseYn(useYn);

        if (beforeDTO.getItemStatus().equals(itemStatus)) {
            return beforeDTO;
        }

        D psDTO = processUseYn(beforeDTO, useYn, onBefore);

        // processUseYn이 기존 DTO를 그대로 반환했다면
        // 부모 비활성화 등의 이유로 변경하지 못한 상태
        if (Objects.equals(beforeDTO.getItemStatus(), psDTO.getItemStatus())) {
            return beforeDTO;
        }

        D savedDTO = super.edit(psDTO);

        if (onAfter != null) {
            onAfter.accept(savedDTO, beforeDTO);
        }

        return savedDTO;
    }
}
