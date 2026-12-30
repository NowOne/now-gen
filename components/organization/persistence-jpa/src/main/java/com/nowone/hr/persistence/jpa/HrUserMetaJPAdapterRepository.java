/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrUserMetaRepository;
import com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity;
import com.nowone.hr.persistence.jpa.repository.HrUserMetaJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("hrUserMetaJPAdapterRepository")
public class HrUserMetaJPAdapterRepository extends AbstractJPAAdapter<HrUserMeta.DTO, HrUserMetaEntity, String>
        implements HrUserMetaRepository {

    protected final HrUserMetaJPARepository jpaRepository;

    public HrUserMetaJPAdapterRepository(
            HrUserMetaJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(HrUserMeta.DTO.class, HrUserMetaEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<HrUserMetaEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected HrUserMetaEntity convertToEntity(HrUserMeta.DTO dto) {
        if (dto == null) {
            return null;
        }

        HrUserMetaEntity entity = new HrUserMetaEntity();
        entity.setOid(dto.getOid());
        entity.setUserOid(dto.getUserOid());
        entity.setMetaType(dto.getMetaType());
        entity.setMetaValue(dto.getMetaValue());
        entity.setMetaName(dto.getMetaName());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected HrUserMeta.DTO convertToDTO(HrUserMetaEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return HrUserMeta.DTO
                .builder()
                .oid(entity.getOid())
                .userOid(entity.getUserOid())
                .metaType(entity.getMetaType())
                .metaValue(entity.getMetaValue())
                .metaName(entity.getMetaName())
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
    protected HrUserMetaEntity updateToEntity(HrUserMetaEntity entity, HrUserMeta.DTO dto) {

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getMetaType() != null) {
            entity.setMetaType(dto.getMetaType());
        }

        if (dto.getMetaValue() != null) {
            entity.setMetaValue(dto.getMetaValue());
        }

        if (dto.getMetaName() != null) {
            entity.setMetaName(dto.getMetaName());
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
    public HrUserMeta.DTO edit(HrUserMeta.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    /** 메타는 서비스에서 비활성화한다. 저장소의 직접 삭제는 식별자 삭제와 같은 오류로 거부한다. */
    @Override
    public HrUserMeta.DTO remove(HrUserMeta.DTO dto) {
        return remove(dto == null ? null : dto.getOid());
    }

    /** 식별자만 넘겨도 공통 어댑터의 물리 삭제에 도달하지 않도록 한다. */
    @Override
    public HrUserMeta.DTO remove(String oid) {
        throw new CmException("hrUserMetaDeletionForbidden", CmErrorCode.ACCESS_DENIED);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
