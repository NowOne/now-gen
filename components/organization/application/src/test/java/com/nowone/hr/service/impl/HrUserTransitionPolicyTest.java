package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 업무 기준의 전환표를 서비스 구현과 별도로 고정한다. */
class HrUserTransitionPolicyTest {
    /** 일반 수정은 입사 확정을 대신할 수 없으며 같은 상태만 반복하면 전환이 없다. */
    @Test
    void verifiesEveryEditPair() {
        Set<String> staff =
                Set.of("INIT:REJECT", "ACTIVE:LEAVE", "LEAVE:ACTIVE", "ACTIVE:OUT", "LEAVE:OUT", "SLEEPER:OUT");
        verifyPairs("EMPLOYEE", staff);
        verifyPairs("CONTRACTOR", staff);
        verifyPairs("SYSTEM", Set.of("ACTIVE:OUT"));
        verifyPairs("EXTERNAL", Set.of("ACTIVE:OUT", "SLEEPER:OUT"));
    }

    private void verifyPairs(String division, Set<String> allowed) {
        for (UserStatusType start : UserStatusType.values()) {
            HrUser.DTO current = HrUser.DTO
                    .builder()
                    .division(division)
                    .userStatus(start.name())
                    .build();
            for (UserStatusType end : UserStatusType.values()) {
                String pair = start + ":" + end;
                HrUser.DTO change = HrUser.DTO
                        .builder()
                        .userStatus(end.name())
                        .updateUser("actor")
                        .build();
                if (start == end || allowed.contains(pair)) {
                    assertDoesNotThrow(() -> HrUserTransitionPolicy.validateEdit(current, change), division + pair);
                } else {
                    assertThrows(
                            CmException.class,
                            () -> HrUserTransitionPolicy.validateEdit(current, change),
                            division + pair);
                }
            }
        }
    }

    /** 입사 대상만 INIT 기본값을 사용하며 나머지는 명시적 ACTIVE만 허용한다. */
    @Test
    void checksInitialStatusAndActor() {
        for (String division : List.of("EMPLOYEE", "CONTRACTOR")) {
            assertEquals(UserStatusType.INIT, HrUserTransitionPolicy.initial(division, null));
            assertThrows(CmException.class, () -> HrUserTransitionPolicy.initial(division, "ACTIVE"));
        }
        for (String division : List.of("SYSTEM", "EXTERNAL")) {
            assertThrows(CmException.class, () -> HrUserTransitionPolicy.initial(division, null));
            assertThrows(CmException.class, () -> HrUserTransitionPolicy.initial(division, "INIT"));
            assertEquals(UserStatusType.ACTIVE, HrUserTransitionPolicy.initial(division, "ACTIVE"));
        }
        assertThrows(CmException.class, () -> HrUserTransitionPolicy.requireActor(null));
        assertThrows(CmException.class, () -> HrUserTransitionPolicy.requireActor(" "));
    }
}
