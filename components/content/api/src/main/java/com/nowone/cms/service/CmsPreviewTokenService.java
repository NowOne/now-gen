/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import java.util.List;

/**
 * CmsPreviewTokenService
 *
 */
public interface CmsPreviewTokenService extends CmService<CmsPreviewToken.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 경로 범위 미리보기 토큰을 발급한다.
     *
     * <p>토큰 원문은 이 호출의 반환값에서만 확인할 수 있다. DB에는 SHA-256 해시만
     * 저장된다.</p>
     *
     * @param cntOid 대상 콘텐츠
     * @param cntLocale 미리보기 로케일
     * @param cntPath 미리보기 경로
     * @param expireTime 만료 시각 (epoch millis). null 이면 기본 TTL 적용
     * @return 발급 결과 (원문 포함)
     * @throws com.nowone.cm.exception.CmException 입력 오류·경로 미존재·콘텐츠 불일치
     */
    CmsPreviewToken.Issued issue(String cntOid, String cntLocale, String cntPath, Long expireTime);

    /**
     * 미리보기 토큰을 검증한다.
     *
     * <p>만료·폐기·변조·범위 불일치는 모두 같은 오류로 거부한다.</p>
     *
     * @param token 토큰 원문
     * @param cntLocale 요청 로케일
     * @param cntPath 요청 경로
     * @return 검증 결과 (토큰 해시 미포함)
     * @throws com.nowone.cm.exception.CmException 검증 실패
     */
    CmsPreviewToken.Validated validate(String token, String cntLocale, String cntPath);

    /**
     * 미리보기 토큰을 폐기한다.
     *
     * <p>물리 삭제하지 않고 {@code item_status='DISABLED'} 로 전환해 감사 이력을 보존한다.</p>
     *
     * @param oid 토큰 식별자
     * @param userOid 폐기 처리자
     * @return 폐기된 토큰
     * @throws com.nowone.cm.exception.CmException 미존재·소유권 오류
     */
    CmsPreviewToken.DTO revoke(String oid, String userOid);

    /**
     * 아직 만료되지 않은 활성 토큰 목록을 조회한다.
     *
     * @return 활성 토큰 목록 (만료 시각 오름차순)
     */
    List<CmsPreviewToken.DTO> listActive();

    /**
     * 만료된 토큰 목록을 조회한다.
     *
     * @return 만료된 토큰 목록 (만료 시각 오름차순)
     */
    List<CmsPreviewToken.DTO> listExpired();
}
