/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.graphql.service;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.am.resource.gql.service:defaultAmResourceGqlService}")
 */
public interface AmResourceGqlService extends GqlService<AmResource.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================
    /**
     * 부모 변경이나 순서 변경
     * @param oid
     * @param parentOid
     * @param preOid
     * @return
     */
    AmResource.DTO changeParentOrder(String oid, String parentOid, String preOid);

    /**
     * 사용여부를 변경한다 ( useYn = 'N' 자식도 모두 'N'으로 변경 )
     * (useYn= 'Y'로 변경시 부모에 'N' 있으면 변경 안됨)
     * @param oid
     * @param useYn
     * @return
     */
    AmResource.DTO changeUseYn(String oid, String useYn);

    /**
     * 퍼미션 추가
     * @param oid
     * @param permList
     * @return
     */
    AmResource.DTO addPermList(String oid, List<String> permList);

    /**
     * 퍼미션 삭제
     * @param oid
     * @param permOid
     * @return
     */
    AmResource.DTO removePerm(String oid, String permOid);

    /**
     * 퍼미션 목록
     * @param oid
     * @param searchParam
     * @return
     */
    List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam);
}
