/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-14 11:56:33
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.cmm.dto.ShareAuthCode;
import com.nowone.share.persistence.ShareAuthCodeRepository;
import com.nowone.share.persistence.jpa.entity.ShareAuthCodeEntity;
import com.nowone.share.persistence.jpa.repository.ShareAuthCodeJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareAuthCodeJPAdapterRepository")
public class ShareAuthCodeJPAdapterRepository extends AbstractJPAAdapter<ShareAuthCode.DTO, ShareAuthCodeEntity, String>
        implements ShareAuthCodeRepository {

    // @Autowired
    protected final ShareAuthCodeJPARepository jpaRepository;

    public ShareAuthCodeJPAdapterRepository(
            ShareAuthCodeJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareAuthCode.DTO.class, ShareAuthCodeEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareAuthCodeEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareAuthCodeEntity convertToEntity(ShareAuthCode.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareAuthCodeEntity entity = new ShareAuthCodeEntity();
        entity.setOid(dto.getOid());
        entity.setUserOid(dto.getUserOid());
        entity.setUserId(dto.getUserId());
        entity.setClientOid(dto.getClientOid());
        entity.setClientId(dto.getClientId());
        entity.setSid(dto.getSid());
        entity.setQueryString(dto.getQueryString());
        entity.setCustomInfo(dto.getCustomInfo());
        entity.setExpired(dto.getExpired());
        entity.setMaxExpiredTime(dto.getMaxExpiredTime());
        entity.setExpiredTime(dto.getExpiredTime());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected ShareAuthCode.DTO convertToDTO(ShareAuthCodeEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareAuthCode.DTO
                .builder()
                .oid(entity.getOid())
                .userOid(entity.getUserOid())
                .userId(entity.getUserId())
                .clientOid(entity.getClientOid())
                .clientId(entity.getClientId())
                .sid(entity.getSid())
                .queryString(entity.getQueryString())
                .customInfo(entity.getCustomInfo())
                .expired(entity.getExpired())
                .maxExpiredTime(entity.getMaxExpiredTime())
                .expiredTime(entity.getExpiredTime())
                .insertTime(entity.getInsertTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected ShareAuthCodeEntity updateToEntity(ShareAuthCodeEntity entity, ShareAuthCode.DTO dto) {

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getUserId() != null) {
            entity.setUserId(dto.getUserId());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getClientId() != null) {
            entity.setClientId(dto.getClientId());
        }

        if (dto.getSid() != null) {
            entity.setSid(dto.getSid());
        }

        if (dto.getQueryString() != null) {
            entity.setQueryString(dto.getQueryString());
        }

        if (dto.getCustomInfo() != null) {
            entity.setCustomInfo(dto.getCustomInfo());
        }

        if (dto.getExpired() != null) {
            entity.setExpired(dto.getExpired());
        }

        if (dto.getMaxExpiredTime() != null) {
            entity.setMaxExpiredTime(dto.getMaxExpiredTime());
        }

        if (dto.getExpiredTime() != null) {
            entity.setExpiredTime(dto.getExpiredTime());
        }

        return entity;
    }

    @Override
    @Transactional
    public ShareAuthCode.DTO edit(ShareAuthCode.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareAuthCode.DTO remove(ShareAuthCode.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
