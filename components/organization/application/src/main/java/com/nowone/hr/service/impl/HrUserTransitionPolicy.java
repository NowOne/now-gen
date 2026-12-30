package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;

/** 업무 사용자 구분과 상태를 판정한다. 입력 DTO의 사용 여부나 요청자가 보낸 권한을 근거로 삼지 않는다. */
final class HrUserTransitionPolicy {
    private HrUserTransitionPolicy() {}

    /** 임직원과 협력자는 전용 입사 확정을 거쳐야 한다. 시스템·외부 계정은 ACTIVE 가입만 허용한다. */
    static UserStatusType initial(String division, String requested) {
        UserDivisionType type = division(division);
        UserStatusType expected = worker(type) ? UserStatusType.INIT : UserStatusType.ACTIVE;
        if (expected == UserStatusType.INIT && (requested == null || requested.isBlank())) {
            return expected;
        }
        if (!expected.isEquals(requested)) {
            throw invalid("initialUserStatus");
        }
        return expected;
    }

    /** 일반 수정에서는 저장된 구분을 사용하고, 입사 확정만 전용 경로에서 허용한다. */
    static void validateEdit(HrUser.DTO current, HrUser.DTO request) {
        if (current == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        if (request.getDivision() != null && !request.getDivision().equals(current.getDivision())) {
            throw invalid("userDivision");
        }
        String requested = request.getUserStatus();
        if (requested == null || requested.equals(current.getUserStatus())) {
            return;
        }
        UserDivisionType type = division(current.getDivision());
        UserStatusType before = UserStatusType.toType(current.getUserStatus());
        UserStatusType after = UserStatusType.toType(requested);
        if (before == UserStatusType.OUT) {
            throw invalid("rehireCreatesNewHrUser");
        }
        boolean allowed = switch (after) {
            case REJECT -> worker(type) && before == UserStatusType.INIT;
            case LEAVE -> worker(type) && before == UserStatusType.ACTIVE;
            case ACTIVE -> worker(type) && before == UserStatusType.LEAVE;
            case OUT ->
                before == UserStatusType.ACTIVE
                        || (worker(type) && before == UserStatusType.LEAVE)
                        || (type != UserDivisionType.SYSTEM && before == UserStatusType.SLEEPER);
            default -> false;
        };
        if (!allowed) {
            throw invalid(
                    before == UserStatusType.INIT && after == UserStatusType.ACTIVE
                            ? "employeeAdmissionConfirmation"
                            : "userStatus");
        }
        requireActor(request.getUpdateUser());
    }

    /** 잠금 후 동일 입사 요청인지 판단한다. 활성 사용자의 부서 변경은 허용하지 않는다. */
    static boolean isAdmissionRetry(HrUser.DTO current, String department) {
        if (current == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        if (!worker(division(current.getDivision()))) {
            throw invalid("userDivision");
        }
        if (UserStatusType.INIT.isEquals(current.getUserStatus())) {
            return false;
        }
        if (UserStatusType.ACTIVE.isEquals(current.getUserStatus())
                && (department == null || department.isBlank() || department.equals(current.getDeptOid()))) {
            return true;
        }
        throw invalid("employeeAdmissionConfirmation");
    }

    static void requireActor(String actor) {
        if (actor == null || actor.isBlank()) {
            throw invalid("actorUserOid");
        }
    }

    static String itemStatus(UserStatusType status) {
        return status.isValid() ? CmConst.ItemStatus.ENABLED : CmConst.ItemStatus.DISABLED;
    }

    private static UserDivisionType division(String value) {
        if (value == null || value.isBlank()) {
            throw invalid("userDivision");
        }
        return UserDivisionType.toType(value);
    }

    private static boolean worker(UserDivisionType type) {
        return type == UserDivisionType.EMPLOYEE || type == UserDivisionType.CONTRACTOR;
    }

    private static CmException invalid(String field) {
        return new CmException(field, CmErrorCode.DATA_VALIDATE_ERROR);
    }
}
