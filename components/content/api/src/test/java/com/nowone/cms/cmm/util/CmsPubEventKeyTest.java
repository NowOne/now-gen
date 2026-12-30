package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** 기존 키 형식과 DB 컬럼 길이 경계를 검증한다. */
class CmsPubEventKeyTest {
    @Test
    void 예약과_즉시_형식은_유지된다() {
        assertEquals("content:123", CmsPubEventKey.build("content", 123L));
        assertEquals("content:immediate", CmsPubEventKey.build("content", null));
    }

    @Test
    void 백자_경계와_null을_검증한다() {
        assertTrue(CmsPubEventKey.isValidLength("a".repeat(100)));
        assertFalse(CmsPubEventKey.isValidLength("a".repeat(101)));
        assertFalse(CmsPubEventKey.isValidLength(null));
    }
}
