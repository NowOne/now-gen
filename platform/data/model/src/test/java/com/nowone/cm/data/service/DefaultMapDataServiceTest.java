package com.nowone.cm.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import com.nowone.cm.data.persistence.impl.DefaultMapDataAdapter;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

public class DefaultMapDataServiceTest {

    List<Map<String, Object>> dataList(List<Object[]> arrayList) {

        List<Map<String, Object>> dataList = new ArrayList<>();

        int index = 0;
        for (Object[] data : arrayList) {
            Map<String, Object> map = getMap(index, data);

            dataList.add(map);
            index++;
        }

        return dataList;
    }

    Map<String, Object> getMap(int index, Object[] data) {
        Map<String, Object> map = new HashMap<>();
        map.put("key", "key_" + index);
        map.put("name", data[0]);
        map.put("age", data[1]);
        map.put("year", data[2]);
        map.put("weight", data[3]);

        return map;
    }

    List<Map<String, Object>> testData() {

        List<Object[]> arrayList = new ArrayList<>();

        arrayList.add(new Object[] {"이기자", 20, 1974L, 30.0});
        arrayList.add(new Object[] {"이상민", 30, 2974L, 30.1});
        arrayList.add(new Object[] {"김기자", 40, 3974L, 40.0});
        arrayList.add(new Object[] {"김기상", 50, 4974L, 50.2});
        arrayList.add(new Object[] {"박기라", 20, 5974L, 60.0});
        arrayList.add(new Object[] {"박상자", 70, 6974L, 70.0});
        arrayList.add(new Object[] {"이기상", 80, 7974L, 80.3});
        arrayList.add(new Object[] {"이승리", 90, 8974L, 90.0});
        arrayList.add(new Object[] {"이풀립", 20, 9974L, 30.0});
        arrayList.add(new Object[] {"이민지", 75, 10974L, 40.3});
        arrayList.add(new Object[] {"이행복", 86, 11974L, 60.0});
        arrayList.add(new Object[] {"이기쁨", 92, 12974L, 60.0});
        arrayList.add(new Object[] {"이상자", 33, 13974L, 70.7});
        arrayList.add(new Object[] {"이바다", 55, 14974L, 60.0});

        return dataList(arrayList);
    }

    DefaultMapDataAdapter getService() {
        return new DefaultMapDataAdapter("key", testData());
    }

    @Test
    public void test_get() {
        DefaultMapDataAdapter dataService = getService();

        String key = "key_2";
        Map<String, Object> map = dataService.get(key);

        assertEquals(key, dataService.getKey(map));
    }

    @Test
    public void test_add() {
        DefaultMapDataAdapter dataService = getService();

        int index = 15;
        Map<String, Object> map = getMap(index, new Object[] {"이기자2", 20, 1974L, 30.0});
        dataService.add(map);

        String key = "key_" + index;
        Map<String, Object> savedMap = dataService.get(key);

        assertEquals(key, dataService.getKey(savedMap));
    }

    @Test
    public void test_save_adds_new_data_and_edits_existing_data() {
        DefaultMapDataAdapter dataService = getService();
        Map<String, Object> newData = getMap(15, new Object[] {"신규", 20, 2026L, 50.0});

        dataService.save(newData);
        assertEquals(15, dataService.countAll());

        newData.put("name", "수정");
        dataService.save(newData);

        assertEquals(15, dataService.countAll());
        assertEquals("수정", dataService.get("key_15").get("name"));
    }

    @Test
    public void test_add_rejects_duplicate_key() {
        DefaultMapDataAdapter dataService = getService();

        assertThrows(
                IllegalStateException.class, () -> dataService.add(testData().get(0)));
    }

    /** 사용자 지정 ID를 역순으로 적재한 뒤 원본 행을 수정해도 입력 순서와 적재 당시 값이 보존된다. */
    @Test
    void constructorIndexesDetachedRowsInInputOrder() {
        Map<String, Object> first = new HashMap<>(Map.of("id", "b", "name", "before"));
        Map<String, Object> second = Map.of("id", "a");

        DefaultMapDataAdapter adapter = new DefaultMapDataAdapter("id", List.of(first, second));
        first.put("id", "changed");
        first.put("name", "after");

        Map<String, Object> expectedFirst = Map.of("id", "b", "name", "before");
        assertEquals(expectedFirst, adapter.get("b"));
        assertEquals(List.of(expectedFirst, second), adapter.listAll());
    }

