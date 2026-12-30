/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import java.util.List;

/**
 * CmsContentBoardGqlService
 *
 */
public interface CmsContentBoardGqlService extends GqlService<CmsContentBoard.DTO, String> {

    /** 콘텐츠를 게시판에 연결한다. 해제된 연결은 재활성화한다. */
    CmsContentBoard.DTO connect(String cntOid, String boardOid, String primaryYn);

    /**
     * 콘텐츠를 게시판에 연결하고 곧바로 live 로 전환한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param primaryYn 대표 여부 Y/N, null이면 N
     * @param operatorOid 작업자 OID
     * @return 생성 또는 재활성화된 매핑
     */
    CmsContentBoard.DTO connectAndPublish(String cntOid, String boardOid, String primaryYn, String operatorOid);

    /** 콘텐츠의 게시판 연결을 물리 삭제 없이 비활성화한다. */
    CmsContentBoard.DTO unlink(String cntOid, String boardOid);

    /** 콘텐츠의 대표 게시판을 지정하고 기존 대표를 해제한다. */
    CmsContentBoard.DTO setPrimary(String cntOid, String boardOid);

    /** 연결 한 건의 게시판 내 정렬 값을 변경한다. */
    CmsContentBoard.DTO reorder(String cntOid, String boardOid, Long sortOrder);

    /** 활성 연결만 정렬 값·입력 시각·OID 순으로 조회한다. */
    List<CmsContentBoard.DTO> listByBoard(String boardOid);

    /**
     * 게시판에 글을 작성하고 곧바로 live 로 공개한다.
     *
     * @param content 글 내용. 제목과 본문은 필수이고 요약은 선택이다
     * @param boardOid 필수 게시판
     * @param primaryYn 대표 여부 Y/N, null이면 N
     * @param operatorOid 작업자 OID
     * @return 공개된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO createPost(CmsContent.DTO content, String boardOid, String primaryYn, String operatorOid);

    /**
     * 게시판 글의 제목과 본문을 고치고 곧바로 live 로 공개한다.
     *
     * @param content 수정할 글 내용
     * @param boardOid 필수 게시판
     * @param operatorOid 작업자 OID
     * @return 수정되어 공개된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO updatePost(CmsContent.DTO content, String boardOid, String operatorOid);

    /**
     * 게시판 글을 논리 삭제한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param operatorOid 작업자 OID
     * @return 삭제 처리된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO deletePost(String cntOid, String boardOid, String operatorOid);

    // 소스 생성후 추가된 메소드  =========================================================

}
