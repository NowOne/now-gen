package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** 게시글 요약 도출 규칙을 검증한다. */
class CmsPostSummaryTest {

    @Test
    void 본문에서_태그를_제거하고_공백을_정규화한다() {
        assertEquals("본문 내용", CmsPostSummary.fromBody("<p>본문</p>\n<div>  내용  </div>"));
    }

    @Test
    void 본문이_짧으면_말줄임표를_붙이지_않는다() {
        assertEquals("짧은 본문", CmsPostSummary.fromBody("짧은 본문"));
    }

    @Test
    void 길이를_넘으면_말줄임표를_붙인다() {
        String body = "가".repeat(300);

        String summary = CmsPostSummary.fromBody(body);

        assertEquals(201, summary.length());
        assertTrue(summary.endsWith("…"));
        assertEquals("가".repeat(200) + "…", summary);
    }

    @Test
    void 본문이_비면_빈_문자열을_반환한다() {
        assertEquals("", CmsPostSummary.fromBody(null));
        assertEquals("", CmsPostSummary.fromBody("   "));
    }

    @Test
    void 태그가_닫히지_않으면_나머지를_보존하고_끝_공백은_길이에서_뺀다() {
        String text = "가".repeat(200);
        assertEquals(text, CmsPostSummary.fromBody(text + "<br>    <br>"));
        assertEquals("a b << c", CmsPostSummary.fromBody("<p>a</p> b <<  c"));
        assertEquals("<".repeat(200) + "…", CmsPostSummary.fromBody("<".repeat(2048)));
    }

    @Test
    void 경계에서_이모지의_앞쪽_서로게이트만_남기지_않는다() {
        String text = "가".repeat(199);
        assertEquals(text + "…", CmsPostSummary.fromBody(text + "😀"));
        assertEquals("가".repeat(198) + "😀…", CmsPostSummary.fromBody("가".repeat(198) + "😀x"));
    }
}
