/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmTreeService;
import com.nowone.cms.cmm.dto.CmsBoard;
import java.util.List;

/**
 * CmsBoardService
 *
 */
public interface CmsBoardService extends CmTreeService<CmsBoard.DTO, String> {

    /**
     * 게시판과 모든 자손을 비활성화하고 기본 지정을 해제한다.
     * 내부적으로 {@code changeUseYn(oid, "N")} 에 위임한다.
     * @param oid 존재하는 게시판
     * @return 변경된 게시판
     */
    CmsBoard.DTO disable(String oid);

    /**
     * 모든 부모가 활성일 때 게시판을 활성화한다. 자손은 자동 활성화하지 않는다.
     * 내부적으로 {@code changeUseYn(oid, "Y")} 에 위임한다.
     * @param oid 존재하는 게시판
     * @return 변경된 게시판
     */
    CmsBoard.DTO enable(String oid);

    /**
     * 활성 게시판을 기본으로 지정하며 기존 기본 지정을 해제한다.
     * @param oid 존재하는 활성 게시판
     * @return 자기 조정 후 대상 게시판
     */
    CmsBoard.DTO setDefault(String oid);

    /**
     * 게시판과 자손의 경로·깊이를 원자적으로 변경하며 대상 정렬 값은 유지한다.
     * 내부적으로 {@code changeParentOrder} 에 위임한다.
     * @param oid 존재하는 게시판
     * @param parentOid 활성 부모, null/공백이면 루트
     * @return 이동된 게시판
     */
    CmsBoard.DTO move(String oid, String parentOid);

    /**
     * 직계 자식을 조회한다. 저장 부수효과는 없다.
     * @param parentOid 부모, null/공백이면 루트
     * @return 정렬 값·OID 순 게시판 목록
     */
    List<CmsBoard.DTO> listByParent(String parentOid);

    /**
     * 게시판 트리를 DFS 전위 순회한다. 저장 부수효과는 없다.
     * @param rootOid 루트, null/공백이면 전체 루트부터 조회
     * @return 루트 자신을 포함하는 평탄화 목록, 형제는 정렬 값·OID 순
     */
    List<CmsBoard.DTO> listTree(String rootOid);
}
