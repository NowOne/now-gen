/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.graphql.service.CmsTaxonGqlService;
import com.nowone.cms.service.CmsTaxonService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsTaxonGqlService")
public class DefaultCmsTaxonGqlService extends AbstractGqlService<CmsTaxon.DTO, String> implements CmsTaxonGqlService {

    protected final CmsTaxonService cmsTaxonService;

    public DefaultCmsTaxonGqlService(CmsTaxonService cmsTaxonService) {
        super(cmsTaxonService);

        this.cmsTaxonService = cmsTaxonService;
    }

    @Override
    public CmsTaxon.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return cmsTaxonService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public CmsTaxon.DTO changeUseYn(String oid, String useYn) {
        return cmsTaxonService.changeUseYn(oid, useYn);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 직계 자식 분류 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsTaxon.DTO> listByParent(String parentOid) {
        return cmsTaxonService.listByParent(parentOid);
    }

    /** 분류 트리 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsTaxon.DTO> listTree(String rootOid) {
        return cmsTaxonService.listTree(rootOid);
    }
}
