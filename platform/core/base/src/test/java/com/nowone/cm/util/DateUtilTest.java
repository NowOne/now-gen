package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DateUtilTest {

    private static final LocalDateTime REFERENCE = LocalDateTime.of(2026, 12, 2, 13, 0);

    @Test
    void preservesFixedFormatterConstants() {
        assertEquals("yyyy-MM-dd", DateUtil.YMD);
        assertEquals("yyyy-MM-dd HH:mm:ss", DateUtil.YMDHMS);
        assertEquals("yyyy-MM-dd'T'HH:mm:ssZ", DateUtil.YMDHMSZ);

        assertEquals("2026-12-02", DateUtil.toStr(REFERENCE, DateUtil.YMD_FMT));
        assertEquals(REFERENCE.toLocalDate(), LocalDate.parse("2026-12-02", DateUtil.YMD_FMT));
        assertEquals("2026-12-02 13:00:00", DateUtil.toStr(REFERENCE, DateUtil.YMDHMS_FMT));
        assertEquals(REFERENCE, DateUtil.toLocalDateTime("2026-12-02 13:00:00", DateUtil.YMDHMS_FMT));

        // 오프셋이 없는 LocalDateTime 대신 고정 오프셋을 사용하여 Z의 출력과 파싱을 확인한다.
        OffsetDateTime offsetDateTime = REFERENCE.atOffset(ZoneOffset.ofHours(9));
        String offsetText = "2026-12-02T13:00:00+0900";
        assertEquals(offsetText, offsetDateTime.format(DateUtil.YMDHMSZ_FMT));
        assertEquals(offsetDateTime, OffsetDateTime.parse(offsetText, DateUtil.YMDHMSZ_FMT));
    }

    @Test
    void roundTripsCustomPatternsIncludingAQuotedSuffix() {
        assertRoundTrip("yyyy-MM-dd HH:mm:ss", "2026-12-02 13:00:00");
        assertRoundTrip("dd/MM/yyyy HH:mm:ss", "02/12/2026 13:00:00");
        assertRoundTrip("yyyyMMdd'T'HHmmss'-report'", "20261202T130000-report");
    }

    @Test
    void producesTheSameEpochMillisForRepeatedUncachedPatternCalls() {
        String pattern = "yyyy/MM/dd HH:mm:ss'-epoch'";
        String text = "2026/12/02 13:00:00-epoch";
        long expected = REFERENCE.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        // 캐시를 경유하지 않는 오버로드도 동일한 사용자 패턴에 대해 같은 값을 반환한다.
        assertEquals(expected, DateUtil.toTimeMillis(text, pattern));
        assertEquals(expected, DateUtil.toTimeMillis(text, new String(pattern)));
    }

    @Test
    void rejectsInvalidPatternsWithIllegalArgumentException() {
        // 입력 문자열 파싱 오류가 아니라 닫히지 않은 인용부호로 패턴 생성 실패를 유도한다.
        String pattern = "yyyy-MM-dd'";
        assertThrowsExactly(IllegalArgumentException.class, () -> DateUtil.toStr(REFERENCE, pattern));
        assertThrowsExactly(IllegalArgumentException.class, () -> DateUtil.toLocalDateTime("", pattern));
        assertThrowsExactly(IllegalArgumentException.class, () -> DateUtil.toTimeMillis("", pattern));
    }

    @Test
    void rejectsNullPatternsWithNullPointerException() {
        // 같은 이름의 포매터 오버로드가 아닌 문자열 패턴 오버로드를 검증한다.
        String pattern = null;
        assertThrowsExactly(NullPointerException.class, () -> DateUtil.toStr(REFERENCE, pattern));
        assertThrowsExactly(NullPointerException.class, () -> DateUtil.toLocalDateTime("", pattern));
        assertThrowsExactly(NullPointerException.class, () -> DateUtil.toTimeMillis("", pattern));
    }

    private static void assertRoundTrip(String pattern, String expectedText) {
        String formatted = DateUtil.toStr(REFERENCE, pattern);
        assertEquals(expectedText, formatted);
        assertEquals(REFERENCE, DateUtil.toLocalDateTime(formatted, pattern));
    }
}
