package com.nowone.cm.data.decimal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 업무가 지정하는 계산·DECIMAL 저장·표시 규칙. 각 단계는 전달받은 원본에만 반올림을 적용한다. */
public record DecimalPolicy(Scale calculation, int storagePrecision, Scale storage, Scale display) {

    public DecimalPolicy {
        Objects.requireNonNull(calculation);
        Objects.requireNonNull(storage);
        Objects.requireNonNull(display);
        if (storagePrecision < 1 || storage.digits() > storagePrecision) {
            throw new IllegalArgumentException("저장 소수 자릿수는 DECIMAL 전체 자릿수를 넘을 수 없습니다.");
        }
    }

    /** 소수점 아래 자릿수와 해당 단계에서만 사용할 반올림 방식이다. */
    public record Scale(int digits, RoundingMode rounding) {
        public Scale {
            if (digits < 0) throw new IllegalArgumentException("소수 자릿수는 음수일 수 없습니다.");
            Objects.requireNonNull(rounding);
        }

        public BigDecimal apply(BigDecimal value) {
            return value.setScale(digits, rounding);
        }
    }

    /** 순환소수도 중간 double 변환 없이 계산 단계에서 한 번만 반올림한다. */
    public BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
        return dividend.divide(divisor, calculation.digits(), calculation.rounding());
    }

    /** 반올림으로 정수부에 올림이 생길 수 있으므로 최종 저장값의 전체 자릿수를 검사한다. */
    public BigDecimal forStorage(BigDecimal value) {
        BigDecimal stored = storage.apply(value);
        if (stored.precision() > storagePrecision) {
            throw new ArithmeticException("저장 가능한 DECIMAL 자릿수를 초과했습니다.");
        }
        return stored;
    }

    /** 표시 전용 문자열로 반환해 소수 끝자리의 0을 유지하고 지수 표기를 피한다. */
    public String format(BigDecimal value) {
        return display.apply(value).toPlainString();
    }
}
