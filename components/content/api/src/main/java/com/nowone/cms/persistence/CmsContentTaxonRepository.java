/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsContentTaxon;

/**
 * CmsContentTaxonRepository
 *
 */
public interface CmsContentTaxonRepository extends CmRepository<CmsContentTaxon.DTO, String> {

    /**
     * 특정 콘텐츠의 활성 매핑이 가리키는 리비전을 일괄 갱신한다.
     *
     * <p>콘텐츠가 수정되어 작업중 리비전이 이동하면 매핑의 {@code rev_oid} 도 같은
     * 트랜잭션에서 옮겨야 관리자 화면의 분류별 목록이 지금 수정하는 리비전을 보여준다.</p>
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 새 작업중 리비전 OID
     * @param updateTime 갱신 시각
     * @return 갱신된 행 수
     */
    int updateRevOidByCntOid(String cntOid, String revOid, Long updateTime);
}
