package com.nowone.cm.data.persistence.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nowone.cm.data.persistence.impl.DefaultMapDataAdapter;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SearchUtil;
import com.nowone.cm.util.json.JsonUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

class AbstractLocalDataAdapterTest {

    /** 두 번째 조건에서 AND의 첫 불일치 또는 OR의 첫 일치가 나오면 세 번째 컬럼을 조회하지 않는다. */
    @ParameterizedTest
    @CsvSource({"false, yes, no, false", "true, no, yes, true"})
    void stopsAtDecisiveCondition(boolean isOr, String first, String second, boolean expected) {
        AbstractLocalDataAdapter<Map<String, Object>, String> adapter = spy(new DefaultMapDataAdapter());
        Map<String, Object> row = Map.of("first", first, "second", second);
        List<SearchColumn> conditions = List.of(
                new SearchColumn("first", "yes"), new SearchColumn("second", "yes"), new SearchColumn("third", "yes"));

        assertEquals(expected, adapter.searchWhere(row, conditions, isOr));
        verify(adapter).getValue(row, "first");
        verify(adapter).getValue(row, "second");
        verify(adapter, never()).getValue(row, "third");
    }

    /** 행에 적용할 조건 목록이 비어 있으면 AND는 참이고 OR는 거짓이다. */
    @Test
    void matchesEmptyConditionsOnlyForAnd() {
        AbstractLocalDataAdapter<Map<String, Object>, String> adapter = new DefaultMapDataAdapter();

        assertTrue(adapter.searchWhere(Map.of(), List.of(), false));
        assertFalse(adapter.searchWhere(Map.of(), List.of(), true));
    }

    /**
     * 두 조건에 모두 일치하거나 하나만 일치하거나 모두 불일치하는 행을 섞어 AND와 OR를 구분한다.
     * 한 행만 조회해도 페이지 전체 건수와 별도 건수 조회는 같은 조건에 일치하는 모든 행을 세어야 한다.
     */
    @ParameterizedTest
    @CsvSource({"false, both, 1", "true, first, 3"})
    void appliesSameConditionsToPageAndCount(boolean isOr, String firstKey, int expectedCount) {
        DefaultMapDataAdapter adapter = new DefaultMapDataAdapter(List.of(
                Map.of("key", "neither", "first", "no", "second", "no"),
                Map.of("key", "first", "first", "yes", "second", "no"),
                Map.of("key", "second", "first", "no", "second", "yes"),
                Map.of("key", "both", "first", "yes", "second", "yes")));
        SearchParam search = SearchParam.builder()
                .addColumn("first", "yes")
                .addColumn("second", "yes")
                .isOr(isOr)
                .limit(1)
                .build();

        PageResult<Map<String, Object>> page = adapter.listWithPage(search);

        assertEquals(1, page.getList().size());
        assertEquals(firstKey, page.getList().getFirst().get("key"));
        assertEquals(page.getList(), adapter.list(search));
        assertEquals(expectedCount, page.getTotalCount());
        assertEquals(expectedCount, adapter.count(search));
    }

    /**
     * 조건 없이 OR만 선택하면 빈 조건의 행별 판정을 건너뛰어야 한다.
     * 행이 있는 목록으로 조회해 전체 목록과 건수가 그대로 반환되는지 확인한다.
     */
    @Test
    void skipsFilteringWhenOrHasNoConditions() {
        AbstractLocalDataAdapter<Map<String, Object>, String> adapter = new DefaultMapDataAdapter();
        List<Map<String, Object>> rows = List.of(Map.of("key", "a"), Map.of("key", "b"));
        SearchParam search = SearchParam.builder().isOr(true).isAll(true).build();

        assertEquals(rows, adapter.list(rows, search));
        assertEquals(rows.size(), adapter.count(rows, search));
    }

