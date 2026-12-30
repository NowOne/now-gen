package com.nowone.cm.constant;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

public enum UserStatusType {
    INIT(false), // 초기화 승인전
    ACTIVE(true), // 정상
    REJECT(false), // 회원 요청 거절
    SLEEPER(false), // 휴먼 계정
    LEAVE(false), // 휴직
    DISPATCH(false), // 파견
    OUT(false) // 회원 탈퇴 (회원 탈퇴시 모든 정보는 삭제, oid 다른 테이블과 연관 관계를 위해서 남겨둔다.)
;

    /** 시스템 사용 여부 */
    private boolean valid;

    private UserStatusType(boolean valid) {
        this.valid = valid;
    }

    public boolean isValid() {
        return valid;
    }

    public boolean isEquals(String name) {
        return this.name().equals(name);
    }

    public static UserStatusType toType(String userStatus) {
        try {
            return UserStatusType.valueOf(userStatus);
        } catch (IllegalArgumentException e) {
            throw new CmException("userStatus", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {userStatus});
        }
    }
}
