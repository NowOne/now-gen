package com.nowone.hr.service.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import org.junit.jupiter.api.Test;

/** 실제 검증기의 공개 경계에서 일반 외부회원 분류와 기존 입사 대기 제한을 함께 검증한다. */
class HrUserValidatorTest {
    private final HrUserValidator hrUserValidator = new HrUserValidator();

    @Test
    void acceptsExternalActiveWithoutEmploymentOrSystemClassification() {
        // 일반 SNS 회원은 EXTERNAL/ACTIVE이며 임직원·계약직·시스템 상태를 대신 사용하지 않는다.
        assertDoesNotThrow(() -> validate("EXTERNAL", "ACTIVE"));
    }

    @Test
    void rejectsExternalInitInsteadOfCreatingNewAdmissionWorkflow() {
        // 기존 INIT 대상은 임직원·계약직뿐이다. EXTERNAL을 추가하면서 허용 범위를 넓히지 않는다.
        assertThrows(CmException.class, () -> validate("EXTERNAL", "INIT"));
    }

    @Test
    void preservesSystemInitErrorKey() {
        // 기존 시스템 계정 거부의 오류 key를 바꾸지 않아 기존 호출자의 오류 해석을 보존한다.
        CmException exception = assertThrows(CmException.class, () -> validate("SYSTEM", "INIT"));
        assertEquals("systemInitUser", exception.getMsgNameId());
    }

    @Test
    void preservesEmployeeAndContractorInit() {
        // 기존 입사 대기 정책을 가진 두 분류는 종전대로 INIT 입력을 허용한다.
        assertDoesNotThrow(() -> validate("EMPLOYEE", "INIT"));
        assertDoesNotThrow(() -> validate("CONTRACTOR", "INIT"));
    }

    @Test
    void stillRejectsUnknownStaffAlias() {
        // 기존 잘못된 STAFF 값을 자동 변환하거나 enum 별칭으로 받아들이지 않는다.
        assertThrows(CmException.class, () -> validate("STAFF", "ACTIVE"));
    }

    @Test
    void supportsExternalConversionsAndPreservesExistingOrdinals() {
        // EXTERNAL은 끝에 추가해 기존 이름·순서·변환 API를 유지한다.
        assertEquals(0, UserDivisionType.EMPLOYEE.ordinal());
        assertEquals(1, UserDivisionType.CONTRACTOR.ordinal());
        assertEquals(2, UserDivisionType.SYSTEM.ordinal());
        assertEquals(3, UserDivisionType.EXTERNAL.ordinal());
        assertEquals(UserDivisionType.EXTERNAL, UserDivisionType.valueOf("EXTERNAL"));
        assertEquals(UserDivisionType.EXTERNAL, UserDivisionType.toType("EXTERNAL"));
        assertTrue(UserDivisionType.EXTERNAL.isEquals("EXTERNAL"));
    }

    private void validate(String division, String status) {
        hrUserValidator.validate(
                new ValidTarget<>(HrUser.DTO
                        .builder()
                        .division(division)
                        .userStatus(status)
                        .build()),
                "add");
    }

    /** 정상 분류에서 미등록 상태만 전달하면 사용자 상태 오류로 구분하고 미지정 상태는 허용한다. */
    @Test
    void rejectsUnknownStatusButAllowsAnOmittedStatus() {
        CmException error = assertThrows(CmException.class, () -> validate("EMPLOYEE", "UNKNOWN"));
        assertEquals("userStatus", error.getMsgNameId());
        assertDoesNotThrow(() -> validate("EMPLOYEE", null));
    }
}
