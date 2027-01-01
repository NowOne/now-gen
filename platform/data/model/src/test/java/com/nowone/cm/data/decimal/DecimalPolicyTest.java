package com.nowone.cm.data.decimal;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.data.decimal.DecimalPolicy.Scale;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DecimalPolicyTest {
    private final Scale calculation = new Scale(4, RoundingMode.HALF_UP);
    private final Scale storage = new Scale(2, RoundingMode.HALF_EVEN);
    private final DecimalPolicy policy = new DecimalPolicy(calculation, 5, storage, new Scale(1, RoundingMode.DOWN));

    /** 양수·음수의 절반 직전·정확한 절반·직후에 업무별 반올림 방향이 구분돼야 한다. */
    @ParameterizedTest
    @CsvSource({
        "1.2449,1.24,1.24",
        "1.245,1.24,1.25",
        "1.2451,1.25,1.25",
        "1.255,1.26,1.26",
        "-1.2449,-1.24,-1.24",
        "-1.245,-1.24,-1.25",
        "-1.2451,-1.25,-1.25",
        "-1.255,-1.26,-1.26"
    })
    void roundsByBusinessRule(BigDecimal amount, BigDecimal even, BigDecimal up) {
        DecimalPolicy alternate =
                new DecimalPolicy(calculation, 5, new Scale(2, RoundingMode.HALF_UP), policy.display());
        assertEquals(even, policy.forStorage(amount));
        assertEquals(up, alternate.forStorage(amount));
    }

    /** 순환소수의 계산값을 저장과 표시에서 각각 처리하고 표시값을 저장에 재사용하지 않는다. */
    @Test
    void separatesStages() {
        BigDecimal result = policy.divide(BigDecimal.valueOf(2), new BigDecimal("3"));
        assertEquals(new BigDecimal("0.6667"), result);
        assertEquals("0.6", policy.format(result));
        assertEquals(new BigDecimal("0.67"), policy.forStorage(result));
        assertEquals("0.0", policy.format(BigDecimal.ZERO));
        assertThrows(ArithmeticException.class, () -> policy.divide(result, BigDecimal.ZERO));
    }

    /** 저장 전에 계산 자릿수로 미리 반올림하면 짝수 경계로 이동하므로 저장은 원본에서 한 번만 처리한다. */
    @Test
    void avoidsDoubleRounding() {
        assertEquals(new BigDecimal("1.25"), policy.forStorage(new BigDecimal("1.24501")));
        assertEquals(new BigDecimal("999.99"), policy.forStorage(new BigDecimal("999.994")));
        assertThrows(ArithmeticException.class, () -> policy.forStorage(new BigDecimal("-999.995")));
    }

    /** 잘못된 자릿수와 반올림이 금지된 업무의 유효 소수 손실은 허용하지 않는다. */
    @Test
    void rejectsInvalidPrecisionAndLoss() {
        assertThrows(IllegalArgumentException.class, () -> new Scale(-1, RoundingMode.DOWN));
        assertThrows(IllegalArgumentException.class, () -> new DecimalPolicy(calculation, 1, storage, storage));
        assertThrows(IllegalArgumentException.class, () -> new DecimalPolicy(calculation, 0, storage, storage));
        DecimalPolicy exact = new DecimalPolicy(calculation, 2, new Scale(2, RoundingMode.UNNECESSARY), storage);
        assertEquals(new BigDecimal("0.30"), exact.forStorage(new BigDecimal("0.300")));
        assertThrows(ArithmeticException.class, () -> exact.forStorage(new BigDecimal("0.301")));
    }
}
