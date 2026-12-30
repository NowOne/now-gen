/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import java.util.List;

/**
 * CmsContentTaxonGqlService
 *
 */
public interface CmsContentTaxonGqlService extends GqlService<CmsContentTaxon.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 활성 중복은 ALREADY_REGISTERED_VALUE로 거부하고 DISABLED 연결만 같은 행으로 복구한다.
     * 리비전은 해당 콘텐츠의 실제 리비전이어야 한다.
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
     *
     * @param taxonOid 필수 분류
     * @return 결정적으로 정렬된 활성 매핑 목록
     */
    List<CmsContentTaxon.DTO> listByTaxon(String taxonOid);
}
