/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsContentBoardRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentBoardJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.JoinType;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentBoardJPAdapterRepository")
public class CmsContentBoardJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentBoard.DTO, CmsContentBoardEntity, String>
        implements CmsContentBoardRepository {

    protected final CmsContentBoardJPARepository cmsContentBoardJPARepository;

    public CmsContentBoardJPAdapterRepository(
            CmsContentBoardJPARepository cmsContentBoardJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentBoard.DTO.class, CmsContentBoardEntity.class, entityManager, modelMapper, idGenerator);

        this.cmsContentBoardJPARepository = cmsContentBoardJPARepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentBoardEntity, String> getJPARepository() {
        return cmsContentBoardJPARepository;
    }

    /**
     * onetoone onetomany 연관 메핑 이름 가져옴
     * 연관 메핑이 없으면 root 되돌려줌
     * @param column
     */
    @Override
    protected String getJoinName(String column) {

        if ("cntTitle".equals(column)) {
            return "cmsContent";
        } else if ("cntType".equals(column)) {
            return "cmsContent";
        } else if ("ownerUserOid".equals(column)) {
            return "cmsContent";
        }

        return super.getJoinName(column);
    }

    /**
     * fetch시 join할 테이블 이름
     * String: JoinType
     */
    @Override
    protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
        Map<String, JoinType> fetchJoinMap = new HashMap<>();
        fetchJoinMap.put("cmsContent", JoinType.INNER);
        // fetchJoinMap.put("cmsBoard", JoinType.INNER); // cmsBoard Lazy 가져온다.

        return fetchJoinMap;
    }

    @Override
    protected CmsContentBoardEntity convertToEntity(CmsContentBoard.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentBoardEntity entity = new CmsContentBoardEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setBoardOid(dto.getBoardOid());
        entity.setSortOrder(dto.getSortOrder());
        entity.setPrimaryYn(dto.getPrimaryYn());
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
    protected CmsContentBoard.DTO convertToDTO(CmsContentBoardEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        CmsContentBoard.DTO dto = CmsContentBoard.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .boardOid(entity.getBoardOid())
                .sortOrder(entity.getSortOrder())
                .primaryYn(entity.getPrimaryYn())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .build();

        // 조인한 콘텐츠 정보를 채운다. fetch join 으로 함께 조회되므로 추가 조회가 없다.
        CmsContentEntity contentEntity = entity.getCmsContent();
        if (contentEntity != null) {
            dto = dto.toBuilder()
                    .cntTitle(contentEntity.getCntTitle())
                    .cntType(contentEntity.getCntType())
                    .cntStatus(contentEntity.getCntStatus())
                    .cntSummary(contentEntity.getCntSummary())
                    .ownerUserOid(contentEntity.getOwnerUserOid())
                    .build();
        }

        return dto;
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsContentBoardEntity updateToEntity(CmsContentBoardEntity entity, CmsContentBoard.DTO dto) {

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getBoardOid() != null) {
            entity.setBoardOid(dto.getBoardOid());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getPrimaryYn() != null) {
            entity.setPrimaryYn(dto.getPrimaryYn());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getDeleteUser() != null) {
            entity.setDeleteUser(dto.getDeleteUser());
        }

        if (dto.getDeleteTime() != null) {
            entity.setDeleteTime(dto.getDeleteTime());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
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
    public CmsContentBoard.DTO edit(CmsContentBoard.DTO dto) {
        CmsContentBoardEntity entity = this.getEntity(dto.getOid());

        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        try {
            updateToEntity(entity, dto);
            cmsContentBoardJPARepository.flush();
            return convertToDTO(entity);
        } catch (RuntimeException exception) {
            throw translateConstraint(exception);
        }
    }

    @Override
    @Transactional
    public CmsContentBoard.DTO remove(CmsContentBoard.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public boolean conflictsWithStaffBoard(String cntOid, String boardOid, boolean staff) {
        return !entityManager
                .createQuery("""
                select m.oid from CmsContentBoardEntity m
                where m.cntOid = :cntOid and m.boardOid <> :boardOid
                    and (:staff = true or m.cmsBoard.boardType in :staffTypes)
                """, String.class)
                .setParameter("cntOid", cntOid)
                .setParameter("boardOid", boardOid)
                .setParameter("staff", staff)
                .setParameter("staffTypes", CmsBoardPath.STAFF_TYPES)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    /** 서비스 반환 전에 UNIQUE를 검증하고 중복만 공통 업무 코드로 변환한다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO add(CmsContentBoard.DTO dto) {
        try {
            CmsContentBoard.DTO saved = super.add(dto);
            cmsContentBoardJPARepository.flush();
            return saved;
        } catch (RuntimeException exception) {
            throw translateConstraint(exception);
        }
    }

    /** 이름이 일치하는 UNIQUE 위반만 변환하고 다른 무결성 오류는 보존한다. */
    private RuntimeException translateConstraint(RuntimeException exception) {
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
                        && cause.getMessage().toLowerCase(Locale.ROOT).contains("uq_now_cms_cnt_board_cnt_board")) {
                    return new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"boardOid"});
                }
            }
        }
        return translated;
    }

    // 소스 생성후 추가된 메소드  =========================================================
}
