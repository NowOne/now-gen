package com.nowone.common.inter;

import com.nowone.hr.cmm.dto.HrUser;

public interface RetiredAccountRegistrationInterService {

    /**
     * 회사의 승인된 예외로 기존 퇴직 계정의 식별자를 감사 기록에 남기고 새 사용자와 로그인 계정을 생성한다.
     * 새 계정의 비밀번호는 기존 초기화 절차에서 발급한다.
     */
    HrUser.DTO register(String retiredOid, String approvalReference, HrUser.DTO replacement);
}