    @Test
    void constructorRejectsDuplicateConfiguredId() {
        // 일반 key 필드가 달라도 설정한 id 필드가 같으면 초기 적재를 거부한다.
        List<Map<String, Object>> rows =
                List.of(Map.of("key", "first", "id", "same"), Map.of("key", "last", "id", "same"));

        assertThrows(IllegalStateException.class, () -> new DefaultMapDataAdapter("id", rows));
    }

    @Test
    void duplicateDuringReplacePreservesExistingRowsAndOrder() {
        DefaultMapDataAdapter adapter = getService();
        List<Map<String, Object>> before = adapter.listAll();
        // 입력 끝에서 중복이 발견돼도 앞서 읽은 새 행과 변경 값이 반영되면 안 된다.
        List<Map<String, Object>> rows = List.of(
                Map.of("key", "key_0", "name", "수정"), Map.of("key", "new"), Map.of("key", "key_0", "name", "중복"));

        assertThrows(IllegalStateException.class, () -> adapter.replace(rows));
        assertEquals(before, adapter.listAll());
    }

    @Test
    void replaceAllowsExistingIdsInNewOrder() {
        DefaultMapDataAdapter adapter = getService();
        // 새 목록 안에서 유일하면 기존 ID도 다른 값과 순서로 다시 사용할 수 있다.
        List<Map<String, Object>> rows = List.of(Map.of("key", "key_2", "name", "교체"), Map.of("key", "key_0"));

        adapter.replace(rows);

        assertEquals(rows, adapter.listAll());
    }

    @Test
    public void test_edit() {
        DefaultMapDataAdapter dataService = getService();

        int index = 8;
        Map<String, Object> map = getMap(index, new Object[] {"이기리", 20, 1999L, 88.0});
        map.remove("name");
        map.remove("age");
        dataService.edit(map);

        String key = "key_" + index;
        Map<String, Object> savedMap = dataService.get(key);

        assertEquals(1999L, savedMap.get("year"));
    }

    @Test
    public void test_edit_rejects_unknown_key() {
        DefaultMapDataAdapter dataService = getService();
        Map<String, Object> unknown = getMap(99, new Object[] {"없음", 20, 2026L, 50.0});

        assertThrows(NoSuchElementException.class, () -> dataService.edit(unknown));
    }

    @Test
    public void test_remove() {
        DefaultMapDataAdapter dataService = getService();

        int index = 8;
        String key = "key_" + index;
        dataService.remove(key);

        Map<String, Object> savedMap = dataService.get(key);

        assertNull(savedMap);
    }

    @Test
    public void test_remove_unknown_key_is_idempotent() {
        DefaultMapDataAdapter dataService = getService();

        dataService.remove("unknown");

        assertEquals(14, dataService.countAll());
    }

    @Test
    public void test_countAll() {
        DefaultMapDataAdapter dataService = getService();

        long count = dataService.countAll();

        assertEquals(14, count);
    }

    @Test
    public void test_count_without_search_condition() {
        DefaultMapDataAdapter dataService = getService();

        assertEquals(14, dataService.count(SearchParam.builder().build()));
    }

    /** 정렬과 페이지 범위만 지정하면 전체 목록을 복사하지 않고 저장된 행 수를 반환한다. */
    @Test
    void countsWithoutListingRowsWhenOnlySortAndPageAreSpecified() {
        DefaultMapDataAdapter adapter = spy(getService());
        SearchParam search = SearchParam.builder()
                .addSort("name", SortOrderType.ASC)
                .offset(100)
                .limit(1)
                .build();

        assertEquals(14, adapter.count(search));
        adapter.clear();
        assertEquals(0, adapter.count(search));
        verify(adapter, never()).listAll();
    }

