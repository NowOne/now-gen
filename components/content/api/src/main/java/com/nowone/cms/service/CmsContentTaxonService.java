/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.service;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import java.util.List;

/**
 * CmsContentTaxonService
 *
 */
public interface CmsContentTaxonService extends CmService<CmsContentTaxon.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 새 콘텐츠와 분류 연결을 하나의 트랜잭션으로 만든다.
     *
     * <p>콘텐츠를 먼저 저장해 콘텐츠 OID 와 최초 리비전 OID 를 얻고, 그 값으로 분류 연결을 만든다.
     * 연결 저장이 실패하면 콘텐츠 저장도 함께 롤백된다.</p>
     *
     * @param contentCommand 저장할 콘텐츠. 회사·소유자 등 서버 소유 값은 이미 채워져 있어야 한다
     * @param taxonOid 필수 분류
     * @param sortOrder 정렬 값. 음수가 아니어야 하며 null이면 0
     * @return 생성된 분류 연결
     */
    CmsContentTaxon.DTO addWithContent(CmsContent.DTO contentCommand, String taxonOid, Long sortOrder);

    /**
     * 활성 중복은 ALREADY_REGISTERED_VALUE로 거부하고 DISABLED 연결만 같은 행으로 복구한다.
     * 리비전은 해당 콘텐츠의 실제 리비전이어야 하며 활성 분류만 대상으로 한다.
     * 정렬 입력이 없는 연결은 기존 정렬 값을 보존한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @param taxonOid 필수 분류
     * @param sortOrder 정렬 값. 음수가 아니어야 하며 null이면 기존 값 유지
     * @return 생성 또는 재활성화된 매핑
     */
    CmsContentTaxon.DTO connect(String cntOid, String revOid, String taxonOid, Long sortOrder);

    /**
     * 활성 리비전과 분류를 확인하고 연결을 물리 삭제 없이 DISABLED로 전환한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @param taxonOid 필수 분류
     * @return 해제된 매핑, 존재하지 않으면 DATA_NOT_FOUND
     */
    CmsContentTaxon.DTO unlink(String cntOid, String revOid, String taxonOid);

    /**
     * 활성 매핑을 전제로 단건 정렬 값을 변경한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @param taxonOid 필수 분류
     * @param sortOrder 필수 음수가 아닌 정렬 값
     * @return 정렬 값이 변경된 매핑
     */
    CmsContentTaxon.DTO reorder(String cntOid, String revOid, String taxonOid, Long sortOrder);

    /**
     * 활성 분류를 전제로 ENABLED 매핑만 정렬 값·등록 시각·OID 순으로 읽는다.
     * 변경 및 이벤트 발행 부수효과는 없다.
     *
     * @param taxonOid 필수 분류
     * @return 결정적으로 정렬된 활성 매핑 목록
     */
    List<CmsContentTaxon.DTO> listByTaxon(String taxonOid);

    /** 조회는 이벤트를 발행하지 않고 DB에서 활성 조건 및 결정적 정렬을 적용한다. */
    /**
     * 활성 분류를 전제로 ENABLED 매핑만 정렬 값·등록 시각·OID 순으로 읽는다.
     * 결과는 msContent.DTO 정보
     * @param searchParam
     * @return
     */
    PageResult<CmsContent.DTO> listContentByTaxon(SearchParam searchParam);
}
