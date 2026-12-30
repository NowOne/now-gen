/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.service;

import com.nowone.cm.service.CmService;
import com.nowone.hr.cmm.dto.HrUser;

/**
 * 업무 사용자의 기본 정보와 상태를 관리한다. 등록과 수정은 트랜잭션 안에서 소속 처리 후 저장 이벤트를 발행한다.
 * 수정 시 사용자 잠금 후 허용되지 않은 상태 전환과 중복 ID를 거부한다. 변경이 없으면 기존 값을 반환하고 발행하지 않는다.
 */
public interface HrUserService extends CmService<HrUser.DTO, String> {

    /** 업무 사용자 삭제는 항상 거부한다. 퇴사·탈퇴는 별도 OUT 전환으로 요청한다. */
    @Override
    HrUser.DTO remove(HrUser.DTO dto);

    /** OID로 메타를 제외한 사용자를 조회한다. 원문 요청은 연락처 복호화를 포함한다. */
    HrUser.DTO get(String oid, boolean isOrigin);

    /** 사용자 ID로 연락처 표시값이 포함된 사용자를 조회한다. 등록되지 않은 ID이면 null이다. */
    HrUser.DTO getByUserId(String userId);

    /** 사용자 ID로 OID를 찾은 뒤 원문 여부에 따라 조회한다. OID를 찾지 못하면 null이다. */
    HrUser.DTO getByUserId(String userId, boolean isOrigin);

    /** 사용자 ID에 대응하는 업무 사용자 OID를 반환한다. 등록되지 않은 ID이면 null이다. */
    String getOid(String userId);

    /** 퇴직 사용자를 잠그고 예상 ID가 일치할 때만 재사용용으로 기존 ID를 반환한다. */
    void releaseRetiredUserId(String oid, String expectedId, String archivedId);
}
