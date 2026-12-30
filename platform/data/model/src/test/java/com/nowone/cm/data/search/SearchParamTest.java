package com.nowone.cm.data.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SearchParamTest {

    /** 기본 생성자와 빈 빌더로 만들면 페이징과 옵션의 기본값이 같고 검색·정렬 목록은 비어 있으며 수정할 수 없다. */
    @Test
    void createsIdenticalDefaultsWithConstructorAndBuilder() {
        for (SearchParam param :
                List.of(new SearchParam(), SearchParam.builder().build())) {
            assertEquals(0, param.getPage());
            assertEquals(10, param.getSize());
            assertEquals(-1, param.getOffset());
            assertEquals(-1, param.getLimit());
            assertFalse(param.isNeedPage());
            assertFalse(param.isOr());
            assertFalse(param.isAll());
            assertFalse(param.isOrigin());
            assertTrue(param.toRestSearchInput().getParams().isEmpty());
            assertTrue(param.getColumnList().isEmpty());
            assertTrue(param.getSortList().isEmpty());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> param.getColumnList().add(new SearchColumn("age")));
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> param.getSortList().add(new SearchSort("age")));
        }
    }

    @Test
    void buildCopiesBuilderState() {
        SearchParam.Builder builder = SearchParam.builder()
                .putParam("tenant", "alpha")
                .addColumn("age", "20", OpType.GE)
                .addSort("name", SortOrderType.ASC);

        SearchParam param = builder.build();

        builder.putParam("tenant", "beta").addColumn("age", "50", OpType.LE).addSort("createdAt", SortOrderType.DESC);

        assertEquals("alpha", param.getParam("tenant"));
        assertEquals(1, param.getColumnList().size());
        assertEquals(1, param.getSortList().size());
    }

    @Test
    void buildCopiesInputCollections() {
        Map<String, String> params = new HashMap<>(Map.of("tenant", "alpha"));
        List<SearchColumn> columns = new ArrayList<>(List.of(new SearchColumn("age", "20", OpType.GE)));
        List<SearchSort> sorts = new ArrayList<>(List.of(new SearchSort("name", SortOrderType.ASC)));

        SearchParam param = SearchParam.builder()
                .params(params)
                .columnList(columns)
                .sortList(sorts)
                .build();

        params.put("tenant", "beta");
        columns.add(new SearchColumn("age", "50", OpType.LE));
        sorts.add(new SearchSort("createdAt", SortOrderType.DESC));

        assertEquals("alpha", param.getParam("tenant"));
        assertEquals(1, param.getColumnList().size());
        assertEquals(1, param.getSortList().size());
    }

    @Test
    void preservesMultipleConditionsForSameColumn() {
        SearchParam param = SearchParam.builder()
                .addColumn("age", "20", OpType.GE)
                .addColumn("age", "50", OpType.LE)
                .build();

        assertEquals(2, param.getColumnList().size());
        assertEquals(OpType.GE, param.getColumnList().get(0).getOpType());
        assertEquals(OpType.LE, param.getColumnList().get(1).getOpType());
    }

    @Test
    void ignoresDuplicateColumnCondition() {
        SearchParam param = SearchParam.builder()
                .addColumn("age", "20", OpType.GE)
                .addColumn("age", "20", OpType.GE)
                .addColumn(new SearchColumn("age", "20", OpType.GE))
                .build();

        assertEquals(1, param.getColumnList().size());
    }

    /** 두 컬럼을 등록한 뒤 첫 컬럼의 방향을 바꾸면 우선순위가 유지되고 새 컬럼은 맨 뒤에 추가된다. */
    @Test
    void replacesSortInPlaceAndAppendsNewColumns() {
        SearchSort byNameDescending = new SearchSort("name", SortOrderType.DESC);
        SearchSort byAge = new SearchSort("age", SortOrderType.ASC);
        SearchSort byId = new SearchSort("id", SortOrderType.ASC);

        SearchParam param = SearchParam.builder()
                .addSort("name", SortOrderType.ASC)
                .addSort(byAge)
                .addSort(byNameDescending)
                .addSort(byId)
                .build();

        assertEquals(List.of(byNameDescending, byAge, byId), param.getSortList());
    }

    @Test
    void exposedCollectionsAreUnmodifiable() {
        SearchParam param = SearchParam.builder()
                .putParam("tenant", "alpha")
                .addColumn("age", "20", OpType.GE)
                .addSort("name", SortOrderType.ASC)
                .build();

        assertThrows(
                UnsupportedOperationException.class, () -> param.getColumnList().clear());
        assertThrows(
                UnsupportedOperationException.class, () -> param.getSortList().clear());
    }

    // ===== H-5: int/long keyword Object 보존 =====

    @Test
    void addColumnInt_shouldStoreAsIntegerObject_notString() {
        // H-5 최적화: int → String 변환 없이 Integer로 보존
        SearchParam param =
                SearchParam.builder().addColumn("age", 20, OpType.GE).build();

        Object keyword = param.getColumnList().get(0).getKeyword();
        assertEquals(Integer.class, keyword.getClass());
        assertEquals(20, keyword);
    }

    @Test
    void addColumnLong_shouldStoreAsLongObject_notString() {
        // H-5 최적화: long → String 변환 없이 Long으로 보존
        SearchParam param =
                SearchParam.builder().addColumn("size", 1024L, OpType.GE).build();

        Object keyword = param.getColumnList().get(0).getKeyword();
        assertEquals(Long.class, keyword.getClass());
        assertEquals(1024L, keyword);
    }
}
