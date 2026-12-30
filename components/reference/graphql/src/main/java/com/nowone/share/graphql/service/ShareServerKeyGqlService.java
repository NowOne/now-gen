/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.share.cmm.dto.ShareServerKey;

/**
 * Interface
 * @Resource(name="${bean.share.serverkey.gql.service:defaultShareServerKeyGqlService}")
 */
public interface ShareServerKeyGqlService extends GqlService<ShareServerKey.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * Key을 사용가능하게 만든다.
     * @param oid
     * @return
     */
    ShareServerKey.DTO enable(String oid);

    /**
     * Key을 폐기 시키다.
     * @param oid
     * @return
     */
    ShareServerKey.DTO expire(String oid);
}
