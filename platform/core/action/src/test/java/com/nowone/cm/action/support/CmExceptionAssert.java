package com.nowone.cm.action.support;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmException;
import org.junit.jupiter.api.function.Executable;

/** 액션 테스트의 예외 단언을 모아 둔다. */
public final class CmExceptionAssert {

    private CmExceptionAssert() {}

    /**
     * 부정 경로 공통 오라클. 오류 코드가 다르면 기대와 실제 코드를 메시지에 남긴다.
     *
     * @param expectedErrorId 기대하는 오류 코드
     * @param executable 예외가 발생해야 하는 동작
     * @return 메시지 인자 등 추가 단언에 사용할 실제 예외
     * @throws AssertionError 예외가 없거나 예외 타입 또는 오류 코드가 기대와 다른 경우
     */
    public static CmException assertErrorId(String expectedErrorId, Executable executable) {
        CmException exception = assertThrows(CmException.class, executable);
        String actualErrorId = exception.getErrorId();
        if (!expectedErrorId.equals(actualErrorId)) {
            throw new AssertionError("expected errorId=" + expectedErrorId + " but was " + actualErrorId);
        }
        return exception;
    }
}
