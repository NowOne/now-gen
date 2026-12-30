/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmTreeService;
import com.nowone.cms.cmm.dto.CmsTaxon;
import java.util.List;

/**
 * CmsTaxonService
 *
 */
public interface CmsTaxonService extends CmTreeService<CmsTaxon.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 직계 자식을 조회한다. 저장 부수효과는 없다.
     *
     * @param parentOid 부모 분류 OID. null/공백이면 루트
     * @return 형제 순서·OID 순 분류 목록
     */
    List<CmsTaxon.DTO> listByParent(String parentOid);

    /**
     * 분류 트리를 DFS 전위 순회로 평탄화해 반환한다. 저장 부수효과는 없다.
     *
     * @param rootOid 루트 분류 OID. null/공백이면 전체 루트부터 조회
     * @return 루트 자신을 포함하는 평탄화 목록. 형제는 정렬 값·OID 순
     */
    List<CmsTaxon.DTO> listTree(String rootOid);
}
