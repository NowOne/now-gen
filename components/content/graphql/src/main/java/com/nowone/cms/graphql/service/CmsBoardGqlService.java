/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsBoard;
import java.util.List;

/**
 * CmsBoardGqlService
 *
 */
public interface CmsBoardGqlService extends GqlService<CmsBoard.DTO, String> {

    /** 게시판을 비활성화한다. 자손 상태도 함께 변경한다. */
    CmsBoard.DTO disable(String oid);

    /** 게시판을 활성화한다. */
    CmsBoard.DTO enable(String oid);

    /** 활성 게시판을 기본 게시판으로 지정한다. */
    CmsBoard.DTO setDefault(String oid);

    /** 게시판의 부모를 변경하고 자손 경로를 갱신한다. */
    CmsBoard.DTO move(String oid, String parentOid);

    /** 직계 자식을 조회한다. parentOid가 null이면 루트 목록이다. */
    List<CmsBoard.DTO> listByParent(String parentOid);

    /** 회사 트리를 DFS 전위 순회의 평탄화 목록으로 반환한다. rootOid 생략 시 전체 루트부터 조회한다. */
    List<CmsBoard.DTO> listTree(String rootOid);

    /** 기존 SDL 호환용 부모 이동이다. 범위 밖 형제 순서 인자 preOid는 무시한다. */
    CmsBoard.DTO changeParentOrder(String oid, String parentOid, String preOid);

    /** 기존 SDL 호환용 상태 변경이다. Y는 활성화, N은 비활성화이며 비활성화는 자손도 함께 변경한다. */
    CmsBoard.DTO changeUseYn(String oid, String useYn);

    // 소스 생성후 추가된 메소드  =========================================================

}
