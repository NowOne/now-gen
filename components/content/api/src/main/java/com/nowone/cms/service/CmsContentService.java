/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentRepository;
import java.util.List;

/**
 * CmsContentService
 *
 */
public interface CmsContentService extends CmService<CmsContent.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /** 관리자 검색 조건에 맞는 글 한 페이지와 연결된 게시판을 읽는다. */
    CmsContentRepository.ListPage posts(String title, String board, String view, String kind, int offset, int size);

    /**
     * 콘텐츠를 조회한다.
     *
     * <p>테넌트 격리는 Schema-per-Tenant 으로 처리하므로, 이 검사는 소유권 정합성 확인이다.</p>
     *
     * <p>단건 조회는 작업중 리비전의 본문·SEO 를 채워서 돌려준다. 목록 조회는 채우지 않는다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    CmsContent.DTO getContent(String oid);

    /**
     * 서비스중 리비전의 본문이 담긴 콘텐츠를 조회한다.
     *
     * <p>공개 렌더링 경로다. 관리자 편집 화면은 작업중 리비전을, 공개 사이트는 서비스중 리비전을
     * 본다. 단일 DTO 에 두 포인터를 섞지 않는다.</p>
     *
     * <p>미발행·중단·삭제된 콘텐츠는 메타도 반환하지 않는다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    CmsContent.DTO getLiveContent(String oid);

    /**
     * 콘텐츠와 최초 리비전을 하나의 트랜잭션으로 저장한다.
     *
     * <p>{@code now_cms_cnt_rev} 의 {@code cnt_body} · {@code version_no} · {@code cnt_title} 가
     * 모두 NOT NULL 이므로 <strong>리비전 없는 콘텐츠는 존재하지 않는다.</strong> 따라서 이 저장
     * 경로는 항상 새 리비전 1건을 만들고 작업중 리비전 포인터({@code draft_rev_oid})를 이동시킨다.
     * 서비스중 리비전 포인터({@code live_rev_oid})는 변경하지 않는다.</p>
     *
     * <p>저장에 실패하면 리비전과 포인터 변경이 함께 롤백된다. 버전 번호도 소비되지 않는다.</p>
     *
     * @param dto 저장할 콘텐츠. 콘텐츠 OID는 없어야 한다
     * @return 저장된 콘텐츠
     */
    @Override
    CmsContent.DTO add(CmsContent.DTO dto);

    /**
     * 콘텐츠와 새 리비전을 하나의 트랜잭션으로 저장한다.
     *
     * <p>기존 리비전을 덮어쓰지 않고 다음 버전의 리비전을 만든다. 작업중 리비전 포인터가 새
     * 리비전으로 이동하며, 서비스중 리비전 포인터는 변경하지 않는다.</p>
     *
     * <p>{@code draftRevOid} 는 편집 시작 시점의 작업중 리비전 식별자로서 동시 수정 충돌
     * 검사에만 사용된다. 저장 결과는 서버가 결정한다.</p>
     *
     * @param dto 수정할 콘텐츠. 콘텐츠 OID가 있어야 한다
     * @return 저장된 콘텐츠
     */
    @Override
    CmsContent.DTO edit(CmsContent.DTO dto);

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    List<CmsContentRevision.DTO> listRevisions(String cntOid);

    /**
     * 서비스중 리비전 포인터와 게시 상태를 원자적으로 전환한다.
     *
     * <p>발행 전환 전용 operation 이다. 호출자의 트랜잭션에 참여하므로, 발행 이벤트 상태 갱신과
     * 같은 트랜잭션 경계에서 호출할 수 있다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param liveRevOid 서비스중으로 전환할 리비전 OID
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO publishRevision(String oid, String liveRevOid);

    /**
     * 관리자 즉시 발행.
     *
     * <p>리뷰 게이트(자기리뷰 금지)를 우회해 {@code DRAFT → REVIEW → PUBLISHED} 로 전이시킨다.
     * {@code DRAFT → PUBLISHED} 는 허용 전이가 아니므로 두 단계로 나눠 수행한다.
     * 상태 전이 규칙·발행 전환 전용 operation·리뷰 이력은 그대로 사용한다.</p>
     *
     * <p>이미 {@code PUBLISHED} 인 콘텐츠는 발행 단계가 필요 없으므로 그대로 반환한다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param operatorOid 작업자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO publishImmediately(String oid, String operatorOid);

    /** 화면에서 확인한 작업본에 한해 게시판 글을 즉시 게시한다. */
    CmsContent.DTO publishImmediately(String oid, String operatorOid, String expectedRevOid);

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * <p>{@code DRAFT → REVIEW} 전이만 수행한다. 작업중 리비전 포인터와 서비스중 리비전 포인터는
     * 바뀌지 않는다. 상태 변경과 리뷰 이력 insert 는 하나의 트랜잭션 경계에서 처리한다.</p>
     *
     * <p>콘텐츠 행을 비관적 잠금으로 읽고 상태를 재검사하므로, 동시에 여러 번 제출해도 이력은
     * 하나만 남는다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO submitReview(String oid, String reviewerOid);

    /** 현재 사용자의 심사 가능 여부와 결재 대상을 반환한다. */
    CmsReviewFlow.Access reviewAccess(CmsContent.DTO content);

    /**
     * 리뷰를 승인한다.
     *
     * <p>{@code REVIEW → PUBLISHED} 전이만 수행한다. 서비스중 리비전 포인터는 작업중 리비전 포인터로
     * 옮겨진다. 이 전이는 발행 전환 전용 operation 을 재사용하므로 게시 상태와 서비스중 포인터가
     * 함께 바뀐다.</p>
     *
     * <p>작성자가 자기 콘텐츠를 승인하는 것은 금지된다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @param feedback 승인 메모. 선택 사항
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO approveReview(String oid, String reviewerOid, String feedback);

    /** 확인한 결재 대상에 한해 승인한다. */
    CmsContent.DTO approveReview(String oid, String reviewerOid, String feedback, CmsContent.ReviewTarget target);

    /**
     * 리뷰를 반려한다.
     *
     * <p>{@code REVIEW → DRAFT} 전이만 수행한다. 작업중 리비전 포인터와 서비스중 리비전 포인터는
     * 바뀌지 않는다. 반려 사유는 필수다.</p>
     *
     * <p>작성자가 자기 콘텐츠를 반려하는 것은 금지된다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 호출자가 로그인 사용자 OID 를 넘긴다
     * @param feedback 반려 사유. 필수
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO rejectReview(String oid, String reviewerOid, String feedback);

    /** 확인한 결재 대상에 한해 반려한다. */
    CmsContent.DTO rejectReview(String oid, String reviewerOid, String feedback, CmsContent.ReviewTarget target);

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    List<CmsContentReview.DTO> listReviews(String cntOid);

    /** 화면에서 본 작업본과 수정 시각이 유지된 경우에만 게시와 예약을 중단하고 휴지통에 넣는다. */
    CmsContent.DTO trash(String oid, String draftRevOid, Long updateTime, String operatorOid);

    /** 삭제 시점 이후 변경되지 않은 항목을 공개 포인터 없는 초안으로 되돌린다. */
    CmsContent.DTO recover(String oid, String draftRevOid, Long updateTime, String operatorOid);

    /** 지정한 과거 버전을 새 초안으로 복원한다. 기존 공개본은 재승인 전까지 유지한다. */
    CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid);
}
