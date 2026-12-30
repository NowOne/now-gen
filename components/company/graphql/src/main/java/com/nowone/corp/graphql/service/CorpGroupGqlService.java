/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.corp.cmm.dto.CorpGroup;

/**
 * Interface
 * @Resource(name="${bean.corp.group.gql.service:defaultCorpGroupGqlService}")
 */
public interface CorpGroupGqlService extends GqlService<CorpGroup.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 부모 변경이나 순서 변경
     * @param oid
     * @param parentOid
     * @param preOid
     * @return
     */
    CorpGroup.DTO changeParentOrder(String oid, String parentOid, String preOid);

    /**
     * 사용여부를 변경한다 ( useYn = 'N' 자식도 모두 'N'으로 변경 )
     * (useYn= 'Y'로 변경시 부모에 'N' 있으면 변경 안됨)
     * @param oid
     * @param useYn
     * @return
     */
    CorpGroup.DTO changeUseYn(String oid, String useYn);
}
