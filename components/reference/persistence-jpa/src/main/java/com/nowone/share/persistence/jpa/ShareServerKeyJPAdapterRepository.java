/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.persistence.ShareServerKeyRepository;
import com.nowone.share.persistence.jpa.entity.ShareServerKeyEntity;
import com.nowone.share.persistence.jpa.repository.ShareServerKeyJPARepository;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareServerKeyJPAdapterRepository")
public class ShareServerKeyJPAdapterRepository
        extends AbstractJPAAdapter<ShareServerKey.DTO, ShareServerKeyEntity, String>
        implements ShareServerKeyRepository {

    // @Autowired
    protected final ShareServerKeyJPARepository jpaRepository;

    public ShareServerKeyJPAdapterRepository(
            ShareServerKeyJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareServerKey.DTO.class, ShareServerKeyEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareServerKeyEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareServerKeyEntity convertToEntity(ShareServerKey.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareServerKeyEntity entity = new ShareServerKeyEntity();
        entity.setOid(dto.getOid());
        entity.setKeyType(dto.getKeyType());
        entity.setPublicKey(dto.getPublicKey());
        entity.setPrivateKey(dto.getPrivateKey());
        entity.setKeyVersion(dto.getKeyVersion());
        entity.setExpired(dto.getExpired());
        entity.setExpiredTime(dto.getExpiredTime());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected ShareServerKey.DTO convertToDTO(ShareServerKeyEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareServerKey.DTO
                .builder()
                .oid(entity.getOid())
                .keyType(entity.getKeyType())
                .publicKey(entity.getPublicKey())
                .privateKey(entity.getPrivateKey())
                .keyVersion(entity.getKeyVersion())
                .expired(entity.getExpired())
                .expiredTime(entity.getExpiredTime())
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
    protected ShareServerKeyEntity updateToEntity(ShareServerKeyEntity entity, ShareServerKey.DTO dto) {

        if (dto.getKeyType() != null) {
            entity.setKeyType(dto.getKeyType());
        }

        if (dto.getPublicKey() != null) {
            entity.setPublicKey(dto.getPublicKey());
        }

        if (dto.getPrivateKey() != null) {
            entity.setPrivateKey(dto.getPrivateKey());
        }

        if (dto.getKeyVersion() != null) {
            entity.setKeyVersion(dto.getKeyVersion());
        }

        if (dto.getExpired() != null) {
            entity.setExpired(dto.getExpired());
        }

        if (dto.getExpiredTime() != null) {
            entity.setExpiredTime(dto.getExpiredTime());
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
    public ShareServerKey.DTO edit(ShareServerKey.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareServerKey.DTO remove(ShareServerKey.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    protected ShareServerKeyEntity insert(ShareServerKeyEntity entity) {
        String keyType = entity.getKeyType();
        ShareTransactionLock.acquireServerKey((Session) entityManager.getDelegate(), keyType);
        // 입력 버전을 신뢰하지 않고, 앞선 트랜잭션이 끝난 뒤에만 다음 버전을 확정한다.
        entity.setKeyVersion(Math.incrementExact(jpaRepository.findMaxVersionByKeyType(keyType)));
        return super.insert(entity);
    }

    @Override
    @Transactional
    public ShareServerKey.DTO enable(String oid, String updateUser) {
        ShareServerKeyEntity entity = this.getEntity(oid);
        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (CmConst.ItemStatus.ENABLED.equals(entity.getItemStatus())) {
            // 이미 사용가능 이면
            return convertToDTO(entity);
        }

        // 모든 키를 disable 시킨다.
        jpaRepository.updateDisable(entity.getKeyType());

        entity.setItemStatus(CmConst.ItemStatus.ENABLED);
        if (updateUser != null) {
            entity.setUpdateUser(updateUser);
        }

        entity.setUpdateTime(DateUtil.currentTime());

        return convertToDTO(entity);
    }

    @Override
    @Transactional
    public ShareServerKey.DTO expire(String oid, String updateUser) {
        ShareServerKeyEntity entity = this.getEntity(oid);
        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        entity.setExpired(CmConst.YES);
        entity.setItemStatus(CmConst.ItemStatus.DISABLED);
        entity.setPublicKey("-");
        entity.setPrivateKey("-");
        if (updateUser != null) {
            entity.setUpdateUser(updateUser);
        }

        long curTime = DateUtil.currentTime();
        entity.setExpiredTime(curTime);
        entity.setUpdateTime(curTime);

        return convertToDTO(entity);
    }
}
