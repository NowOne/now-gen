/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-07-01 13:37:54
 */

package com.nowone.cm.service.abst;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.cm.service.CmSolidCacheService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringByteUtil;
import com.nowone.cm.util.UuidUtil;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public abstract class AbstractSolidCacheService<D extends SolidCache.DTO, R extends CmSolidCacheRepository<D>>
        extends AbstractCmService<D, byte[], R> implements CmSolidCacheService<D> {

    public AbstractSolidCacheService(IdGenerator idGenerator, R repository) {
        super(idGenerator, repository);
    }

    protected byte[] getNewCacheId() {
        UUID uuid = UuidUtil.v7();
        return UuidUtil.toBytes(uuid);
    }

    protected byte[] toBytes(String value) {
        return StringByteUtil.toBytes(value);
    }

    protected String toString(byte[] value) {
        return StringByteUtil.toStr(value);
    }

    @Override
    public SolidCache.DTO get(String oid) {
        byte[] cacheId = UuidUtil.toBytes(oid);

        return get(cacheId);
    }

    @Override
    public void remove(String oid) {
        byte[] cacheId = UuidUtil.toBytes(oid);

        @SuppressWarnings("unchecked")
        D dto = (D) SolidCache.DTO.builder().cacheId(cacheId).build();

        remove(dto);
    }

    @Override
    public String getValueByKey(String key) {

        byte[] bytes = repository.getValueByKey(key);
        if (bytes == null) {
            return null;
        }

        return toString(bytes);
    }

    @Override
    @Transactional
    public void saveValue(String key, String value) {

        if (key == null) {
            return;
        }

        saveValue(key, value, 0L, null);
    }

    /**
     * UPSERT: 구현체에서 INSERT ... ON DUPLICATE KEY UPDATE 또는 MERGE 사용
     * unique 를 이용해서 검사후 없으면 insert
     */
    @Override
    @Transactional
    public void saveValue(String key, String value, long ttlMillis, String group) {

        if (key == null) {
            return;
        }

        if (group == null) {
            group = "COMMON";
        }

        byte[] cacheId = getNewCacheId();

        repository.saveValue(cacheId, key, toBytes(value), ttlMillis, group);
    }

    @Override
    @Transactional
    public void removeByKey(String key) {
        if (key == null) {
            return;
        }

        repository.removeByKey(key);
    }

    @Override
    @Transactional
    public void removeByGroup(String group) {
        if (group == null) {
            return;
        }

        repository.removeByGroup(group);
    }

    /**
     * 캐시 엔트리를 추가한다.
     *
     * <p>추가 정책:</p>
     * <ul>
     *   <li>{@code dto.cacheId == null} → 신규 UUID 발급</li>
     *   <li>{@code dto.expiresAt == 0L} → {@code null}로 정규화 (만료 없음)</li>
     *   <li>{@code insertTime} → 현재 시각으로 자동 세팅</li>
     * </ul>
     */
    @Override
    @Transactional
    public D add(D dto) {
        SolidCache.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        if (dto.getCacheId() == null) {
            builder.cacheId(getNewCacheId());
        }

        if (dto.getExpiresAt() != null && Objects.equals(dto.getExpiresAt(), 0L)) {
            builder.expiresAt(null);
        }

        builder.insertTime(DateUtil.currentTime());

        @SuppressWarnings("unchecked")
        D finalDto = (D) builder.build();

        return super.add(finalDto);
    }
}
