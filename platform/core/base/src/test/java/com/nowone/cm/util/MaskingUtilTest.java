package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MaskingUtilTest {

    /** 앞뒤 공백을 제거한 뒤 지정한 끝자리만 노출하고, 음수는 두 자리로 처리하며 0은 모두 가린다. */
    @Test
    void maskLastRespectsVisibleSuffixLength() {
        assertEquals("*******5678", MaskingUtil.maskLast(" 01012345678 ", 4));
        assertEquals("**34", MaskingUtil.maskLast("1234", -1));
        assertEquals("****", MaskingUtil.maskLast("1234", 0));
    }

    /** 노출 길이가 전체 길이 이상이면 양끝 공백을 제거한 값을 반환하고, 공백뿐이거나 null인 입력은 그대로 반환한다. */
    @Test
    void maskLastHandlesShortAndBlankInputs() {
        assertEquals("12", MaskingUtil.maskLast(" 12 ", 2));
        assertEquals("12", MaskingUtil.maskLast("12", 3));
        assertEquals("   ", MaskingUtil.maskLast("   ", 0));
        assertEquals(null, MaskingUtil.maskLast(null, 2));
    }

    @Test
    void maskName_shouldMaskMiddleCharacters() {
        assertEquals("홍*동", MaskingUtil.maskName("홍길동"));
        assertEquals("홍*동", MaskingUtil.maskName(" 홍길동 "));
    }

    @Test
    void maskName_shouldHandleNullBlankAndShortValues() {
        assertEquals(null, MaskingUtil.maskName(null));
        assertEquals("   ", MaskingUtil.maskName("   "));
        assertEquals("김", MaskingUtil.maskName("김"));
        assertEquals("김*", MaskingUtil.maskName("김나"));
    }

    @Test
    void maskEmail_shouldMaskLocalPartAndPreserveDomain() {
        assertEquals("h**g@example.com", MaskingUtil.maskEmail("hong@example.com"));
        assertEquals("a@example.com", MaskingUtil.maskEmail("a@example.com"));
    }

    @Test
    void maskEmail_shouldFallbackToGeneralMaskForInvalidEmailLikeValues() {
        assertEquals("a*c", MaskingUtil.maskEmail("abc"));
        assertEquals(null, MaskingUtil.maskEmail(null));
        assertEquals("", MaskingUtil.maskEmail(""));
    }

    @Test
    void maskPhone_shouldMaskDelimitedPhoneMiddlePart() {
        assertEquals("010-****-5678", MaskingUtil.maskPhone("010-1234-5678"));
        assertEquals("02-***-5678", MaskingUtil.maskPhone("02-123-5678"));
    }

    @Test
    void maskPhone_shouldMaskDigitOnlyPhone() {
        assertEquals("010****5678", MaskingUtil.maskPhone("01012345678"));
        assertEquals("02****5678", MaskingUtil.maskPhone("0212345678"));
        assertEquals("010****5678", MaskingUtil.maskPhone("010 1234 5678"));
    }

    @Test
    void maskPhone_shouldHandleNullBlankAndShortValues() {
        assertEquals(null, MaskingUtil.maskPhone(null));
        assertEquals(" ", MaskingUtil.maskPhone(" "));
        assertEquals("1*", MaskingUtil.maskPhone("12"));
    }

    @Test
    void mask_shouldSupportCustomVisibleLengthsAndRejectNegativeLengths() {
        assertEquals("ab**ef", MaskingUtil.mask("abcdef", 2, 2));
        assertEquals("a###e", MaskingUtil.mask("abcde", 1, 1, '#'));

        assertThrows(IllegalArgumentException.class, () -> MaskingUtil.mask("abc", -1, 1));
        assertThrows(IllegalArgumentException.class, () -> MaskingUtil.mask("abc", 1, -1));
    }
}
