/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.UuidUtil;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.persistence.ShareDbCacheRepository;
import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareDbCacheJPARepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareDbCacheJPAdapterRepository")
public class ShareDbCacheJPAdapterRepository extends AbstractSolidCacheJPAAdapter<ShareDbCache.DTO, ShareDbCacheEntity>
        implements ShareDbCacheRepository {

    // @Autowired
    protected final ShareDbCacheJPARepository jpaRepository;

    public ShareDbCacheJPAdapterRepository(
            ShareDbCacheJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.solid.cache.upsert:}") String querySolidCacheUpsert) {
        super(
                ShareDbCache.DTO.class,
                ShareDbCacheEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                querySolidCacheUpsert);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareDbCacheEntity, byte[]> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareDbCacheEntity convertToEntity(ShareDbCache.DTO dto) {
        if (dto == null) {
            return null;
        }

        byte[] keyBytes = null;
        Long keyHash = null;
        if (dto.getCacheKey() != null) {
            keyBytes = getBytes(dto.getCacheKey());

            keyHash = generateHash(keyBytes);
        }

        byte[] cacheValue = null;
        long byteSize = 0;
        if (dto.getCacheValue() != null) {
            cacheValue = getBytes(dto.getCacheValue());
            byteSize = cacheValue.length;
        }

        ShareDbCacheEntity entity = new ShareDbCacheEntity();
        entity.setCacheId(dto.getCacheId());
        entity.setKeyHash(keyHash);
        entity.setCacheKey(keyBytes);
        entity.setCacheGroup(dto.getCacheGroup());
        entity.setCacheValue(cacheValue);
        entity.setByteSize(byteSize);
        entity.setInsertTime(dto.getInsertTime());
        entity.setExpiresAt(dto.getExpiresAt());
        return entity;
    }

    @Override
    protected ShareDbCache.DTO convertToDTO(ShareDbCacheEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String stringId = UuidUtil.toString(entity.getCacheId());
        String cacheKey = getString(entity.getCacheKey());
        String cacheValue = getString(entity.getCacheValue());

        return ShareDbCache.DTO
                .builder()
                .oid(stringId)
                .cacheId(entity.getCacheId())
                .keyHash(entity.getKeyHash())
                .cacheKey(cacheKey)
                .cacheGroup(entity.getCacheGroup())
                .cacheValue(cacheValue)
                .byteSize(entity.getByteSize())
                .insertTime(entity.getInsertTime())
                .expiresAt(entity.getExpiresAt())
                .build();
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    @Transactional(readOnly = true)
    public byte[] getIdByKey(String key) {
        byte[] keyBytes = getBytes(key);
        long keyHash = generateHash(keyBytes);
        Optional<ShareDbCacheEntity> optEntity = jpaRepository.findByKey(keyHash, keyBytes);
        if (optEntity.isPresent()) {

            ShareDbCacheEntity entity = optEntity.get();

            if (ByteUtil.equals(keyBytes, entity.getCacheKey())) {
                // 키 검사
                return entity.getCacheId();
            }

            return null;
        }

        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getValueByKey(String key) {
        byte[] keyBytes = getBytes(key);
        long keyHash = generateHash(keyBytes);
        Optional<ShareDbCacheEntity> optEntity = jpaRepository.findActive(keyHash, keyBytes, DateUtil.currentTime());
        if (optEntity.isPresent()) {

            ShareDbCacheEntity entity = optEntity.get();

            if (ByteUtil.equals(keyBytes, entity.getCacheKey())) {
                // 키 검사
                return entity.getCacheValue();
            }

            return null;
        }

        return null;
    }

    @Override
    protected String getTableName() {
        return "now_share_db_cache";
    }

    @Override
    protected ShareDbCacheEntity toEntity(
            byte[] cacheId, Long keyHash, byte[] keyBytes, byte[] valueBytes, Long ttlMillis, String group) {
        return new ShareDbCacheEntity(cacheId, keyHash, keyBytes, valueBytes, ttlMillis, group);
    }

    @Override
    @Transactional
    public byte[] removeAndGetValueByKey(String key) {
        if (key == null) return null;

        byte[] keyBytes = getBytes(key);
        long keyHash = generateHash(keyBytes);
        Optional<ShareDbCacheEntity> found = jpaRepository.lockByKey(keyHash, keyBytes);
        if (found.isEmpty()) return null;

        ShareDbCacheEntity entity = found.get();
        // 잠금 대기 중 만료될 수 있으므로 획득 후 밀리초 시각으로 판정한다.
        Long expiresAt = entity.getExpiresAt();
        boolean expired = expiresAt != null && expiresAt <= DateUtil.currentTime();
        byte[] value = expired ? null : entity.getCacheValue().clone();
        jpaRepository.delete(entity);
        // 잠금은 참여한 트랜잭션의 커밋까지 유지되며, 롤백하면 삭제도 함께 취소된다.
        return value;
    }

    @Override
    @Transactional
    public void removeByKey(String key) {
        if (key == null) return;

        byte[] keyBytes = getBytes(key);
        long keyHash = generateHash(keyBytes);

        jpaRepository.deleteByKeyHashAndCacheKey(keyHash, keyBytes);
    }

    @Override
    @Transactional
    public int removeExpiresAt(int limit) {
        return jpaRepository.deleteExpiredBatch(limit);
    }

    @Override
    @Transactional
    public int removeOldest(int limit) {
        return jpaRepository.deleteOldestBatch(limit);
    }

    @Override
    @Transactional
    public void removeByGroup(String group) {
        if (group == null) return;

        jpaRepository.deleteByCacheGroup(group);
    }
}
