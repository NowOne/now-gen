/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import java.util.List;

/**
 * CmsContentBoardService
 *
 */
public interface CmsContentBoardService extends CmService<CmsContentBoard.DTO, String> {

    /**
     * 활성 중복은 ALREADY_REGISTERED_VALUE로 거부하고 DISABLED 연결만 같은 행으로 복구한다.
     * 활성 게시판과 콘텐츠가 전제이며 콘텐츠를 잠그고 대표 단일성을 유지한다.
     * 정렬 입력이 없는 이 계약은 복구 시 기존 정렬 값을 보존한다.
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param primaryYn 대표 여부 Y/N, null이면 N
     * @return 생성 또는 재활성화된 매핑
     */
    CmsContentBoard.DTO connect(String cntOid, String boardOid, String primaryYn);

    /**
     * 콘텐츠를 게시판에 연결하고 곧바로 live 로 전환한다.
     *
     * <p>연결과 발행을 같은 트랜잭션에서 처리하므로, 발행이 실패하면 연결도 함께 롤백된다.
     * 이미 {@code PUBLISHED} 인 콘텐츠는 발행 단계를 건너뛰고 연결만 만든다.</p>
     *
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param primaryYn 대표 여부 Y/N, null이면 N
     * @param operatorOid 작업자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @return 생성 또는 재활성화된 매핑
     */
    CmsContentBoard.DTO connectAndPublish(String cntOid, String boardOid, String primaryYn, String operatorOid);

    /**
     * 활성 게시판과 콘텐츠를 확인하고 연결을 물리 삭제 없이 DISABLED로 전환한다.
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @return 해제된 매핑, 존재하지 않으면 DATA_NOT_FOUND
     */
    CmsContentBoard.DTO unlink(String cntOid, String boardOid);

    /**
     * 활성 매핑을 전제로 콘텐츠를 잠그고 기존 대표를 N으로 해제한 뒤 대상을 Y로 지정한다.
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @return 지정된 대표 매핑
     */
    CmsContentBoard.DTO setPrimary(String cntOid, String boardOid);

    /**
     * 게시판과 콘텐츠 및 기존 매핑을 전제로 단건 정렬 값을 변경한다.
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param sortOrder 필수 음수가 아닌 정렬 값
     * @return 정렬 값이 변경된 매핑
     */
    CmsContentBoard.DTO reorder(String cntOid, String boardOid, Long sortOrder);

    /**
     * 활성 게시판을 전제로 ENABLED 매핑만 정렬 값·등록 시각·OID 순으로 읽는다.
     * 변경 및 이벤트 발행 부수효과는 없다.
     * @param boardOid 필수 게시판
     * @return 결정적으로 정렬된 활성 매핑 목록
     */
    List<CmsContentBoard.DTO> listByBoard(String boardOid);

    /**
     * 게시판에 글을 작성하고 곧바로 live 로 공개한다.
     *
     * <p>연결이 아니라 실제 게시판 내용(콘텐츠 + 리비전)을 새로 만든다. 작성과 공개와 연결을 같은
     * 트랜잭션에서 처리하므로 하나라도 실패하면 전부 되돌아간다. {@code cntType} 과
     * {@code bodyFormat} 은 서버가 고정하고, 사용자가 요약을 입력하지 않으면 본문 앞부분에서
     * 서버가 요약을 만든다.</p>
     *
     * @param content 글 내용. 제목과 본문은 필수이고 요약은 선택이다
     * @param boardOid 필수 게시판
     * @param primaryYn 대표 여부 Y/N, null이면 N
     * @param operatorOid 작업자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @return 공개된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO createPost(CmsContent.DTO content, String boardOid, String primaryYn, String operatorOid);

    /**
     * 게시판 글의 제목과 본문을 고치고 곧바로 live 로 공개한다.
     *
     * <p>새 리비전을 만들어 발행하므로 이전 리비전은 남는다. 사용자가 고칠 수 있는 값은 제목과
     * 본문이며, 요약은 사용자 입력을 우선하고 입력이 없으면 본문 앞부분에서 서버가 만든다.
     * 그 밖의 값(본문 포맷·유형·SEO 등)은 서버가 이전 라이브 리비전 값을 유지한다.</p>
     *
     * @param content 수정할 글 내용. 제목과 본문은 필수이고 요약은 선택이다
     * @param boardOid 필수 게시판
     * @param operatorOid 작업자 OID
     * @return 수정되어 공개된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO updatePost(CmsContent.DTO content, String boardOid, String operatorOid);

    /**
     * 게시판 글을 논리 삭제한다.
     *
     * <p>물리 삭제하지 않고 콘텐츠의 행 상태를 전환하고, 해당 게시판의 연결을 비활성화한다.
     * 다른 게시판에 연결된 매핑은 유지한다.</p>
     *
     * @param cntOid 필수 콘텐츠
     * @param boardOid 필수 게시판
     * @param operatorOid 작업자 OID
     * @return 삭제 처리된 글과 게시판의 매핑
     */
    CmsContentBoard.DTO deletePost(String cntOid, String boardOid, String operatorOid);
}
