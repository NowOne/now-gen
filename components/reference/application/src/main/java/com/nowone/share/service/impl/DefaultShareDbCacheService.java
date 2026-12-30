/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.abst.AbstractSolidCacheService;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.persistence.ShareDbCacheRepository;
import com.nowone.share.service.ShareDbCacheService;
import org.springframework.stereotype.Service;

@Service("defaultShareDbCacheService")
public class DefaultShareDbCacheService extends AbstractSolidCacheService<ShareDbCache.DTO, ShareDbCacheRepository>
        implements ShareDbCacheService {

    public DefaultShareDbCacheService(IdGenerator idGenerator, ShareDbCacheRepository shareDbCacheRepository) {
        super(idGenerator, shareDbCacheRepository);
    }

    @Override
    public String removeAndGetValueByKey(String key) {
        byte[] value = repository.removeAndGetValueByKey(key);
        return value == null ? null : toString(value);
    }
}
