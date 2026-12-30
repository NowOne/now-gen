package com.nowone.cm.restclient;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.persistence.CmSolidCacheRepository;

public abstract class AbstractSolidCacheRestRepository<D extends SolidCache.DTO, I extends SolidCache.Input>
        extends AbstractCmRestClient<D, I, byte[]> implements CmSolidCacheRepository<D> {

    protected abstract D cacheKeyToDTO(String key);

    protected abstract D saveValueToDTO(byte[] cacheId, String key, byte[] valueBytes, Long ttlMillis, String group);

    protected abstract D groupToDTO(String group);

    @Override
    public byte[] getValueByKey(String key) {
        D dto = cacheKeyToDTO(key);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        return requesterSingle(getServiceName("getByKey"), data, byteArrayResponseInputPTR);
    }

    @Override
    public byte[] getIdByKey(String cacheKey) {
        D dto = cacheKeyToDTO(cacheKey);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        return requesterByteArray(getServiceName("getIdByKey"), data);
    }

    @Override
    public void saveValue(byte[] cacheId, String key, byte[] valueBytes, long ttlMillis, String group) {
        D dto = saveValueToDTO(cacheId, key, valueBytes, ttlMillis, group);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        requesterBoolean(getServiceName("saveValue"), data);
    }

    @Override
    public void removeByKey(String key) {
        D dto = cacheKeyToDTO(key);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        requesterBoolean(getServiceName("removeByKey"), data);
    }

    @Override
    public int removeOldest(int limit) {

        CmmDTO.Request<Integer> data =
                CmmDTO.Request.<Integer>builder().data(limit).build();

        return requesterInteger(getServiceName("removeOldest"), data);
    }

    @Override
    public void removeByGroup(String group) {
        D dto = groupToDTO(group);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        requesterBoolean(getServiceName("removeByGroup"), data);
    }

    @Override
    public int removeExpiresAt(int limit) {
        CmmDTO.Request<Integer> data =
                CmmDTO.Request.<Integer>builder().data(limit).build();

        return requesterInteger(getServiceName("removeExpiresAt"), data);
    }
}