    @Test
    public void test_countSearch() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("name", "이기자");

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        long count = dataService.count(sp);

        assertEquals(1, count);
    }

    /** 삽입 순서와 다른 순번으로 전체·필터 조회를 정렬해도 저장된 행의 순서와 동순위 행의 상대 순서는 유지된다. */
    @Test
    void sortingSearchResultsPreservesSourceAndTieOrder() {
        Map<String, Object> last = Map.of("key", "a", "group", "keep", "rank", 2);
        Map<String, Object> excluded = Map.of("key", "b", "group", "skip", "rank", 0);
        Map<String, Object> firstTie = Map.of("key", "c", "group", "keep", "rank", 1);
        Map<String, Object> secondTie = Map.of("key", "d", "group", "keep", "rank", 1);
        List<Map<String, Object>> rows = List.of(last, excluded, firstTie, secondTie);
        DefaultMapDataAdapter adapter = new DefaultMapDataAdapter(rows);

        SearchParam.Builder sorted = SearchParam.builder().isAll(true).addSort("rank", SortOrderType.ASC);
        assertEquals(List.of(excluded, firstTie, secondTie, last), adapter.list(sorted.build()));
        assertEquals(
                List.of(firstTie, secondTie, last),
                adapter.list(sorted.addColumn("group", "keep").build()));
        assertEquals(rows, adapter.listAll());
    }

    @Test
    public void test_searchStringEqual() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("name", "이기자");

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(1, resultList.size());
    }

    @Test
    public void test_searchLikeStart() {
        DefaultMapDataAdapter dataService = getService();

        // SearchColumn sc = new SearchColumn("name", "이기%", OpType.LIKE);
        SearchColumn sc = new SearchColumn("name", "이기", OpType.LIKE_LAST);

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(3, resultList.size());
    }

    @Test
    public void test_searchLikeEnd() {
        DefaultMapDataAdapter dataService = getService();

        // SearchColumn sc = new SearchColumn("name", "%기자", OpType.LIKE);
        SearchColumn sc = new SearchColumn("name", "기자", OpType.LIKE_FIRST);

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(2, resultList.size());
    }

    @Test
    public void test_searchLikeBoth() {
        DefaultMapDataAdapter dataService = getService();

        // SearchColumn sc = new SearchColumn("name", "%기%", OpType.LIKE);
        SearchColumn sc = new SearchColumn("name", "기", OpType.LIKE_BOTH);

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(6, resultList.size());
    }

    @Test
    public void test_searchMulti() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("name", "이%", OpType.LIKE);
        SearchColumn sc2 = new SearchColumn("name", "%자", OpType.LIKE);

        SearchParam sp = new SearchParam.Builder().addColumn(sc).addColumn(sc2).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(2, resultList.size());
    }

    @Test
    public void test_searchLongEqual() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("age", "20");

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(3, resultList.size());
    }

    @Test
    public void test_searchLongRange() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("age", "20", OpType.GE);
        SearchColumn sc2 = new SearchColumn("age", "50", OpType.LE);

        SearchParam sp = new SearchParam.Builder().addColumn(sc).addColumn(sc2).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(7, resultList.size());
    }

    @Test
    public void test_searchDoubleEqual() {
        DefaultMapDataAdapter dataService = getService();

        SearchColumn sc = new SearchColumn("weight", "30.0");

        SearchParam sp = new SearchParam.Builder().addColumn(sc).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(2, resultList.size());
    }

    @Test
    public void test_paging() {
        DefaultMapDataAdapter dataService = getService();

        SearchParam sp = new SearchParam.Builder().page(3).size(3).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(3, resultList.size());
    }

    @Test
    public void test_paging_is_zero_based() {
        DefaultMapDataAdapter dataService = getService();
        SearchParam sp = SearchParam.builder().page(1).size(3).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals("key_3", resultList.get(0).get("key"));
    }

    @Test
    public void test_invalid_paging_uses_default_values() {
        DefaultMapDataAdapter dataService = getService();
        SearchParam invalidOffset = SearchParam.builder().page(-1).size(3).build();
        SearchParam invalidSize = SearchParam.builder().page(0).size(0).build();

        List<Map<String, Object>> offsetResult = dataService.list(invalidOffset);
        List<Map<String, Object>> sizeResult = dataService.list(invalidSize);

        assertEquals(3, offsetResult.size());
        assertEquals("key_0", offsetResult.get(0).get("key"));
        assertEquals(10, sizeResult.size());
    }

    @Test
    public void test_listWithPaging() {
        DefaultMapDataAdapter dataService = getService();

        SearchParam sp = new SearchParam.Builder().page(3).size(3).build();

        PageResult<Map<String, Object>> pageResult = dataService.listWithPage(sp);

        assertEquals(3, pageResult.getList().size());
    }

    @Test
    public void test_offset() {
        DefaultMapDataAdapter dataService = getService();

        SearchParam sp = new SearchParam.Builder().offset(3).limit(3).build();

        List<Map<String, Object>> resultList = dataService.list(sp);

        assertEquals(3, resultList.size());
    }

    @Test
    public void testLocalPageContractUsesZeroBasedPagesRegardlessOfNeedPage() {
        DefaultMapDataAdapter defaultMapDataAdapter = pageContractAdapter();
        List<List<Integer>> expectedIds = List.of(List.of(1, 2), List.of(3, 4), List.of(5), List.of());

        // needPage는 접근자의 offset/limit 계산 여부만 바꾼다. 로컬 공개 조회는 두 경우 모두 페이지를 자른다.
        for (boolean needPage : new boolean[] {false, true}) {
            for (int page = 0; page < expectedIds.size(); page++) {
                SearchParam searchParam = SearchParam.builder()
                        .page(page)
                        .size(2)
                        .needPage(needPage)
                        .addSort("id", SortOrderType.ASC)
                        .build();

                // 요청 접근자의 값과 실제 반환 행을 구분한다. 마지막 페이지 다음에는 빈 목록이 반환된다.
                assertEquals(needPage ? page * 2 : -1, searchParam.getOffset());
                assertEquals(needPage ? 2 : -1, searchParam.getLimit());
                assertLocalPageContract(defaultMapDataAdapter, searchParam, expectedIds.get(page), page, 2);
            }
        }
    }

    @Test
    public void testLocalPageContractExplicitOffsetOverridesConflictingPage() {
        DefaultMapDataAdapter defaultMapDataAdapter = pageContractAdapter();
        List<Integer> offsets = List.of(0, 3);
        List<List<Integer>> expectedIds = List.of(List.of(1, 2), List.of(4, 5));

        // page=2의 계산 시작점 4와 충돌하는 offset을 사용한다. 3은 크기 2의 배수가 아니다.
        for (boolean needPage : new boolean[] {false, true}) {
            for (int index = 0; index < offsets.size(); index++) {
                int offset = offsets.get(index);
                SearchParam searchParam = SearchParam.builder()
                        .page(2)
                        .size(2)
                        .offset(offset)
                        .limit(2)
                        .needPage(needPage)
                        .addSort("id", SortOrderType.ASC)
                        .build();

                // 행은 정확한 offset에서 자르지만 응답 번호는 offset / limit의 정수 몫이다.
                assertEquals(offset, searchParam.getOffset());
                assertEquals(2, searchParam.getLimit());
                assertLocalPageContract(defaultMapDataAdapter, searchParam, expectedIds.get(index), offset / 2, 2);
            }
        }
    }

    @Test
    public void testLocalPageContractIsAllBypassesPagingRegardlessOfNeedPage() {
        DefaultMapDataAdapter defaultMapDataAdapter = pageContractAdapter();

        // 무페이징은 needPage=false가 아니라 isAll=true로 선택된다. 충돌하는 페이지와 offset도 무시한다.
        for (boolean needPage : new boolean[] {false, true}) {
            SearchParam searchParam = SearchParam.builder()
                    .page(2)
                    .size(2)
                    .offset(3)
                    .limit(2)
                    .needPage(needPage)
                    .isAll(true)
                    .addSort("id", SortOrderType.ASC)
                    .build();

            assertEquals(3, searchParam.getOffset());
            assertEquals(2, searchParam.getLimit());
            assertLocalPageContract(defaultMapDataAdapter, searchParam, List.of(1, 2, 3, 4, 5), 0, 5);
        }
    }

    /** 비교 대상과 동일한 ID 1~5를 사용하며 각 조회에서 ID 오름차순을 명시한다. */
    private DefaultMapDataAdapter pageContractAdapter() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int id = 1; id <= 5; id++) {
            rows.add(Map.<String, Object>of("key", Integer.toString(id), "id", id));
        }
        return new DefaultMapDataAdapter("key", rows);
    }

    /** 내부 슬라이스 메서드 대신 두 공개 진입점에서 실제 행과 응답 메타데이터를 함께 검증한다. */
    private void assertLocalPageContract(
            DefaultMapDataAdapter defaultMapDataAdapter,
            SearchParam searchParam,
            List<Integer> expectedIds,
            int expectedPage,
            int expectedSize) {
        List<Map<String, Object>> rows = defaultMapDataAdapter.list(searchParam);
        PageResult<Map<String, Object>> pageResult = defaultMapDataAdapter.listWithPage(searchParam);

        assertEquals(expectedIds, rows.stream().map(row -> row.get("id")).toList());
        assertEquals(
                expectedIds,
                pageResult.getList().stream().map(row -> row.get("id")).toList());
        assertEquals(expectedPage, pageResult.getPage());
        assertEquals(expectedSize, pageResult.getSize());
        // 전체 건수는 빈 페이지에서도 5이며, 전체 페이지 수는 응답 크기에 따라 계산한다.
        assertEquals(5L, pageResult.getTotalCount());
        assertEquals((5 + expectedSize - 1) / expectedSize, pageResult.getTotalPages());
    }

    @Test
    public void test_returned_data_does_not_expose_internal_state() {
        DefaultMapDataAdapter dataService = getService();

        Map<String, Object> found = dataService.get("key_0");
        found.put("name", "외부 수정");
        dataService.listAll().get(0).put("name", "목록 수정");

        assertFalse("외부 수정".equals(dataService.get("key_0").get("name")));
        assertFalse("목록 수정".equals(dataService.get("key_0").get("name")));
    }

    @Test
    public void test_listAll_returns_detached_snapshot() {
        DefaultMapDataAdapter dataService = getService();
        List<Map<String, Object>> snapshot = dataService.listAll();

        // 반환된 맵을 수정해도 내부 데이터는 그대로여야 한다.
        snapshot.get(0).put("name", "스냅샷 수정");
        assertEquals("이기자", dataService.get("key_0").get("name"));

        // 내부 데이터를 수정해도 이미 반환된 목록에는 반영되지 않아야 한다.
        dataService.edit(getMap(0, new Object[] {"내부 수정", 20, 1974L, 30.0}));

        assertEquals("내부 수정", dataService.get("key_0").get("name"));
        assertEquals("스냅샷 수정", snapshot.get(0).get("name"));
    }

    @Test
    public void test_list_result_maps_are_detached_copies() {
        DefaultMapDataAdapter dataService = getService();
        List<Map<String, Object>> resultList =
                dataService.list(SearchParam.builder().build());

        // 목록의 원소 맵은 예외 없이 수정할 수 있고, 내부 데이터에는 반영되지 않는다.
        resultList.get(0).put("name", "목록 수정");

        assertEquals("이기자", dataService.get("key_0").get("name"));
    }

    @Test
    public void test_listWithPage_result_maps_are_detached_copies() {
        DefaultMapDataAdapter dataService = getService();
        PageResult<Map<String, Object>> pageResult =
                dataService.listWithPage(SearchParam.builder().page(0).size(3).build());

        // 페이지로 반환된 원소 맵도 수정할 수 있고, 내부 데이터에는 반영되지 않는다.
        pageResult.getList().get(0).put("name", "페이지 수정");

        assertEquals("이기자", dataService.get("key_0").get("name"));
    }
}
