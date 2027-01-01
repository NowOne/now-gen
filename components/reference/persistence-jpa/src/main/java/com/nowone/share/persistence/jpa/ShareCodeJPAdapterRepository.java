/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-02 11:47:42
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.persistence.ShareCodeRepository;
import com.nowone.share.persistence.jpa.entity.ShareCodeEntity;
import com.nowone.share.persistence.jpa.repository.ShareCodeJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import java.util.Optional;
import org.hibernate.Session;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareCodeJPAdapterRepository")
public class ShareCodeJPAdapterRepository extends AbstractJPAAdapter<ShareCode.DTO, ShareCodeEntity, String>
        implements ShareCodeRepository {

    // @Autowired
    protected final ShareCodeJPARepository jpaRepository;

    public ShareCodeJPAdapterRepository(
            ShareCodeJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareCode.DTO.class, ShareCodeEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareCodeEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareCodeEntity convertToEntity(ShareCode.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareCodeEntity entity = new ShareCodeEntity();
        entity.setOid(dto.getOid());
        entity.setCodeType(dto.getCodeType());
        entity.setCode(dto.getCode());
        entity.setCodeName(dto.getCodeName());
        entity.setCodeNote(dto.getCodeNote());
        entity.setSortOrder(dto.getSortOrder());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected ShareCode.DTO convertToDTO(ShareCodeEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareCode.DTO
                .builder()
                .oid(entity.getOid())
                .codeType(entity.getCodeType())
                .code(entity.getCode())
                .codeName(entity.getCodeName())
                .codeNote(entity.getCodeNote())
                .sortOrder(entity.getSortOrder())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected ShareCodeEntity updateToEntity(ShareCodeEntity entity, ShareCode.DTO dto) {

        if (dto.getCodeType() != null) {
            entity.setCodeType(dto.getCodeType());
        }

        if (dto.getCode() != null) {
            entity.setCode(dto.getCode());
        }

        if (dto.getCodeName() != null) {
            entity.setCodeName(dto.getCodeName());
        }

        if (Boolean.TRUE.equals(dto.getClearCodeNote())) {
            entity.setCodeNote(null);
        } else if (dto.getCodeNote() != null) {
            entity.setCodeNote(dto.getCodeNote());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        Long previous = entity.getUpdateTime();
        entity.prepareVersion(previous == null ? curTime : Math.max(Math.incrementExact(previous), curTime));

        return entity;
    }

    /** 직접 지정한 순번도 다음 자동 채번에 반영되도록 모든 등록이 같은 유형별 잠금을 사용한다. */
    @Override
    protected ShareCodeEntity insert(ShareCodeEntity entity) {
        String codeType = entity.getCodeType();
        ShareTransactionLock.acquireCodeOrder((Session) entityManager.getDelegate(), codeType);
        if (entity.getSortOrder() == null || entity.getSortOrder() < 1) {
            long maxOrder = jpaRepository.findMaxSortOrderByCodeType(codeType);
            entity.setSortOrder(Math.incrementExact(Math.max(0L, maxOrder)));
        }
        return super.insert(entity);
    }

    @Override
    @Transactional
    public ShareCode.DTO edit(ShareCode.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareCode.DTO remove(ShareCode.DTO dto) {
        return findForUpdate(dto.getOid())
                .map(this::delete)
                .map(this::convertToDTO)
                .orElse(null);
    }

    /** 수정 이벤트의 이전 유형은 잠금 획득 후의 데이터로 결정한다. */
    @Override
    @Transactional
    public ShareCode.DTO getForUpdate(String oid) {
        return findForUpdate(oid)
                .map(this::convertToDTO)
                .orElseThrow(() -> CmException.builder()
                        .errorCode(CmErrorCode.DATA_NOT_FOUND)
                        .msgId("error.edit.reload")
                        .build());
    }

    /** 잠금 쿼리만으로는 외부 트랜잭션에서 먼저 읽은 엔티티가 갱신되지 않아 다시 읽는다. */
    private Optional<ShareCodeEntity> findForUpdate(String oid) {
        Objects.requireNonNull(oid, "id must not be null");
        Optional<ShareCodeEntity> row = jpaRepository.findByOidForUpdate(oid);
        row.ifPresent(entity -> entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE));
        return row;
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
