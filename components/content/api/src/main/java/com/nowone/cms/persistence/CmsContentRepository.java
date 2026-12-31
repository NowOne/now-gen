/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsContent;
import java.util.List;
import java.util.Map;

/**
 * CmsContentRepository
 *
 */
public interface CmsContentRepository extends CmRepository<CmsContent.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    record StaffRow(String oid, String title, String owner, Long time, String revision, String body) {}

    record StaffPage(List<StaffRow> rows, long total) {}

    /** 한 사내 게시판에만 연결된 게시본의 제목을 검색한다. 본문은 조회하지 않는다. */
    StaffPage staffPosts(String board, String title, int offset, int size);

    /** 사내 게시판과 글이 일치하면 현재 게시본을 반환한다. */
    StaffRow staffPost(String board, String oid);

    record ListPage(List<CmsContent.DTO> rows, long total, Map<String, List<String>> boards) {}

    /** 관리자 글 검색 조건을 페이지 제한 전에 적용하고 해당 페이지의 게시판 이름을 함께 읽는다. */
    ListPage posts(String title, String board, String view, String kind, int offset, int size);

    /** 잠긴 삭제 행의 삭제 표시와 공개 포인터를 비우고 초안으로 되돌린다. */
    CmsContent.DTO recoverDraft(String oid, String operatorOid);

    /** 복구할 글의 대표 경로가 비활성 상태이거나 같은 언어에 중복되었는지 확인한다. */
    boolean recoveryRouteConflict(String oid);

    /** 잠긴 콘텐츠의 공개 포인터를 비우고 작업본과 이력을 유지한다. */
    CmsContent.DTO withdraw(String oid);

    /**
     * 콘텐츠를 행 잠금으로 조회한다.
     *
     * <p>동일 콘텐츠에 대한 동시 저장을 직렬화할 때 사용한다. 리비전 버전 할당과 작업중 리비전
     * 포인터 이동은 이 잠금을 획득한 상태에서 수행해야 한다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 잠금된 콘텐츠. 없으면 null
     */
    CmsContent.DTO getForUpdate(String oid);

    /**
     * 작업중 리비전 포인터를 이동시킨다.
     *
     * <p>서비스중 리비전 포인터와 콘텐츠 상태는 변경하지 않는다. 일반 저장은 이 operation 으로만
     * 작업중 리비전 포인터를 움직인다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param draftRevOid 이동시킬 작업중 리비전 OID
     * @return 갱신된 콘텐츠. 대상이 없으면 null
     */
    CmsContent.DTO updateDraftRevision(String oid, String draftRevOid);

    /**
     * 서비스중 리비전 포인터와 게시 상태를 함께 전환한다.
     *
     * <p>두 값은 같은 트랜잭션 경계에서 갱신된다. 발행 전환 전용 operation 에서만 호출한다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param liveRevOid 서비스중으로 전환할 리비전 OID
     * @return 갱신된 콘텐츠. 대상이 없으면 null
     */
    CmsContent.DTO publishLiveRevision(String oid, String liveRevOid);
}
