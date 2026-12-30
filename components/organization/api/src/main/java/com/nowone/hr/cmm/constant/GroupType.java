package com.nowone.hr.cmm.constant;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

/**
 * 그룹 구분
 */
public enum GroupType {
    DEPT, // 부서
    VG // 가상그룹
;

    public boolean isEquals(String name) {
        return this.name().equals(name);
    }

    public static GroupType toType(String groupType) {
        try {
            return GroupType.valueOf(groupType);
        } catch (IllegalArgumentException e) {
            throw new CmException("groupType", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {groupType});
        }
    }
}
