/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 16:04:52
 */

package com.nowone.corp.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.corp.cmm.dto.CorpSchema;
import com.nowone.corp.persistence.CorpSchemaRepository;
import com.nowone.corp.persistence.jpa.entity.CorpSchemaEntity;
import com.nowone.corp.persistence.jpa.repository.CorpSchemaJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("corpSchemaJPAdapterRepository")
public class CorpSchemaJPAdapterRepository extends AbstractJPAAdapter<CorpSchema.DTO, CorpSchemaEntity, String>
        implements CorpSchemaRepository {

    // @Autowired
    protected CorpSchemaJPARepository jpaRepository;

    public CorpSchemaJPAdapterRepository(
            CorpSchemaJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CorpSchema.DTO.class, CorpSchemaEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CorpSchemaEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CorpSchemaEntity convertToEntity(CorpSchema.DTO dto) {
        if (dto == null) {
            return null;
        }

        CorpSchemaEntity entity = new CorpSchemaEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setSchemaId(dto.getSchemaId());
        entity.setSchemaTitle(dto.getSchemaTitle());
        entity.setSortOrder(dto.getSortOrder());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CorpSchema.DTO convertToDTO(CorpSchemaEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CorpSchema.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .schemaId(entity.getSchemaId())
                .schemaTitle(entity.getSchemaTitle())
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
    protected CorpSchemaEntity updateToEntity(CorpSchemaEntity entity, CorpSchema.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getSchemaId() != null) {
            entity.setSchemaId(dto.getSchemaId());
        }

        if (dto.getSchemaTitle() != null) {
            entity.setSchemaTitle(dto.getSchemaTitle());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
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
    public CorpSchema.DTO edit(CorpSchema.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CorpSchema.DTO remove(CorpSchema.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
