package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HtmlEscapeUtilTest {

    @Test
    void escapesElementTextCharacters() {
        // 요소 텍스트용 특수 문자만 변환하며 슬래시와 백틱은 그대로 둔다.
        assertEquals("&amp;&lt;&gt;&quot;&#39;/`", HtmlEscapeUtil.escapeText("&<>\"'/`"));
    }

    @Test
    void escapesAttributeCharactersIncludingSlashAndBacktick() {
        // 속성 값에서는 텍스트용 특수 문자 외에 슬래시와 백틱도 변환한다.
        assertEquals("&amp;&lt;&gt;&quot;&#39;&#47;&#96;", HtmlEscapeUtil.escapeAttribute("&<>\"'/`"));
    }

    @Test
    void returnsEmptyStringForNullAndEmptyInput() {
        // 두 출력 문맥 모두 누락된 값과 빈 값을 같은 빈 문자열로 처리한다.
        assertEquals("", HtmlEscapeUtil.escapeText(null));
        assertEquals("", HtmlEscapeUtil.escapeText(""));
        assertEquals("", HtmlEscapeUtil.escapeAttribute(null));
        assertEquals("", HtmlEscapeUtil.escapeAttribute(""));
    }

    @Test
    void leavesOriginalInputUnchanged() {
        String value = "원본 & /";

        // 같은 원본을 두 문맥에 출력해도 호출자가 가진 문자열은 바뀌지 않는다.
        assertEquals("원본 &amp; /", HtmlEscapeUtil.escapeText(value));
        assertEquals("원본 &amp; &#47;", HtmlEscapeUtil.escapeAttribute(value));
        assertEquals("원본 & /", value);
    }
}
