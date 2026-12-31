/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 소스 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.repository.CmsBoardJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsBoardJPAdapterRepository")
public class CmsBoardJPAdapterRepository extends AbstractTreeJPAAdapter<CmsBoard.DTO, CmsBoardEntity, String>
        implements CmsBoardRepository {

    protected final CmsBoardJPARepository cmsBoardJPARepository;

    public CmsBoardJPAdapterRepository(
            CmsBoardJPARepository cmsBoardJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {

        super(
                CmsBoard.DTO.class,
                CmsBoardEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                parentUseYnCountQuery,
                selfAndChildrenUseYnCountQuery,
                changeSelfAndChildrenUseYnQuery,
                updateChildrenGroupPath);

        this.cmsBoardJPARepository = cmsBoardJPARepository;
    }

    @Override
    protected SearchableJpaRepository<CmsBoardEntity, String> getJPARepository() {
        return cmsBoardJPARepository;
    }

    @Override
    protected CmsBoardEntity convertToEntity(CmsBoard.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsBoardEntity entity = new CmsBoardEntity();
        entity.setOid(dto.getOid());
        entity.setBoardType(dto.getBoardType());
        entity.setDeptOid(dto.getDeptOid());
        entity.setWriteYn(dto.getWriteYn());
        entity.setCommentYn(dto.getCommentYn());
        entity.setBoardCode(dto.getBoardCode());
        entity.setBoardName(dto.getBoardName());
        entity.setBoardSlug(dto.getBoardSlug());
        entity.setBoardDesc(dto.getBoardDesc());
        entity.setParentOid(dto.getParentOid());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setFullPath(dto.getFullPath());
        entity.setOwnerUserOid(dto.getOwnerUserOid());
        entity.setDefaultYn(dto.getDefaultYn());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CmsBoard.DTO convertToDTO(CmsBoardEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsBoard.DTO
                .builder()
                .oid(entity.getOid())
                .boardType(entity.getBoardType())
                .deptOid(entity.getDeptOid())
                .writeYn(entity.getWriteYn())
                .commentYn(entity.getCommentYn())
                .boardCode(entity.getBoardCode())
                .boardName(entity.getBoardName())
                .boardSlug(entity.getBoardSlug())
                .boardDesc(entity.getBoardDesc())
                .parentOid(entity.getParentOid())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
                .fullPath(entity.getFullPath())
                .ownerUserOid(entity.getOwnerUserOid())
                .defaultYn(entity.getDefaultYn())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsBoardEntity updateToEntity(CmsBoardEntity entity, CmsBoard.DTO dto) {

        if (dto.getBoardType() != null) {
            entity.setBoardType(dto.getBoardType());
            if (com.nowone.cms.cmm.util.CmsBoardPath.isStaff(dto.getBoardType())) {
                entity.setDeptOid(dto.getDeptOid());
                entity.setWriteYn(dto.getWriteYn());
                entity.setCommentYn(dto.getCommentYn());
            }
        }

        if (dto.getBoardCode() != null) {
            entity.setBoardCode(dto.getBoardCode());
        }

        if (dto.getBoardName() != null) {
            entity.setBoardName(dto.getBoardName());
        }

        if (dto.getBoardSlug() != null) {
            entity.setBoardSlug(dto.getBoardSlug());
        }

        if (dto.getBoardDesc() != null) {
            entity.setBoardDesc(dto.getBoardDesc());
        }

        // 경로가 명시된 트리 갱신은 null 부모도 루트 이동으로 반영한다.
        if (dto.getParentOid() != null || dto.getFullPath() != null) {
            // base processParentOrder의 빈 문자열 루트 표현을 DB의 NULL 부모로 정규화한다.
            entity.setParentOid(StringCheck.isEmpty(dto.getParentOid(), true) ? null : dto.getParentOid());
        }

        // 경로·깊이는 서버가 계산하는 값이다(GLOSSARY §5.7.1).
        // 일반 수정으로는 임의 변경할 수 없고 이동 연산만 반영된다.
        // AbstractTreeService.processChangeParentOrder 가 super.edit 로 전달하므로 여기서 받아준다.
        // (자손 경로는 updateChildrenPath 가 별도로 일괄 갱신한다)
        if (dto.getNodeDepth() != null) {
            entity.setNodeDepth(dto.getNodeDepth());
        }

        if (dto.getFullPath() != null) {
            entity.setFullPath(dto.getFullPath());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getDefaultYn() != null) {
            entity.setDefaultYn(dto.getDefaultYn());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);

        return entity;
    }

    @Override
    @Transactional
    public CmsBoard.DTO edit(CmsBoard.DTO dto) {
        try {
            CmsBoardEntity entity = this.getEntity(dto.getOid());
            if (entity == null) {
                throw new CmException(CmErrorCode.DATA_NOT_FOUND);
            }
            updateToEntity(entity, dto);
            cmsBoardJPARepository.flush();
            return convertToDTO(entity);
        } catch (RuntimeException exception) {
            throw translateBoardConstraint(exception);
        }
    }

    /** UNIQUE를 커밋 전에 검사하여 동시 추가의 슬러그 중복도 동일 업무 오류로 변환한다. */
    @Override
    @Transactional
    public CmsBoard.DTO add(CmsBoard.DTO dto) {
        try {
            CmsBoard.DTO saved = super.add(dto);
            cmsBoardJPARepository.flush();
            return saved;
        } catch (RuntimeException exception) {
            throw translateBoardConstraint(exception);
        }
    }

    /** 승인된 슬러그 UNIQUE 위반만 변환하며 다른 무결성 오류는 보존한다. */
    private RuntimeException translateBoardConstraint(RuntimeException exception) {
        RuntimeException translated = exception;
        if (!(exception instanceof DataIntegrityViolationException)) {
            RuntimeException candidate = new HibernateJpaDialect().translateExceptionIfPossible(exception);
            if (candidate != null) {
                translated = candidate;
            }
        }
        if (translated instanceof DataIntegrityViolationException) {
            for (Throwable cause = translated; cause != null; cause = cause.getCause()) {
                if (cause.getMessage() != null
                        && cause.getMessage()
                                .toLowerCase(java.util.Locale.ROOT)
                                .contains("uq_now_cms_board_type_slug")) {
                    return new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"boardSlug"});
                }
            }
        }
        return translated;
    }

    @Override
    @Transactional
    public CmsBoard.DTO remove(CmsBoard.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // tree 추가 메소드 -------------
    @Override
    protected String getTableName() {
        return "now_cms_board";
    }

    @Override
    public CmsBoard.DTO lockByOid(String oid) {
        CmsBoardEntity entity = cmsBoardJPARepository
                .findByOidForUpdate(oid)
                .orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));

        return this.convertToDTO(entity);
    }

    @Override
    @Transactional
    public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {

        if (StringCheck.isEmpty(parentOid)) {
            // root 변경
            return cmsBoardJPARepository.incrementRootSortOrder(sortOrder, value);
        } else {
            return cmsBoardJPARepository.incrementSiblingSortOrder(parentOid, sortOrder, value);
        }
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 목록·페이지·검색 건수에 동일 SQL 상태 조건을 적용한다.
     * 삭제(DELETED)·휴지통(TRASHED) 게시판은 목록에 노출하지 않는다.
     * 후처리 필터링이나 N+1 조회가 없으므로 목록·건수·페이지가 같은 SQL 조건을 공유한다.
     * getCountSpecification 도 이 확장점을 사용하므로 검색 건수와 페이지가 일치한다.
     * @param searchParam 검색 조건
     * @return 활성 및 비활성 행만 포함하는 검색 명세
     */
    @Override
    protected Specification<CmsBoardEntity> getSpecification(SearchParam searchParam) {
        return super.getSpecification(searchParam)
                .and((root, query, builder) ->
                        root.get("itemStatus").in(CmConst.ItemStatus.ENABLED, CmConst.ItemStatus.DISABLED));
    }

    /**
     * 전체 건수에도 목록과 같은 상태 범위를 적용한다.
     * @return 활성 및 비활성 게시판 수
     */
    @Override
    protected long countAllEntity() {
        return cmsBoardJPARepository.count((root, query, builder) ->
                root.get("itemStatus").in(CmConst.ItemStatus.ENABLED, CmConst.ItemStatus.DISABLED));
    }
}
