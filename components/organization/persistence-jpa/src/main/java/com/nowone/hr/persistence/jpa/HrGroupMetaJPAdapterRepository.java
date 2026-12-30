/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.persistence.HrGroupMetaRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupMetaEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupMetaJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("hrGroupMetaJPAdapterRepository")
public class HrGroupMetaJPAdapterRepository extends AbstractJPAAdapter<HrGroupMeta.DTO, HrGroupMetaEntity, String>
        implements HrGroupMetaRepository {

    protected final HrGroupMetaJPARepository jpaRepository;

    public HrGroupMetaJPAdapterRepository(
            HrGroupMetaJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(HrGroupMeta.DTO.class, HrGroupMetaEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<HrGroupMetaEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected HrGroupMetaEntity convertToEntity(HrGroupMeta.DTO dto) {
        if (dto == null) {
            return null;
        }

        HrGroupMetaEntity entity = new HrGroupMetaEntity();
        entity.setOid(dto.getOid());
        entity.setGroupOid(dto.getGroupOid());
        entity.setMetaType(dto.getMetaType());
        entity.setMetaValue(dto.getMetaValue());
        entity.setTypeOid(dto.getTypeOid());
        entity.setMetaName(dto.getMetaName());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected HrGroupMeta.DTO convertToDTO(HrGroupMetaEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return HrGroupMeta.DTO
                .builder()
                .oid(entity.getOid())
                .groupOid(entity.getGroupOid())
                .metaType(entity.getMetaType())
                .metaValue(entity.getMetaValue())
                .typeOid(entity.getTypeOid())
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
    protected HrGroupMetaEntity updateToEntity(HrGroupMetaEntity entity, HrGroupMeta.DTO dto) {

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getMetaType() != null) {
            entity.setMetaType(dto.getMetaType());
        }

        if (dto.getMetaValue() != null) {
            entity.setMetaValue(dto.getMetaValue());
        }

        if (dto.getTypeOid() != null) {
            entity.setTypeOid(dto.getTypeOid());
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
    public HrGroupMeta.DTO edit(HrGroupMeta.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    /** 메타는 서비스에서 비활성화한다. 저장소의 직접 삭제는 식별자 삭제와 같은 오류로 거부한다. */
    @Override
    public HrGroupMeta.DTO remove(HrGroupMeta.DTO dto) {
        return remove(dto == null ? null : dto.getOid());
    }

    /** 식별자만 넘겨도 공통 어댑터의 물리 삭제에 도달하지 않도록 한다. */
    @Override
    public HrGroupMeta.DTO remove(String oid) {
        throw new CmException("hrGroupMetaDeletionForbidden", CmErrorCode.ACCESS_DENIED);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
