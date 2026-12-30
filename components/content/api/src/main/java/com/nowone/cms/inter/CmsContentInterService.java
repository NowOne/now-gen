/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06
 */
package com.nowone.cms.inter;

import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import java.util.List;

/**
 * CMS 콘텐츠의 도메인 간 공개 계약.
 *
 * <p>다른 도메인은 JPA Entity 나 Repository 를 직접 참조하지 않고 이 계약만 사용한다. 모든 조회에
 * 회사 OID 를 함께 전달해 소유권 정합성을 확인한다.</p>
 *
 * <p>리비전은 불변이므로 이 계약에는 쓰기 capability 이 없다. 저장은 CMS 콘텐츠 저장 경로에서만
 * 이루어진다.</p>
 */
public interface CmsContentInterService {

    /**
     *  콘텐츠를 조회한다.
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    CmsContent.DTO getContent(String oid);

    /**
     * 서비스중 리비전의 본문이 담긴 콘텐츠를 조회한다.
     *
     * <p>공개 렌더링 경로다. 관리자 편집 화면은 {@link #getContent(String, String)} 가 작업중
     * 리비전을, 공개 사이트는 이 메서드가 서비스중 리비전을 본다. 단일 DTO 에 두 포인터를 섞지
     * 않는다.</p>
     *
     * <p>아직 게시되지 않았으면 본문이 채워지지 않은 메타만 돌려준다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    CmsContent.DTO getLiveContent(String oid);

    /**
     * 서비스중 리비전을 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 서비스중 리비전. 아직 게시되지 않았으면 null
     */
    CmsContentRevision.DTO getLiveRevision(String cntOid);

    /**
     * 작업중 리비전을 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 작업중 리비전. 아직 저장된 리비전이 없으면 null
     */
    CmsContentRevision.DTO getDraftRevision(String cntOid);

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    List<CmsContentRevision.DTO> listRevisions(String cntOid);
}
