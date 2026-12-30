/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import java.util.List;

/**
 * CmsContentMediaRefGqlService
 *
 * <p>미디어 참조의 도메인 조작 계약이다. 생성된 범용 CRUD 와 나란히 도메인 조작을
 * 노출한다. ({@code components/content/GLOSSARY.md} §9.2)</p>
 */
public interface CmsContentMediaRefGqlService extends GqlService<CmsContentMediaRef.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 미디어 참조를 연결한다. 중복 조합은 거부하고 비활성 참조만 같은 행으로 복구한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전. 해당 콘텐츠의 실제 리비전이어야 한다
     * @param fieldKey 필수 필드 키. 본문 내 미디어 위치
     * @param mediaOid 필수 미디어 OID
     * @param sortOrder 정렬 값. 음수가 아니어야 하며 null이면 0 을 사용한다
     * @return 생성 또는 재활성화된 참조
     */
    CmsContentMediaRef.DTO connect(String cntOid, String revOid, String fieldKey, String mediaOid, Long sortOrder);

    /**
     * 활성 참조를 물리 삭제 없이 {@code item_status=DISABLED} 로 전환한다.
     *
     * @param oid 필수 참조 OID
     * @return 비활성화된 참조
     */
    CmsContentMediaRef.DTO unlink(String oid);

    /**
     * 특정 리비전에 귀속된 활성 참조를 조회한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 활성 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid);

    /**
     * 특정 미디어가 참조되는 활성 위치를 조회한다.
     *
     * @param mediaOid 필수 미디어 OID
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 활성 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByMedia(String mediaOid);
}
