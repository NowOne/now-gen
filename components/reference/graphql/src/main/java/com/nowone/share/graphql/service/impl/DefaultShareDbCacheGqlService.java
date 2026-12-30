/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlService;
import com.nowone.cm.util.UuidUtil;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.graphql.service.ShareDbCacheGqlService;
import com.nowone.share.service.ShareDbCacheService;
import org.springframework.stereotype.Service;

@Service("defaultShareDbCacheGqlService")
public class DefaultShareDbCacheGqlService extends AbstractSolidCacheGqlService<ShareDbCache.DTO>
        implements ShareDbCacheGqlService {

    public DefaultShareDbCacheGqlService(ShareDbCacheService shareDbCacheService) {
        super(shareDbCacheService);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public ShareDbCache.DTO edit(ShareDbCache.DTO dto) {
        byte[] cacheId = UuidUtil.toBytes(dto.getOid());

        dto = dto.toBuilder().cacheId(cacheId).build();

        return super.edit(dto);
    }
}
