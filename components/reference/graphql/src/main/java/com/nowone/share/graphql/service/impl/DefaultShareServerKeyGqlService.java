/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.graphql.service.ShareServerKeyGqlService;
import com.nowone.share.service.ShareServerKeyService;
import org.springframework.stereotype.Service;

@Service("defaultShareServerKeyGqlService")
public class DefaultShareServerKeyGqlService extends AbstractGqlService<ShareServerKey.DTO, String>
        implements ShareServerKeyGqlService {

    protected final ShareServerKeyService shareServerKeyService;

    public DefaultShareServerKeyGqlService(ShareServerKeyService shareServerKeyService) {
        super(shareServerKeyService);

        this.shareServerKeyService = shareServerKeyService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public ShareServerKey.DTO enable(String oid) {
        return shareServerKeyService.enable(oid, null);
    }

    @Override
    public ShareServerKey.DTO expire(String oid) {
        return shareServerKeyService.expire(oid, null);
    }
}
