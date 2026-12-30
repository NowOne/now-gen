package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class StringByteUtilTest {
    /** 캐시 값이 없는 경우와 길이 0인 값을 구분하며 다국어 값은 UTF-8로 왕복한다. */
    @Test
    void preservesAbsentEmptyAndUnicodeValues() {
        assertNull(StringByteUtil.toBytes(null));
        assertNull(StringByteUtil.toStr(null));
        assertEquals("", StringByteUtil.toStr(StringByteUtil.toBytes("")));
        String text = "한글🔑";
        byte[] bytes = StringByteUtil.toBytes(text);
        assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), bytes);
        assertEquals(text, StringByteUtil.toStr(bytes));
    }
}
