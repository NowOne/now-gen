package com.nowone.cm.data.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SearchUtilTest {

    /** 소수와 long 범위를 넘는 값은 정수 변환 예외를 만들지 않고 원래 정밀도로 비교한다. */
    @Test
    void comparesDecimalsWithoutProbingForExactLong() {
        BigDecimal fraction = new BigDecimal("1.000000000000000001") {
            @Override
            public long longValueExact() {
                throw new AssertionError("소수 비교에 정수 변환을 시도했다.");
            }
        };
        assertTrue(SearchUtil.isWhere(1L, fraction, OpType.LT));
        assertTrue(SearchUtil.compare(fraction, BigDecimal.ONE) > 0);
        BigInteger large = BigInteger.ONE.shiftLeft(80);
        assertTrue(SearchUtil.compare(large, large.add(BigInteger.ONE)) < 0);
        assertEquals(0, SearchUtil.compare(large, new BigDecimal(large)));
    }

    @Test
    void comparesDifferentNumericTypesByNumericValue() {
        assertTrue(SearchUtil.compare(10, 2L) > 0);
        assertEquals(0, SearchUtil.compare(10, 10.0));
        assertEquals(0, SearchUtil.compare(new BigDecimal("10.00"), 10L));
    }

    @Test
    void comparesNumericSearchValuesAcrossTypes() {
        assertTrue(SearchUtil.isWhere(new BigDecimal("10.00"), "10", OpType.EQUAL));
        assertTrue(SearchUtil.isWhere(10, "9.5", OpType.GT));
        assertFalse(SearchUtil.isWhere(2L, "10", OpType.GE));
    }

    /** long 경계 양쪽의 정수와 미세한 소수 차이를 구별하고, null 키워드는 기존처럼 0과 일치해야 한다. */
    @Test
    void preservesNumericKeywordPrecisionAndNullDefault() {
        assertTrue(SearchUtil.isWhere(Long.MAX_VALUE - 1, Long.MAX_VALUE, OpType.LT));
        assertTrue(SearchUtil.isWhere(
                Long.MAX_VALUE, BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE), OpType.LT));
        assertTrue(SearchUtil.isWhere(1, new BigDecimal("1.000000000000000001"), OpType.LT));
        assertTrue(SearchUtil.isWhere(new BigDecimal("0.1"), 0.1f, OpType.EQUAL));
        assertTrue(SearchUtil.isWhere(0, null, OpType.EQUAL));
    }

    /** 소수 자릿수가 다른 같은 값의 비교에서 BigDecimal 키워드를 문자열로 변환하지 않아야 한다. */
    @Test
    void comparesDecimalKeywordWithoutStringConversion() {
        AtomicInteger conversions = new AtomicInteger();
        BigDecimal keyword = new BigDecimal("1.250") {
            /** 실제 문자열 표현을 유지하면서 키워드의 문자열 변환 횟수를 기록한다. */
            @Override
            public String toString() {
                conversions.incrementAndGet();
                return super.toString();
            }
        };

        assertTrue(SearchUtil.isWhere(new BigDecimal("1.25"), keyword, OpType.EQUAL));
        assertEquals(0, conversions.get());
    }

    /**
     * 실제 불리언과 앞뒤 공백, 대소문자가 섞인 문자열을 같은 값으로 검색할 수 있어야 한다.
     * 참과 거짓 양쪽에서 일치와 불일치 연산이 서로 반대 결과를 내는지 확인한다.
     */
    @Test
    void comparesExplicitBooleanKeywords() {
        for (boolean expected : new boolean[] {true, false}) {
            String text = expected ? " TrUe " : "\tFaLsE\n";
            for (Object keyword : List.of(expected, text)) {
                assertTrue(SearchUtil.isWhere(expected, keyword, OpType.EQUAL));
                assertFalse(SearchUtil.isWhere(expected, keyword, OpType.NOT_EQUAL));
                assertFalse(SearchUtil.isWhere(!expected, keyword, OpType.EQUAL));
                assertTrue(SearchUtil.isWhere(!expected, keyword, OpType.NOT_EQUAL));
            }
        }
    }

    /**
     * null, 공백, Y/N, 숫자와 false의 s를 유사 문자로 바꾼 입력은 불리언 검색어로 인정하지 않는다.
     * 잘못된 입력을 거짓으로 해석하지 않도록 일치와 불일치 검색 모두에서 제외되는지 확인한다.
     */
    @Test
    void rejectsUndefinedBooleanKeywordsForBothOperators() {
        for (Object keyword : new Object[] {null, "", " ", "Y", "N", 0, 1, "fal\u017Fe"}) {
            assertFalse(SearchUtil.isWhere(false, keyword, OpType.EQUAL));
            assertFalse(SearchUtil.isWhere(true, keyword, OpType.EQUAL));
            assertFalse(SearchUtil.isWhere(false, keyword, OpType.NOT_EQUAL));
            assertFalse(SearchUtil.isWhere(true, keyword, OpType.NOT_EQUAL));
        }
    }

    /** 목록, JSON 배열, 단일 숫자 키워드에서 문자열로 같은 값은 IN에, 다른 값은 NOT_IN에 일치한다. */
    @Test
    void matchesMembershipAcrossKeywordFormats() {
        for (Object keyword : List.of(List.of(2), "[2]", 2L)) {
            assertTrue(SearchUtil.isWhere("2", keyword, OpType.IN));
            assertFalse(SearchUtil.isWhere("2", keyword, OpType.NOT_IN));
            assertFalse(SearchUtil.isWhere("3", keyword, OpType.IN));
            assertTrue(SearchUtil.isWhere("3", keyword, OpType.NOT_IN));
        }
    }

    /** Java 목록과 JSON 배열에 섞인 null과 논리값은 각각 문자열 "null"과 "true"로 검색된다. */
    @Test
    void matchesStringValuesOfMixedListElements() {
        for (Object keyword : List.of(Arrays.asList(null, true), "[null,true]")) {
            assertTrue(SearchUtil.isWhere("null", keyword, OpType.IN));
            assertTrue(SearchUtil.isWhere("true", keyword, OpType.IN));
            assertTrue(SearchUtil.isWhere("false", keyword, OpType.NOT_IN));
        }
    }

    /** 빈 목록과 해석할 수 없는 키워드에서는 IN이 거짓이고 NOT_IN이 참이며, 대상 값이 null이면 둘 다 거짓이다. */
    @Test
    void handlesEmptyKeywordsAndNullValuesInMembershipChecks() {
        for (Object keyword : new Object[] {List.of(), null, " ", "[]", "null", "[invalid"}) {
            assertFalse(SearchUtil.isWhere("2", keyword, OpType.IN));
            assertTrue(SearchUtil.isWhere("2", keyword, OpType.NOT_IN));
        }

        assertFalse(SearchUtil.isWhere(null, List.of("null"), OpType.IN));
        assertFalse(SearchUtil.isWhere(null, List.of("null"), OpType.NOT_IN));
    }

    /**
     * 문자열이 아닌 키워드의 변환 횟수를 기록해 한 행을 판정할 때 변환이 한 번만 일어나는지 확인한다.
     * 변환 결과에 양끝 와일드카드를 넣어 문자열 내부의 일치 여부도 검증한다.
     */
    @Test
    void convertsLikeKeywordOncePerComparison() {
        AtomicInteger conversions = new AtomicInteger();
        Object keyword = new Object() {
            /** 문자열 변환 횟수를 기록하고 검색 대상의 중간 부분과 일치하는 패턴을 반환한다. */
            @Override
            public String toString() {
                conversions.incrementAndGet();
                return "%bc%";
            }
        };

        assertTrue(SearchUtil.isWhere("abcd", keyword, OpType.LIKE));
        assertEquals(1, conversions.get());
    }

    /**
     * null 키워드를 문자 그대로의 "null"과 구분하고, 단독 와일드카드가 빈 문자열에는 일치하되
     * null 대상에는 일치하지 않는지 확인한다.
     */
    @Test
    void distinguishesNullFromTextInLikeSearch() {
        assertFalse(SearchUtil.isWhere("null", null, OpType.LIKE));
        assertTrue(SearchUtil.isWhere("null", "null", OpType.LIKE));
        assertFalse(SearchUtil.isWhere(null, "%", OpType.LIKE));
        assertTrue(SearchUtil.isWhere("", "%", OpType.LIKE));
    }

    /** 끝에 %가 있는 접두 패턴은 첫 조각이 맨 앞에 있고 나머지 조각이 겹치지 않고 순서대로 나타나야 한다. */
    @Test
    void matchesPrefixBeforeScanningRemainingLikeParts() {
        assertTrue(SearchUtil.isWhere("abxxcdyyef", "ab%%cd%ef%", OpType.LIKE));
        assertTrue(SearchUtil.isWhere("ab", "ab%%", OpType.LIKE));
        assertFalse(SearchUtil.isWhere("xabcd", "ab%cd%", OpType.LIKE));
        assertFalse(SearchUtil.isWhere("abc", "ab%bc%", OpType.LIKE));
    }

    /** 양끝 또는 중간에 %가 있는 로컬 패턴은 첫 조각의 위치가 자유롭고 연속된 %는 빈 구간도 허용한다. */
    @Test
    void scansUnanchoredLikePartsInOrder() {
        assertTrue(SearchUtil.isWhere("xabcdz", "ab%cd", OpType.LIKE));
        assertTrue(SearchUtil.isWhere("xabcdz", "%ab%%cd%", OpType.LIKE));
        assertTrue(SearchUtil.isWhere("", "%%%", OpType.LIKE));
        assertFalse(SearchUtil.isWhere("xcdabz", "%ab%cd%", OpType.LIKE));
    }
}
