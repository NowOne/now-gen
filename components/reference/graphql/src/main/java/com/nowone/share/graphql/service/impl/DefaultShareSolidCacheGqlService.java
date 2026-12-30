/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 18:33:33
 */

package com.nowone.share.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlService;
import com.nowone.cm.util.UuidUtil;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.graphql.service.ShareSolidCacheGqlService;
import com.nowone.share.service.ShareSolidCacheService;
import org.springframework.stereotype.Service;

@Service("defaultShareSolidCacheGqlService")
public class DefaultShareSolidCacheGqlService extends AbstractSolidCacheGqlService<ShareSolidCache.DTO>
        implements ShareSolidCacheGqlService {

    public DefaultShareSolidCacheGqlService(ShareSolidCacheService shareSolidCacheService) {
        super(shareSolidCacheService);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public ShareSolidCache.DTO edit(ShareSolidCache.DTO dto) {
        byte[] cacheId = UuidUtil.toBytes(dto.getOid());

        dto = dto.toBuilder().cacheId(cacheId).build();

        return super.edit(dto);
    }
}
