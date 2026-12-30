package com.nowone.cm.constant;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

/**
 * 사용자 구분
 */
public enum UserDivisionType {
    EMPLOYEE, // 임직원
    CONTRACTOR, // 계약직
    SYSTEM, // 시스템 계정
    EXTERNAL // 일반 외부회원
;

    public boolean isEquals(String name) {
        return this.name().equals(name);
    }

    public static UserDivisionType toType(String userDivision) {
        try {
            return UserDivisionType.valueOf(userDivision);
        } catch (IllegalArgumentException e) {
            throw new CmException("userDivision", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {userDivision});
        }
    }
}
