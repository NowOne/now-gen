/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.graphql.service.CmsContentBoardGqlService;
import com.nowone.cms.service.CmsContentBoardService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentBoardGqlService")
public class DefaultCmsContentBoardGqlService extends AbstractGqlService<CmsContentBoard.DTO, String>
        implements CmsContentBoardGqlService {

    private final CmsContentBoardService cmsContentBoardService;

    public DefaultCmsContentBoardGqlService(CmsContentBoardService cmsContentBoardService) {
        super(cmsContentBoardService);
        this.cmsContentBoardService = cmsContentBoardService;
    }

    /** 연결을 위임하며 도메인 예외를 그대로 전달한다. */
    @Override
    public CmsContentBoard.DTO connect(String cntOid, String boardOid, String primaryYn) {
        return cmsContentBoardService.connect(cntOid, boardOid, primaryYn);
    }

    /** 연결과 즉시 발행을 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO connectAndPublish(String cntOid, String boardOid, String primaryYn, String operatorOid) {
        return cmsContentBoardService.connectAndPublish(cntOid, boardOid, primaryYn, operatorOid);
    }

    /** 연결 해제를 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO unlink(String cntOid, String boardOid) {
        return cmsContentBoardService.unlink(cntOid, boardOid);
    }

    /** 대표 게시판 지정을 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO setPrimary(String cntOid, String boardOid) {
        return cmsContentBoardService.setPrimary(cntOid, boardOid);
    }

    /** 단건 정렬 변경을 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO reorder(String cntOid, String boardOid, Long sortOrder) {
        return cmsContentBoardService.reorder(cntOid, boardOid, sortOrder);
    }

    /** 게시판별 활성 연결 조회를 위임한다. */
    @Override
    public List<CmsContentBoard.DTO> listByBoard(String boardOid) {
        return cmsContentBoardService.listByBoard(boardOid);
    }

    /** 글 작성과 즉시 공개를 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO createPost(
            CmsContent.DTO content, String boardOid, String primaryYn, String operatorOid) {
        return cmsContentBoardService.createPost(content, boardOid, primaryYn, operatorOid);
    }

    /** 글 수정과 즉시 공개를 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO updatePost(CmsContent.DTO content, String boardOid, String operatorOid) {
        return cmsContentBoardService.updatePost(content, boardOid, operatorOid);
    }

    /** 글 논리 삭제를 업무 서비스에 위임한다. */
    @Override
    public CmsContentBoard.DTO deletePost(String cntOid, String boardOid, String operatorOid) {
        return cmsContentBoardService.deletePost(cntOid, boardOid, operatorOid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
