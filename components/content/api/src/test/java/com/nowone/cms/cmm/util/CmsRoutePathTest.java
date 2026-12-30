package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 경로 정규화 순서와 로케일 저장 계약을 고정한다. */
class CmsRoutePathTest {

    @Test
    void 한글과_인코딩된_한글은_같은_경로다() {
        // 저장은 raw UTF-8 문자열이므로 표현이 달라도 같은 경로다.
        assertEquals("/한글", CmsRoutePath.normalizePath("/한글"));
        assertEquals("/한글", CmsRoutePath.normalizePath("/%ED%95%9C%EA%B8%80"));
    }

    @Test
    void 더하기는_공백으로_변환하지_않는다() {
        // 경로의 더하기는 폼 데이터의 공백과 다르다.
        assertEquals("/a+b", CmsRoutePath.normalizePath("/a+b"));
        assertEquals("/a+b", CmsRoutePath.normalizePath("/a%2Bb"));
    }

    @Test
    void 잘못된_인코딩은_전체_원문을_유지한다() {
        // 기존 fallback 계약은 일부만 디코딩하지 않고 원문 전체를 보존한다.
        assertEquals("/a%2Bb%", CmsRoutePath.normalizePath("/a%2Bb%"));
        assertEquals("/a%2G", CmsRoutePath.normalizePath("/a%2G"));
        assertEquals("/a%2", CmsRoutePath.normalizePath("/a%2"));
    }

    @Test
    void 탐색_세그먼트는_직전_세그먼트를_제거하고_루트를_넘지_않는다() {
        // 점 두 개는 문자열 삭제가 아닌 상위 경로 이동이며 점 하나는 현재 위치다.
        assertEquals("/b", CmsRoutePath.normalizePath("/a/../b"));
        assertEquals("/b", CmsRoutePath.normalizePath("/a/../../b"));
        assertEquals("/x", CmsRoutePath.normalizePath("/../x"));
        assertEquals("/a/b", CmsRoutePath.normalizePath("/a/./b"));
        assertEquals("/a..b", CmsRoutePath.normalizePath("/a..b"));
    }

    @Test
    void 슬래시를_정리하되_루트는_유지한다() {
        // 선행 슬래시를 보장하고 중복과 후행 슬래시만 정리한다.
        assertEquals("/a/b", CmsRoutePath.normalizePath("//a//b"));
        assertEquals("/a", CmsRoutePath.normalizePath("/a/"));
        assertEquals("/", CmsRoutePath.normalizePath("/"));
        assertEquals("/a/b", CmsRoutePath.normalizePath("a/b"));
        assertEquals("/a", CmsRoutePath.normalizePath("  /a/  "));
    }

    @Test
    void 디코딩_후_쿼리와_프래그먼트_및_호스트를_제거한다() {
        // 디코딩된 구분자도 쿼리와 프래그먼트로 해석해야 8단계 순서가 유지된다.
        assertEquals("/a", CmsRoutePath.normalizePath("http://host/a?x=1#f"));
        assertEquals("/a", CmsRoutePath.normalizePath("/a%3Fb"));
        assertEquals("/a", CmsRoutePath.normalizePath("/a#frag"));
        assertEquals("/a", CmsRoutePath.normalizePath("/a%23frag"));
    }

    @Test
    void 빈_입력은_루트가_아니라_유효하지_않은_경로다() {
        // 입력 부재와 명시적인 루트 경로를 구별한다.
        for (String path : new String[] {null, "", "   "}) {
            assertNull(CmsRoutePath.normalizePath(path));
            assertFalse(CmsRoutePath.isValidPath(path));
        }
        assertTrue(CmsRoutePath.isValidPath("/"));
    }

    @Test
    void 경로_길이는_정규화_결과의_삼백자가_경계다() {
        // DBML VARCHAR(300) 경계를 선행 슬래시를 포함해 검사한다.
        assertFalse(CmsRoutePath.isPathTooLong("/" + "a".repeat(299)));
        assertTrue(CmsRoutePath.isPathTooLong("/" + "a".repeat(300)));
        assertFalse(CmsRoutePath.isValidPath("/" + "a".repeat(300)));
    }

