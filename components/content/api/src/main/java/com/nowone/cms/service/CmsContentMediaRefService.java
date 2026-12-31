/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import java.util.List;
import java.util.Map;

/**
 * CmsContentMediaRefService
 *
 * <p>콘텐츠 리비전에 귀속된 외부 미디어(now-flm) 참조의 도메인 계약이다.
 * {@code components/content/GLOSSARY.md} §5.9 가 규칙의 근거다.</p>
 *
 * <p>참조는 항상 특정 콘텐츠의 특정 리비전에 귀속된다. {@code cnt_oid} 와 {@code rev_oid} 는
 * 변경할 수 없고, {@code field_key} · {@code media_oid} · {@code sort_order} 만 변경할 수 있다.
 * 해제는 물리 삭제가 아니라 {@code item_status=DISABLED} 전환이다.</p>
 */
public interface CmsContentMediaRefService extends CmService<CmsContentMediaRef.DTO, String> {

    /** 편집기가 확인한 리비전별 공개 범위와 원본을 저장한다. */
    void bindFile(String cntOid, String revOid, String fieldKey, String mediaOid);

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 미디어 참조를 연결한다. 중복 조합은 {@code ALREADY_REGISTERED_VALUE} 로 거부하고,
     * 같은 조합의 비활성 행이 있으면 {@code insert_time} 최신 행 한 건만 재활성화한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전. 해당 콘텐츠의 실제 리비전이어야 한다
     * @param fieldKey 필수 필드 키. 본문 내 미디어 위치
     * @param mediaOid 필수 미디어 OID. 존재하지 않거나 타 회사 소유면 거부된다
     * @param sortOrder 정렬 값. 음수가 아니어야 하며 null이면 0 을 사용한다
     * @return 생성 또는 재활성화된 참조
     */
    CmsContentMediaRef.DTO connect(String cntOid, String revOid, String fieldKey, String mediaOid, Long sortOrder);

    /**
     * 활성 참조를 물리 삭제 없이 {@code item_status=DISABLED} 로 전환한다.
     *
     * @param oid 필수 참조 OID
     * @return 비활성화된 참조. 존재하지 않으면 {@code DATA_NOT_FOUND}
     */
    CmsContentMediaRef.DTO unlink(String oid);

    /**
     * 활성 참조의 정렬 값만 변경한다.
     *
     * @param oid 필수 참조 OID
     * @param sortOrder 필수 음수가 아닌 정렬 값
     * @return 정렬 값이 변경된 참조
     */
    CmsContentMediaRef.DTO reorder(String oid, Long sortOrder);

    /**
     * 콘텐츠의 모든 활성 참조를 읽는다. 저장 부수효과는 없다.
     *
     * @param cntOid 필수 콘텐츠
     * @return 리비전·필드 키·정렬 값·등록 시각·OID 순으로 정렬된 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByContent(String cntOid);

    /**
     * 특정 리비전에 귀속된 활성 참조를 읽는다. 저장 부수효과는 없다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid);

    /** 목록에 표시할 콘텐츠별 리비전 쌍과 일치하는 활성 참조만 순서대로 반환한다. */
    default List<CmsContentMediaRef.DTO> listByRevisions(Map<String, String> revisions) {
        return revisions.entrySet().stream()
                .flatMap(entry -> listByRevision(entry.getKey(), entry.getValue()).stream())
                .toList();
    }

    /**
     * 특정 미디어가 참조되는 활성 위치를 읽는다. 저장 부수효과는 없다.
     *
     * @param mediaOid 필수 미디어 OID
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByMedia(String mediaOid);

    /**
     * 특정 리비전의 특정 필드에 놓인 활성 참조를 읽는다. 저장 부수효과는 없다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @param fieldKey 필수 필드 키
     * @return 정렬 값·등록 시각·OID 순으로 정렬된 참조 목록
     */
    List<CmsContentMediaRef.DTO> listByField(String cntOid, String revOid, String fieldKey);
}
