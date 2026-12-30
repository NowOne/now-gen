package com.nowone.cm.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CmConstTest {

    @Test
    void listsEveryUserTypeExactlyOnce() {
        List<String> userTypes = new CmConst().allUserType();

        // 일반 사용자와 관리자 유형이 각각 한 번씩만 포함되어야 한다.
        assertEquals(2, userTypes.size());
        assertEquals(1, userTypes.stream().filter(CmConst.UserType.USER::equals).count());
        assertEquals(
                1, userTypes.stream().filter(CmConst.UserType.ADMIN::equals).count());
    }

    @Test
    void keepsUserTypeOrder() {
        List<String> userTypes = new CmConst().allUserType();

        // 목록 순서는 일반 사용자, 관리자 순서로 고정한다.
        assertEquals(List.of(CmConst.UserType.USER, CmConst.UserType.ADMIN), userTypes);
    }

    @Test
    void exposesDistinctUserTypeConstants() {
        // 두 상수 값은 서로 달라야 중복 반환이 재발하지 않는다.
        assertTrue(!CmConst.UserType.USER.equals(CmConst.UserType.ADMIN));
    }
}
