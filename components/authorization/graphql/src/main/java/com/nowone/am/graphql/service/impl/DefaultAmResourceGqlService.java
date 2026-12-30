/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.graphql.service.impl;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.graphql.service.AmResourceGqlService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultAmResourceGqlService")
public class DefaultAmResourceGqlService extends AbstractGqlService<AmResource.DTO, String>
        implements AmResourceGqlService {

    protected final AmResourceService amResourceService;

    public DefaultAmResourceGqlService(AmResourceService amResourceService) {
        super(amResourceService);

        this.amResourceService = amResourceService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public AmResource.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return amResourceService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public AmResource.DTO changeUseYn(String oid, String useYn) {
        return amResourceService.changeUseYn(oid, useYn);
    }

    @Override
    public AmResource.DTO addPermList(String oid, List<String> permList) {
        return amResourceService.addPermList(oid, permList);
    }

    @Override
    public AmResource.DTO removePerm(String oid, String permOid) {
        return amResourceService.removePerm(oid, permOid);
    }

    @Override
    public List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam) {
        return amResourceService.listPerms(oid, searchParam);
    }
}
