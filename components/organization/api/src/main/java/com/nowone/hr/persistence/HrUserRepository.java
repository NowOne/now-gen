/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.hr.cmm.dto.HrUser;

/** 사용자 조회와 부분 변경을 담당한다. 물리 삭제는 거부하며 상태 전환의 잠금은 호출자 트랜잭션에서 유지한다. */
public interface HrUserRepository extends CmRepository<HrUser.DTO, String> {

    /** 쓰기 트랜잭션에서 OID로 잠근 최신 사용자 표시값을 반환한다. 대상이 없으면 DATA_NOT_FOUND 오류를 낸다. */
    HrUser.DTO getForUpdate(String oid);

    /** 사용자 행을 잠근 뒤 호출한다. 저장된 값과 같은 연락처만 부분 수정 대상에서 제외한다. */
    HrUser.DTO omitUnchangedContacts(HrUser.DTO request);

    /** OID로 사용자를 조회한다. 원문 요청 시 저장된 암호문을 복호화하며 결과에는 암호문을 싣지 않는다. */
    HrUser.DTO get(String oid, boolean isOrigin);

    /** 사용자 ID에 대응하는 OID를 조회한다. 등록되지 않은 ID이면 null이다. */
    String getOid(String userId);
}
