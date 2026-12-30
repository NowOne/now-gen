package com.nowone.cm.data.jpa.persistence.abst;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.entity.AbstractSolidCacheEntity;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.cm.util.StringByteUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.UuidUtil;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import net.openhft.hashing.LongHashFunction;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA 사용시 상속 받는 추상 클래스. 몇 개의 메소드를 자동으로 생성 시켜 준다.
 *
 * @author 		나우원(NowOne)
 * @version 	2.0
 * @param <D>
 * @param <E> JPA Entity
 * @param <ID> JPA Entity ID
 *
 *  [ Modification Information ]
 */
public abstract class AbstractSolidCacheJPAAdapter<D extends SolidCache.DTO, E extends AbstractSolidCacheEntity>
        extends AbstractJPAAdapter<D, E, byte[]> implements CmSolidCacheRepository<D> {

    protected final String solidCacheUpsertQuery;

    // 인스턴스를 재사용하여 할당을 방지합니다.
    private static final LongHashFunction XX_HASH3 = LongHashFunction.xx3();

    protected AbstractSolidCacheJPAAdapter(
            Class<D> dtoClass,
            Class<E> entityClass,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.solid.cache.upsert:}") String querySolidCacheUpsert) {
        super(dtoClass, entityClass, entityManager, modelMapper, idGenerator);

        this.solidCacheUpsertQuery = resolveTemplateQuery(querySolidCacheUpsert, "[solid_cache_name]", getTableName());
    }

    /**
     * table name
     * @return
     */
    protected abstract String getTableName();

    protected byte[] getBytes(String value) {
        return StringByteUtil.toBytes(value);
    }

    protected String getString(byte[] value) {
        return StringByteUtil.toStr(value);
    }

    protected long generateHash(String key) {
        if (key == null || key.isEmpty()) {
            return 0L;
        }
        // 문자열을 UTF-8 바이트 배열로 변환하여 처리
        return generateHash(getBytes(key));
    }

    protected long generateHash(byte[] key) {
        if (key == null) return 0L;

        return XX_HASH3.hashBytes(key);
    }

    protected int saveUpsert(AbstractSolidCacheEntity entity) {

        Map<String, Object> params = new HashMap<>();

        params.put("cacheId", entity.getCacheId());
        params.put("keyHash", entity.getKeyHash());
        params.put("cacheKey", entity.getCacheKey());
        params.put("cacheGroup", entity.getCacheGroup());
        params.put("cacheValue", entity.getCacheValue());
        params.put("byteSize", entity.getByteSize());
        params.put("insertTime", entity.getInsertTime());
        params.put("expiresAt", entity.getExpiresAt());

        return this.updateNativeQuery(solidCacheUpsertQuery, params);
    }

    protected abstract E toEntity(
            byte[] cacheId, Long keyHash, byte[] keyBytes, byte[] valueBytes, Long ttlMillis, String group);

    @Override
    @Transactional
    public void saveValue(byte[] cacheId, String key, byte[] valueBytes, long ttlMillis, String group) {
        byte[] keyBytes = getBytes(key);
        long keyHash = generateHash(keyBytes);

        if (group == null) {
            group = "";
        }

        E entity = toEntity(cacheId, keyHash, keyBytes, valueBytes, ttlMillis, group);

        this.saveUpsert(entity);
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected E updateToEntity(E entity, D dto) {

        if (dto.getCacheKey() != null) {

            byte[] keyBytes = getBytes(dto.getCacheKey());

            Long keyHash = generateHash(keyBytes);

            entity.setCacheKey(keyBytes);
            entity.setKeyHash(keyHash);
        }

        if (dto.getCacheValue() != null) {
            byte[] cacheValue = getBytes(dto.getCacheValue());
            long byteSize = cacheValue.length;
            entity.setCacheValue(cacheValue);

            entity.setByteSize(byteSize);
        }

        if (dto.getExpiresAt() != null) {
            entity.setExpiresAt(dto.getExpiresAt());
        }

        return entity;
    }

    @Override
    @Transactional
    public D edit(D dto) {

        E entity = this.getEntity(dto.getCacheId());

        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        updateToEntity(entity, dto);

        return convertToDTO(entity);
    }

    @Override
    @Transactional
    public D remove(D dto) {

        byte[] cacheId = dto.getCacheId();

        if (cacheId == null) {
            // cacheId가 없으면 oid를 이용해서 cacheId를 만든다.
            if (StringCheck.isEmpty(dto.getOid())) {
                throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"oid"});
            }

            cacheId = UuidUtil.toBytes(dto.getOid());
        }

        return super.remove(cacheId);
    }
}
