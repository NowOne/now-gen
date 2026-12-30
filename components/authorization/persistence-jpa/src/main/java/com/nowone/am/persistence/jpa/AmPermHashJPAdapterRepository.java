/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:49:37
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.persistence.AmPermHashRepository;
import com.nowone.am.persistence.jpa.entity.AmPermHashEntity;
import com.nowone.am.persistence.jpa.repository.AmPermHashJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amPermHashJPAdapterRepository")
public class AmPermHashJPAdapterRepository extends AbstractJPAAdapter<AmPermHash.DTO, AmPermHashEntity, String>
        implements AmPermHashRepository {

    // @Autowired
    protected final AmPermHashJPARepository jpaRepository;

    public AmPermHashJPAdapterRepository(
            AmPermHashJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmPermHash.DTO.class, AmPermHashEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    protected String newOid() {
        return idGenerator.id();
    }

    @Override
    protected SearchableJpaRepository<AmPermHashEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmPermHashEntity convertToEntity(AmPermHash.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmPermHashEntity entity = new AmPermHashEntity();
        entity.setOid(dto.getOid());
        entity.setHashCode(dto.getHashCode());
        entity.setHashName(dto.getHashName());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmPermHash.DTO convertToDTO(AmPermHashEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmPermHash.DTO
                .builder()
                .oid(entity.getOid())
                .hashCode(entity.getHashCode())
                .hashName(entity.getHashName())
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
    protected AmPermHashEntity updateToEntity(AmPermHashEntity entity, AmPermHash.DTO dto) {

        if (dto.getHashCode() != null) {
            entity.setHashCode(dto.getHashCode());
        }

        if (dto.getHashName() != null) {
            entity.setHashName(dto.getHashName());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        return entity;
    }

    @Override
    @Transactional
    public AmPermHash.DTO edit(AmPermHash.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmPermHash.DTO remove(AmPermHash.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
