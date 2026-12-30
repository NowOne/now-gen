/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-02-15 07:56:21
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractSolidCacheService;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.persistence.ShareSolidCacheRepository;
import com.nowone.share.service.ShareSolidCacheService;
import org.springframework.stereotype.Service;

@Service("defaultShareSolidCacheService")
public class DefaultShareSolidCacheService
        extends AbstractSolidCacheService<ShareSolidCache.DTO, ShareSolidCacheRepository>
        implements ShareSolidCacheService {

    protected final EventPublisher eventPublisher;

    public DefaultShareSolidCacheService(
            IdGenerator idGenerator,
            ShareSolidCacheRepository shareSolidCacheRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, shareSolidCacheRepository);

        this.eventPublisher = eventPublisher;
    }
}
