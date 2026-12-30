/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.corp.cmm.dto.CorpGroup;
import com.nowone.corp.graphql.service.CorpGroupGqlService;
import com.nowone.corp.service.CorpGroupService;
import org.springframework.stereotype.Service;

@Service("defaultCorpGroupGqlService")
public class DefaultCorpGroupGqlService extends AbstractGqlService<CorpGroup.DTO, String>
        implements CorpGroupGqlService {

    protected final CorpGroupService corpGroupService;

    public DefaultCorpGroupGqlService(CorpGroupService corpGroupService) {
        super(corpGroupService);

        this.corpGroupService = corpGroupService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public CorpGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return corpGroupService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public CorpGroup.DTO changeUseYn(String oid, String useYn) {
        return corpGroupService.changeUseYn(oid, useYn);
    }
}
