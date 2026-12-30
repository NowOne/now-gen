/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-04 18:27:07
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.persistence.ShareIpFilterRepository;
import com.nowone.share.persistence.jpa.entity.ShareIpFilterEntity;
import com.nowone.share.persistence.jpa.repository.ShareIpFilterJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import java.util.Optional;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareIpFilterJPAdapterRepository")
public class ShareIpFilterJPAdapterRepository extends AbstractJPAAdapter<ShareIpFilter.DTO, ShareIpFilterEntity, String>
        implements ShareIpFilterRepository {

    // @Autowired
    protected final ShareIpFilterJPARepository jpaRepository;

    public ShareIpFilterJPAdapterRepository(
            ShareIpFilterJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareIpFilter.DTO.class, ShareIpFilterEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareIpFilterEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareIpFilterEntity convertToEntity(ShareIpFilter.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareIpFilterEntity entity = new ShareIpFilterEntity();
        entity.setOid(dto.getOid());
        entity.setEntityOid(dto.getEntityOid());
        entity.setEntityType(dto.getEntityType());
        entity.setIpTitle(dto.getIpTitle());
        entity.setIpValue(dto.getIpValue());
        entity.setIpType(dto.getIpType());
        entity.setAccessType(dto.getAccessType());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected ShareIpFilter.DTO convertToDTO(ShareIpFilterEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareIpFilter.DTO
                .builder()
                .oid(entity.getOid())
                .entityOid(entity.getEntityOid())
                .entityType(entity.getEntityType())
                .ipTitle(entity.getIpTitle())
                .ipValue(entity.getIpValue())
                .ipType(entity.getIpType())
                .accessType(entity.getAccessType())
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
    protected ShareIpFilterEntity updateToEntity(ShareIpFilterEntity entity, ShareIpFilter.DTO dto) {

        if (dto.getEntityOid() != null) {
            entity.setEntityOid(dto.getEntityOid());
        }

        if (dto.getEntityType() != null) {
            entity.setEntityType(dto.getEntityType());
        }

        if (dto.getIpTitle() != null) {
            entity.setIpTitle(dto.getIpTitle());
        }

        if (dto.getIpValue() != null) {
            entity.setIpValue(dto.getIpValue());
        }

        if (dto.getIpType() != null) {
            entity.setIpType(dto.getIpType());
        }

        if (dto.getAccessType() != null) {
            entity.setAccessType(dto.getAccessType());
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
    public ShareIpFilter.DTO edit(ShareIpFilter.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareIpFilter.DTO remove(ShareIpFilter.DTO dto) {
        return findForUpdate(dto.getOid())
                .map(this::delete)
                .map(this::convertToDTO)
                .orElse(null);
    }

    /** 수정 이벤트의 이전 유형은 잠금 획득 후의 데이터로 결정한다. */
    @Override
    @Transactional
    public ShareIpFilter.DTO getForUpdate(String oid) {
        return findForUpdate(oid)
                .map(this::convertToDTO)
                .orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));
    }

    /** 잠금 쿼리만으로는 외부 트랜잭션에서 먼저 읽은 엔티티가 갱신되지 않아 다시 읽는다. */
    private Optional<ShareIpFilterEntity> findForUpdate(String oid) {
        Objects.requireNonNull(oid, "id must not be null");
        Optional<ShareIpFilterEntity> row = jpaRepository.findByOidForUpdate(oid);
        row.ifPresent(entity -> entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE));
        return row;
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
