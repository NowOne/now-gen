package com.nowone.cm.data.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SearchInputTest {

    @Test
    void convertsCurrentParamsWithoutDuplicatedJsonState() {
        SearchInput.Param input = new SearchInput.Param();
        input.addParam("tenant", "alpha");

        SearchParam result = input.toSearchParam();

        assertEquals("alpha", result.getParam("tenant"));
        assertEquals("alpha", input.getParam("tenant"));
    }

    /** 같은 키를 다시 등록하면 마지막 값을 읽고, 값이 null이면 빈 문자열을 반환한다. */
    @Test
    void readsLastParameterValueWithoutBuildingMap() {
        SearchInput.Param input = spy(new SearchInput.Param());
        input.addParam("tenant", "alpha");
        input.addParam("tenant", "beta");
        input.getParams().add(null);
        input.getParams().add(new SearchInput.Entry());

        assertEquals("beta", input.getParam("tenant"));
        assertNull(input.getParam("missing"));
        assertNull(input.getParam(null));

        input.addParam("tenant", null);
        assertEquals("", input.getParam("tenant"));
        verify(input, never()).getParamMap();
    }

    /**
     * 검색 조건으로 변환할 때 중복 키는 마지막 값을 사용하고 null 값은 빈 문자열로 바꿔야 한다.
     * null 항목과 키 없는 항목을 섞어 유효한 값만 임시 맵 없이 빌더에 전달되는지 확인한다.
     */
    @Test
    void convertsParametersWithoutBuildingIntermediateMap() {
        SearchInput.Param input = spy(new SearchInput.Param());
        input.addParam("scope", "all");
        input.getParams().add(null);
        input.getParams().add(new SearchInput.Entry());
        input.addParam("scope", "active");
        input.addParam("status", "open");
        input.addParam("status", null);

        SearchParam result = input.toSearchParam();

        assertEquals("active", result.getParam("scope"));
        assertEquals("", result.getParam("status"));
        assertNull(result.getParam(null));
        verify(input, never()).getParamMap();
        assertEquals(Map.of("scope", "active", "status", ""), input.getParamMap());
    }

    @Test
    void setParamsCopiesInputList() {
        SearchInput.Entry entry = new SearchInput.Entry();
        entry.setKey("tenant");
        entry.setValue("alpha");

        List<SearchInput.Entry> params = new ArrayList<>(List.of(entry));

        SearchInput.Param input = new SearchInput.Param();
        input.setParams(params);

        params.clear();

        assertEquals("alpha", input.toSearchParam().getParam("tenant"));
    }

    @Test
    void paramEntriesAreConvertedToMapAndNullKeyIsIgnored() {
        SearchInput.Entry valid = new SearchInput.Entry();
        valid.setKey("type");
        valid.setValue("admin");

        SearchInput.Entry nullKey = new SearchInput.Entry();
        nullKey.setValue("ignored");

        SearchInput.Param input = new SearchInput.Param();
        input.setParams(new ArrayList<>(List.of(valid, nullKey)));

        Map<String, String> paramMap = input.getParamMap();

        assertEquals(1, paramMap.size());
        assertEquals("admin", paramMap.get("type"));
        assertEquals("admin", input.getParam("type"));
    }

    @Test
    void nullParamsAndConditionListsBecomeEmpty() {
        SearchInput.Param input = new SearchInput.Param();
        input.setParams(null);
        input.setColumnList(null);
        input.setSortList(null);

        SearchParam result = input.toSearchParam();

        assertTrue(result.getColumnList().isEmpty());
        assertTrue(result.getSortList().isEmpty());
        assertTrue(input.getParamMap().isEmpty());
    }

    @Test
    void ignoresNullConditionElements() {
        SearchInput.Column column = new SearchInput.Column();
        column.setColumn("age");
        column.setKeyword("20");
        column.setOpType(OpType.GE);

        SearchInput.Sort sort = new SearchInput.Sort();
        sort.setColumn("name");
        sort.setOrder(SortOrderType.ASC);

        SearchInput.Param input = new SearchInput.Param();
        input.setColumnList(new ArrayList<>(List.of(column)));
        input.getColumnList().add(null);
        input.setSortList(new ArrayList<>(List.of(sort)));
        input.getSortList().add(null);

        SearchParam result = input.toSearchParam();

        assertEquals(1, result.getColumnList().size());
        assertEquals(1, result.getSortList().size());
    }
}
