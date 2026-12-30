/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-02-15 07:56:21
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.UuidUtil;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.persistence.ShareSolidCacheRepository;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareSolidCacheJPARepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Repository("shareSolidCacheJPAdapterRepository")
public class ShareSolidCacheJPAdapterRepository
        extends AbstractSolidCacheJPAAdapter<ShareSolidCache.DTO, ShareSolidCacheEntity>
        implements ShareSolidCacheRepository {

    protected final ShareSolidCacheJPARepository jpaRepository;

    public ShareSolidCacheJPAdapterRepository(
            ShareSolidCacheJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.solid.cache.upsert:}") String querySolidCacheUpsert) {
        super(
                ShareSolidCache.DTO.class,
                ShareSolidCacheEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                querySolidCacheUpsert);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareSolidCacheEntity, byte[]> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareSolidCacheEntity convertToEntity(ShareSolidCache.DTO dto) {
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

        ShareSolidCacheEntity entity = new ShareSolidCacheEntity();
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
    protected ShareSolidCache.DTO convertToDTO(ShareSolidCacheEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String stringId = UuidUtil.toString(entity.getCacheId());
        String cacheKey = getString(entity.getCacheKey());
        String cacheValue = getString(entity.getCacheValue());

        return ShareSolidCache.DTO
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
        Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findByKey(keyHash, keyBytes);
        if (optEntity.isPresent()) {

            ShareSolidCacheEntity entity = optEntity.get();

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
        Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findActive(keyHash, keyBytes, DateUtil.currentTime());
        if (optEntity.isEmpty()) {
            return null;
        }

        ShareSolidCacheEntity entity = optEntity.get();
        if (!ByteUtil.equals(keyBytes, entity.getCacheKey())) {
            log.error("L2 cache key mismatch");
            return null;
        }
        return entity.getCacheValue();
    }

    @Override
    protected String getTableName() {
        return "now_share_solid_cache";
    }

    @Override
    protected ShareSolidCacheEntity toEntity(
            byte[] cacheId, Long keyHash, byte[] keyBytes, byte[] valueBytes, Long ttlMillis, String group) {
        return new ShareSolidCacheEntity(cacheId, keyHash, keyBytes, valueBytes, ttlMillis, group);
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
