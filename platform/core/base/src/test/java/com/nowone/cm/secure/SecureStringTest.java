package com.nowone.cm.secure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SecureStringTest {

    @Test
    void clearRetainsLengthAndExposesNulCharacters() {
        SecureString value = new SecureString("abc");

        value.clear();

        // 삭제 계약은 길이를 유지하며 모든 위치를 숫자 문자 '0'이 아닌 NUL로 채운다.
        assertEquals(3, value.length());
        assertEquals("\0\0\0", value.asString());
        assertEquals('\0', value.charAt(0));
        assertArrayEquals(new char[] {'\0', '\0', '\0'}, value.toChars());
        assertArrayEquals(new byte[3], value.toBytes());
        assertTrue(value.isEquals("\0\0\0"));
        assertFalse(value.isEquals("000"));
    }

    @Test
    void isEqualsUsesContentAndLengthForNonEmptyValues() {
        SecureString value = new SecureString("abc");

        // 길이가 같아도 일부 문자가 다르면 일치하지 않는다.
        assertFalse(value.isEquals(null));
        assertFalse(value.isEquals(""));
        assertFalse(value.isEquals("ab"));
        assertTrue(value.isEquals("abc"));
        assertFalse(value.isEquals("xbc"));
        assertFalse(value.isEquals("axc"));
        assertFalse(value.isEquals("abx"));
        // 같은 XOR 차이가 여러 위치에 생겨도 서로 상쇄되어 일치로 판정되면 안 된다.
        assertFalse(value.isEquals("bac"));
    }

    @Test
    void isEqualsUsesBothEmptyFlagOnlyForTwoEmptySequences() {
        SecureString value = new SecureString("");

        // 기본 호출은 양쪽이 비어 있어도 false이며, null은 빈 시퀀스로 취급하지 않는다.
        assertFalse(value.isEquals(""));
        assertFalse(value.isEquals("", false));
        assertTrue(value.isEquals("", true));
        assertFalse(value.isEquals(null, true));
        assertFalse(value.isEquals("a", true));
    }

    @Test
    void toStringReturnsAFixedMaskInsteadOfTheOriginalValue() {
        // 길이와 내용이 다른 두 입력에도 동일한 로그용 마스크를 반환한다.
        assertEquals("Secure:XXXXX", new SecureString("abc").toString());
        assertEquals("Secure:XXXXX", new SecureString("sample-value").toString());
    }

    @Test
    void subSequenceReturnsTheRequestedRange() {
        SecureString value = new SecureString("abcdef");

        SecureString result = (SecureString) value.subSequence(2, 5);

        // 부분 시퀀스는 원본과 독립적이므로 원본을 지워도 복사한 범위가 유지된다.
        assertNotSame(value, result);
        value.clear();
        assertArrayEquals(new char[] {'c', 'd', 'e'}, result.toChars());
    }

    @Test
    void subSequenceRejectsInvalidRanges() {
        SecureString value = new SecureString("abcdef");

        assertThrows(IndexOutOfBoundsException.class, () -> value.subSequence(-1, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> value.subSequence(4, 3));
        assertThrows(IndexOutOfBoundsException.class, () -> value.subSequence(0, 7));
    }
}
