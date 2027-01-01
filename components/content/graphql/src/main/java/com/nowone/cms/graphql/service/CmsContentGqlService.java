/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import java.util.List;

/**
 * CmsContentGqlService
 *
 */
public interface CmsContentGqlService extends GqlService<CmsContent.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    record Post(
            String oid,
            String cntTitle,
            String cntType,
            String authorName,
            String draftRevOid,
            Long updateTime,
            List<String> boardNames,
            CmsContentGqlService.Publication publication) {}

    record Page(
            List<Post> list,
            long totalCount,
            boolean canAdd,
            boolean canEdit,
            boolean canGet,
            boolean canRemove,
            boolean canReadTrash,
            boolean canRecover,
            boolean canPublish,
            boolean canReadBoards,
            List<String> histories) {}

    record Version(
            String oid,
            String cntOid,
            String itemStatus,
            Integer versionNo,
            String cntTitle,
            String cntSummary,
            String cntBody,
            String bodyFormat,
            String ogImageMediaOid,
            String changeNote,
            Long insertTime,
            String insertUser,
            String authorName,
            String attachmentOid,
            List<String> imageOids) {}

    /** 글 편집기에서 비교할 버전별 작성자와 미디어 참조를 함께 조회한다. */
    List<Version> history(String oid, String user);

    /** 목록에서 확인한 작업본과 수정 시각이 일치할 때만 휴지통으로 이동한다. */
    CmsContent.DTO trash(String oid, String draftRevOid, Long updateTime, String user);

    /** 휴지통의 글을 비공개 작업본으로 되돌린다. */
    CmsContent.DTO recover(String oid, String draftRevOid, Long updateTime, String user);

    /** 글 한 페이지에 작성자 이름과 현재 사용자에게 허용된 관리 동작을 결합한다. */
    Page posts(String title, String board, String view, String kind, int page, int size, String user);

    /** 내부 예외와 감사 정보를 제외하고 운영자의 조치에 필요한 예약 정보만 전달한다. */
    record PublicationEvent(
            String oid, String revOid, String pubStatus, Long scheduledTime, String errorCode, String errorMessage) {}

    record Publication(
            String cntType,
            String cntStatus,
            String cntTitle,
            String draftRevOid,
            Integer draftVersion,
            String liveRevOid,
            Integer liveVersion,
            Integer eventVersion,
            PublicationEvent event,
            boolean scheduleEnabled,
            boolean canManage,
            boolean canPublish,
            boolean canSubmit,
            boolean canReview,
            CmsContent.ReviewTarget reviewTarget,
            boolean canCancel,
            boolean canRetry,
            boolean canStop) {}

    /** 관리자에게 현재 버전과 예약, 권한별 조작 가능 여부를 제공한다. */
    Publication publication(String cntOid, String operatorOid);

    /** 화면에서 확인한 현재 게시판 작업본을 즉시 게시한다. */
    CmsContent.DTO publishImmediately(String oid, String operatorOid, String draftRevOid);

    /** 확인한 버전의 공개만 중단하고 작업본과 이력은 보존한다. */
    CmsContent.DTO stopPublication(String oid, String liveRevOid);

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    List<CmsContentRevision.DTO> listRevisions(String cntOid);

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    List<CmsContentReview.DTO> listReviews(String cntOid);

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO submitReview(String cntOid, String reviewerOid);

    /**
     * 리뷰를 승인한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @param feedback 승인 메모
     * @param target 화면에서 확인한 공통 결재 대상
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO approveReview(String cntOid, String reviewerOid, String feedback, CmsContent.ReviewTarget target);

    /**
     * 리뷰를 반려한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @param feedback 반려 사유
     * @param target 화면에서 확인한 공통 결재 대상
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO rejectReview(String cntOid, String reviewerOid, String feedback, CmsContent.ReviewTarget target);

    /**
     * Taxon과 연결된 컨텐츠 목록 및 페이지 정보
     *
     * @param searchParam
     * @return 컨텐츠 페이지 정보
     */
    PageResult<CmsContent.DTO> listWithPageByTaxon(SearchParam searchParam);

    /** 지정한 과거 버전을 새 초안으로 복원한다. 기존 공개본은 재승인 전까지 유지한다. */
    CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid);
}
