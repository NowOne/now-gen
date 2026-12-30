/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.restclient.controller;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.persistence.CmSolidCacheRepository;

public abstract class AbstractSolidCacheRepositoryRestController<D extends SolidCache.DTO, I extends SolidCache.Input>
        extends AbstractRepositoryRestController<D, I, byte[]> {

    protected CmSolidCacheRepository<D> getCmSolidCacheRepository() {
        return (CmSolidCacheRepository<D>) getCmRepository();
    }

    protected CmmDTO.Response<byte[]> getByKey(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String key = input.getCacheKey();

            return getCmSolidCacheRepository().getValueByKey(key);
        });
    }

    protected CmmDTO.Response<byte[]> getIdByKey(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String key = input.getCacheKey();

            return getCmSolidCacheRepository().getIdByKey(key);
        });
    }

    protected CmmDTO.Response<Boolean> saveValue(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            byte[] cacheId = input.getCacheId();
            String key = input.getCacheKey();
            byte[] valueByte = input.getValueBytes();
            String group = input.getCacheGroup();
            Long ttlMillis = input.getTtlMillis();

            getCmSolidCacheRepository().saveValue(cacheId, key, valueByte, ttlMillis, group);

            return Boolean.TRUE;
        });
    }

    protected CmmDTO.Response<Boolean> removeByKey(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String key = input.getCacheKey();
            getCmSolidCacheRepository().removeByKey(key);

            return Boolean.TRUE;
        });
    }

    protected CmmDTO.Response<Integer> removeOldest(CmmDTO.Request<Integer> request) {
        return executeResponse(() -> {
            Integer limit = request.getData();

            return getCmSolidCacheRepository().removeOldest(limit);
        });
    }

    protected CmmDTO.Response<Boolean> removeByGroup(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String group = input.getCacheGroup();

            getCmSolidCacheRepository().removeByGroup(group);

            return Boolean.TRUE;
        });
    }

    protected CmmDTO.Response<Integer> removeExpiresAt(CmmDTO.Request<Integer> request) {
        return executeResponse(() -> {
            Integer limit = request.getData();

            return getCmSolidCacheRepository().removeExpiresAt(limit);
        });
    }
}
