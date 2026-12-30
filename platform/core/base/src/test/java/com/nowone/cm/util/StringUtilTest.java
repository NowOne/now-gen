package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StringUtilTest {

    /**
     * 비어 있지 않은 목록은 두 오버로드를 모두 거치므로 빈 목록 검사가 한 번만 실행되는지 확인한다.
     * 빈 문자열을 중간에 넣어 기본 쉼표와 원래 항목 순서가 유지되는지도 검증한다.
     */
    @Test
    void checksListOnceWhenJoiningWithDefaultDelimiter() {
        List<String> values = spy(new ArrayList<>(List.of("b", "", "a")));

        assertEquals("b,,a", StringUtil.toStr(values));
        verify(values).isEmpty();
    }

    /**
     * 결합할 항목이 없는 경우를 나타내는 null과 빈 목록은 구분자 지정 여부에 관계없이 null을 반환해야 한다.
     */
    @Test
    void returnsNullForMissingOrEmptyLists() {
        assertNull(StringUtil.toStr(null));
        assertNull(StringUtil.toStr(List.of()));
        assertNull(StringUtil.toStr(null, "|"));
        assertNull(StringUtil.toStr(List.of(), "|"));
    }

    /**
     * 여러 문자로 된 구분자를 지정해도 항목 안의 공백을 유지하고 항목 사이에만 구분자를 넣어야 한다.
     */
    @Test
    void preservesValuesWhenJoiningWithCustomDelimiter() {
        assertEquals(" a ::b", StringUtil.toStr(List.of(" a ", "b"), "::"));
    }
}
