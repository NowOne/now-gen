package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** 순수 규칙의 성공 경계와 실패 오류 코드를 검증한다. */
class CmsBoardGuardTest {
    @Test
    void 필수_이름을_검증한다() {
        assertDoesNotThrow(() -> CmsBoardGuard.validateRequired("게시판"));
        error(CmErrorCode.REQUIRED_ERROR, () -> CmsBoardGuard.validateRequired(null));
        error(CmErrorCode.REQUIRED_ERROR, () -> CmsBoardGuard.validateRequired(" "));
    }

    @Test
    void 깊이와_형식_위반을_검증한다() {
        assertDoesNotThrow(() -> CmsBoardGuard.validateDepth("/r" + "/c".repeat(8)));
        for (String path : new String[] {null, "", "r", "/r/", "/r//c", "/r" + "/c".repeat(9), "/" + "x".repeat(500)}) {
            error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsBoardGuard.validateDepth(path));
        }
    }

    @Test
    void 모든_길이_상한은_허용하고_각_컬럼_초과는_거부한다() {
        // 각 컬럼을 독립적으로 초과시켜 누락된 검증이 없는지 확인한다.
        String[] values = {"n".repeat(250), "s".repeat(250), "c".repeat(60), "t".repeat(30), "d".repeat(1000)};
        assertDoesNotThrow(() -> lengths(values));
        assertDoesNotThrow(() -> CmsBoardGuard.validateLengths(null, null, null, null, null));
        for (int index = 0; index < values.length; index++) {
            String[] overflow = values.clone();
            overflow[index] += "x";
            error(CmErrorCode.DATA_VALIDATE_ERROR, () -> lengths(overflow));
        }
    }

    @Test
    void 플래그는_null_기본값과_YN만_허용한다() {
        for (String value : new String[] {null, "Y", "N"}) {
            assertDoesNotThrow(() -> CmsBoardGuard.validateDefaultYn(value));
            assertDoesNotThrow(() -> CmsBoardGuard.validatePrimaryYn(value));
        }
        for (String value : new String[] {"", " ", "y", "YES"}) {
            error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsBoardGuard.validateDefaultYn(value));
            error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsBoardGuard.validatePrimaryYn(value));
        }
    }

    /** 컬럼 순서를 고정해 모든 경계 입력을 같은 검증 경로로 전달한다. */
    private void lengths(String[] values) {
        CmsBoardGuard.validateLengths(values[0], values[1], values[2], values[3], values[4]);
    }

    /** 공통 예외의 업무 오류 ID까지 검증한다. */
    private void error(CmErrorCode code, Executable executable) {
        assertEquals(
                code.getErrorId(), assertThrows(CmException.class, executable).getErrorId());
    }
}
