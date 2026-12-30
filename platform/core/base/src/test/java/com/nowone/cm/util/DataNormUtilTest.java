package com.nowone.cm.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DataNormUtilTest {

    /** 공백과 숫자가 아닌 문자, 전각 숫자는 제거하고 지원하지 않는 길이는 구분자를 추가하지 않는다. */
    @Test
    void normalizesOnlyAsciiDigitsForBothFormatAndMask() {
        String phone = "０(010) 1234.5678";
        assertThat(DataNormUtil.normalizPhone(null)).isEmpty();
        assertThat(DataNormUtil.normalizPhone(" \t０ ")).isEmpty();
        assertThat(DataNormUtil.format(phone)).isEqualTo("010-1234-5678");
        assertThat(MaskingUtil.maskPhone(phone)).isEqualTo("010****5678");
        assertThat(DataNormUtil.format("02123456789")).isEqualTo("021-2345-6789");
    }

    /** 서울 9·10자리는 02 뒤에서, 휴대폰과 일반 지역번호 10·11자리는 앞 세 자리 뒤에서 구분한다. */
    @ParameterizedTest
    @CsvSource({
        "021234567, 02-123-4567",
        "0212345678, 02-1234-5678",
        "0111234567, 011-123-4567",
        "010 1234 5678, 010-1234-5678",
        "0311234567, 031-123-4567",
        "03112345678, 031-1234-5678"
    })
    void formatsPhoneNumbersByPrefixAndLength(String phone, String expected) {
        assertThat(DataNormUtil.format(phone)).isEqualTo(expected);
    }

    /** 서울 번호가 아닌 9자리와 12자리는 입력 구분자만 제거하고 숫자를 그대로 반환한다. */
    @ParameterizedTest
    @CsvSource({"010-12-3456, 010123456", "031-12345-6789, 031123456789"})
    void keepsDigitsForUnsupportedLengths(String phone, String expected) {
        assertThat(DataNormUtil.format(phone)).isEqualTo(expected);
    }
}
