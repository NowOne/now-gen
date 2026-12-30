package com.nowone.hr.service;

import com.nowone.hr.cmm.dto.HrUser;

/**
 * 사용자 상태 변경
 */
public interface HrUserStatusService {

    /**
     * 직원·협력자의 INIT을 ACTIVE로 확정한다. 동일 부서 재시도는 기존 결과를 반환한다.
     * @param userOid 사용자 oid
     * @param payloadDeptOid 입사 확정 이벤트 payload의 대표 부서 후보 oid
     * @param updateUser 처리자 사용자 oid
     * @return 입사 확정된 사용자
     */
    HrUser.DTO confirmAdmission(String userOid, String payloadDeptOid, String updateUser);

    /**
     * 퇴사 (상태가 OUT)으로 변경
     * @param userOid 퇴사자 OID
     * @param updateUser 처리자 OID
     */
    void resign(String userOid, String updateUser);
}