    /**
     * 후보 하나와 비교할 행 세 개를 두어 IN과 NOT_IN 모두 조회당 한 번만 후보를 변환하는지 확인한다.
     * 같은 검색 조건으로 다시 조회할 때는 수정한 후보 목록을 반영해야 한다.
     */
    @ParameterizedTest
    @CsvSource({"IN, a, 2", "NOT_IN, b, 1"})
    void convertsCandidatesOncePerSearch(OpType operator, String firstKey, int updatedCount) {
        DefaultMapDataAdapter adapter =
                new DefaultMapDataAdapter(List.of(Map.of("key", "a"), Map.of("key", "b"), Map.of("key", "c")));
        AtomicInteger conversions = new AtomicInteger();
        List<Object> candidates = new ArrayList<>();
        candidates.add(new Object() {
            /** 후보를 문자열로 변환한 횟수를 기록하고 첫 행의 키를 반환한다. */
            @Override
            public String toString() {
                conversions.incrementAndGet();
                return "a";
            }
        });
        SearchParam search = SearchParam.builder()
                .addColumn("key", candidates, operator)
                .limit(1)
                .build();

        assertEquals(firstKey, adapter.list(search).getFirst().get("key"));
        assertEquals(1, conversions.get());

        candidates.add("b");
        assertEquals(updatedCount, adapter.count(search));
        assertEquals(2, conversions.get());
        assertEquals(updatedCount, adapter.listWithPage(search).getTotalCount());
        assertEquals(3, conversions.get());
    }

    /**
     * 같은 컬럼에 서로 다른 JSON 후보를 지정해 두 조건의 변환 결과가 섞이지 않는지 확인한다.
     * 두 조건을 모두 평가하는 행이 여러 개여도 각 JSON은 한 번만 파싱하고 제외 대상인 b를 뺀 a만 반환한다.
     */
    @Test
    void parsesEachMembershipConditionOnce() {
        DefaultMapDataAdapter adapter =
                new DefaultMapDataAdapter(List.of(Map.of("key", "a"), Map.of("key", "b"), Map.of("key", "c")));
        String included = "[\"a\",\"b\"]";
        String excluded = "[\"b\"]";
        SearchParam search = SearchParam.builder()
                .addColumn("key", included, OpType.IN)
                .addColumn("key", excluded, OpType.NOT_IN)
                .build();

        try (MockedStatic<JsonUtil> json = mockStatic(JsonUtil.class, CALLS_REAL_METHODS)) {
            assertEquals(List.of(Map.of("key", "a")), adapter.list(search));
            json.verify(() -> JsonUtil.toObjectList(included));
            json.verify(() -> JsonUtil.toObjectList(excluded));
        }
    }

    /**
     * 앞 조건에서 AND 또는 OR 결과가 결정되면 뒤의 JSON 후보를 파싱하지 않아야 한다.
     * 비교할 값이 없는 행도 IN과 NOT_IN 양쪽에서 후보 변환 없이 제외한다.
     */
    @Test
    void skipsUnusedMembershipCandidates() {
        DefaultMapDataAdapter adapter = new DefaultMapDataAdapter(List.of(Map.of("key", "a")));
        String keyword = "[\"a\"]";
        try (MockedStatic<JsonUtil> json = mockStatic(JsonUtil.class, CALLS_REAL_METHODS)) {
            assertEquals(
                    0,
                    adapter.count(SearchParam.builder()
                            .addColumn("key", "b")
                            .addColumn("key", keyword, OpType.IN)
                            .build()));
            assertEquals(
                    1,
                    adapter.count(SearchParam.builder()
                            .isOr(true)
                            .addColumn("key", "a")
                            .addColumn("key", keyword, OpType.NOT_IN)
                            .build()));
            for (OpType operator : List.of(OpType.IN, OpType.NOT_IN)) {
                SearchParam search = SearchParam.builder()
                        .addColumn("missing", keyword, operator)
                        .build();
                assertEquals(0, adapter.count(search));
            }
            json.verifyNoInteractions();
        }
    }

    /**
     * 검색 조건을 전달받는 하위 클래스가 원래 키워드를 읽을 수 있어야 한다.
     * 단일 숫자와 혼합 JSON, 잘못된 JSON을 사용해 행별 직접 판정과 준비된 조건의 결과도 비교한다.
     */
    @Test
    void preservesKeywordsAndDirectMembershipResults() {
        Map<String, Object> row = Map.of("key", "2");
        for (Object keyword : List.of(2L, "[null,true,2,2]", "[invalid", "[]")) {
            for (OpType operator : List.of(OpType.IN, OpType.NOT_IN)) {
                AbstractLocalDataAdapter<Map<String, Object>, String> adapter = spy(new DefaultMapDataAdapter());
                SearchColumn column = new SearchColumn("key", keyword, operator);
                SearchParam search = SearchParam.builder().addColumn(column).build();

                long count = adapter.count(List.of(row), search);

                assertEquals(SearchUtil.isWhere("2", keyword, operator) ? 1L : 0L, count);
                verify(adapter).searchWhere(row, column);
            }
        }
    }
}
