/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-09
 */

package com.nowone.cms.inter;

import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import java.util.List;

/**
 * CMS 콘텐츠-미디어 참조의 도메인 간 공개 계약.
 *
 * <p>다른 도메인은 JPA Entity 나 Repository 를 직접 참조하지 않고 이 계약만 사용한다.
 * 모든 조회에 회사 OID 를 함께 전달해 소유권 정합성을 확인한다.
 * ({@code components/content/GLOSSARY.md} §9.1)</p>
 *
 * <p>이 계약은 읽기 전용이다. 참조의 생성·변경·해제는 CMS 콘텐츠 저장 경로와 미디어 참조
 * 연결 operation 만으로 수행한다.</p>
 */
public interface CmsContentMediaRefInterService {

    /**
     * 콘텐츠의 활성 미디어 참조를 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 활성 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByContent(String cntOid);

    /**
     * 특정 리비전에 귀속된 활성 미디어 참조를 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @param revOid 조회할 리비전 OID
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 활성 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid);

    /**
     * 특정 미디어가 참조되는 활성 위치를 조회한다.
     *
     * <p>미사용 미디어 정리 정책은 {@code now-flm} 소유 영역이므로 이 조회는 읽기 전용으로만
     * 제공한다. ({@code components/content/GLOSSARY.md} §5.9.8)</p>
     *
     * @param mediaOid 조회할 미디어 OID
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 활성 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByMedia(String mediaOid);
}