    @Test
    void 로케일은_소문자와_하이픈으로_정규화한다() {
        // 로케일 표현 차이는 동일한 저장값으로 수렴한다.
        assertEquals("ko-kr", CmsRoutePath.normalizeLocale("ko_KR"));
        assertEquals("ko", CmsRoutePath.normalizeLocale("KO"));
        assertEquals("en-us", CmsRoutePath.normalizeLocale("en-us"));
        assertEquals("ko", CmsRoutePath.normalizeLocale(" KO "));
        assertTrue(CmsRoutePath.isValidLocale("ko_KR"));
    }

    @Test
    void 빈_로케일과_잘못된_언어_태그는_거부한다() {
        // 언어는 영문자로 시작하고 빈 하위 태그를 허용하지 않는다.
        for (String locale : new String[] {null, "", "1ko", "-ko", "ko-", "ko--kr"}) {
            assertNull(CmsRoutePath.normalizeLocale(locale));
            assertFalse(CmsRoutePath.isValidLocale(locale));
        }
        // 형식은 맞아도 VARCHAR(10)을 초과하는 11자 값은 저장할 수 없다.
        assertFalse(CmsRoutePath.isValidLocale("abc-defghij"));
        assertFalse(CmsRoutePath.isValidLocale("abcd-efghijk"));
    }

    @Test
    void 길이_상수는_각_컬럼의_정의를_따른다() {
        // 경로와 로케일의 서로 다른 DBML 길이가 혼용되지 않아야 한다.
        assertEquals(300, CmsRoutePath.MAX_PATH_LENGTH);
        assertEquals(10, CmsRoutePath.MAX_LOCALE_LENGTH);
    }

    /** 첫 글자부터 인코딩된 경로와 0인 상·하위 자릿수도 해제하며 잘못된 첫 자릿수는 원문 전체를 보존한다. */
    @Test
    void decodesAdjacentBytesAndKeepsInvalidSequencesIntact() {
        assertEquals("/a@b", CmsRoutePath.normalizePath("%61%40b"));
        assertEquals("/a\nb", CmsRoutePath.normalizePath("a%0Ab"));
        assertEquals("/%41%G1", CmsRoutePath.normalizePath("%41%G1"));
        assertEquals("/%41%A", CmsRoutePath.normalizePath("%41%A"));
        assertEquals("/A/B", CmsRoutePath.normalizePath("%41/%42"));
    }

    /** 경로가 없으면 루트이고 프래그먼트가 먼저 온 경우 뒤쪽 쿼리까지 제외한다. */
    @Test
    void handlesEmptyPathAndLeadingDelimiters() {
        assertEquals("/", CmsRoutePath.normalizePath("?query"));
        assertEquals("/", CmsRoutePath.normalizePath("#fragment"));
        assertEquals("/a", CmsRoutePath.normalizePath("/a#fragment?query"));
        assertEquals("/", CmsRoutePath.normalizePath("https://host"));
        assertEquals("/a", CmsRoutePath.normalizePath("://host/a"));
    }

    /** 중복 슬래시 뒤에서 상위로 이동하면 마지막 실제 세그먼트만 제거하고 루트 위로 넘어가지 않는다. */
    @Test
    void skipsEmptySegmentsDuringParentTraversal() {
        assertEquals("/a/c", CmsRoutePath.normalizePath("/a/b///../c"));
        assertEquals("/c", CmsRoutePath.normalizePath("a/../../c"));
        assertEquals("/", CmsRoutePath.normalizePath(".."));
    }

    /** 저장 한도와 같은 정규화 경로 300자와 로케일 10자는 허용하고 빈 태그는 거부한다. */
    @Test
    void acceptsExactStorageLimits() {
        assertTrue(CmsRoutePath.isValidPath("a".repeat(299)));
        assertTrue(CmsRoutePath.isValidLocale("zh-Hant-TW"));
        assertNull(CmsRoutePath.normalizeLocale("   "));
    }
}
