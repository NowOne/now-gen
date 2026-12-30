/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.graphql.service.CmsBoardGqlService;
import com.nowone.cms.service.CmsBoardService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsBoardGqlService")
public class DefaultCmsBoardGqlService extends AbstractGqlService<CmsBoard.DTO, String> implements CmsBoardGqlService {

    protected final CmsBoardService cmsBoardService;

    public DefaultCmsBoardGqlService(CmsBoardService cmsBoardService) {
        super(cmsBoardService);

        this.cmsBoardService = cmsBoardService;
    }

    /** 부모 이동을 업무 서비스에 위임한다. preOid 는 게시판 계약상 무시된다. */
    @Override
    public CmsBoard.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return cmsBoardService.changeParentOrder(oid, parentOid, preOid);
    }

    /** 상태 변경을 업무 서비스에 위임한다. 잘못된 값은 업무 서비스가 거부한다. */
    @Override
    public CmsBoard.DTO changeUseYn(String oid, String useYn) {
        return cmsBoardService.changeUseYn(oid, useYn);
    }

    /** 비활성화를 위임하며 도메인 예외를 보존한다. */
    @Override
    public CmsBoard.DTO disable(String oid) {
        return cmsBoardService.disable(oid);
    }

    /** 활성화를 업무 서비스에 위임한다. */
    @Override
    public CmsBoard.DTO enable(String oid) {
        return cmsBoardService.enable(oid);
    }

    /** 기본 게시판 지정을 업무 서비스에 위임한다. */
    @Override
    public CmsBoard.DTO setDefault(String oid) {
        return cmsBoardService.setDefault(oid);
    }

    /** 부모 이동을 업무 서비스에 위임한다. */
    @Override
    public CmsBoard.DTO move(String oid, String parentOid) {
        return cmsBoardService.move(oid, parentOid);
    }

    /** 직계 자식 조회를 위임한다. */
    @Override
    public List<CmsBoard.DTO> listByParent(String parentOid) {
        return cmsBoardService.listByParent(parentOid);
    }

    /** 회사 트리의 DFS 평탄화 조회를 위임한다. */
    @Override
    public List<CmsBoard.DTO> listTree(String rootOid) {
        return cmsBoardService.listTree(rootOid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
