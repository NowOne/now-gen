package com.nowone.cm.data.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class RestSearchContractTest {

    @Test
    void keepsDefaultSearchValues() {
        SearchInput.Param input = SearchParam.builder().build().toRestSearchInput();

        // 페이징 미지정 상태와 빈 옵션·조건·정렬이 전송 과정에서 바뀌지 않아야 한다.
        assertTrue(input.getParams().isEmpty());
        assertTrue(input.getColumnList().isEmpty());
        assertTrue(input.getSortList().isEmpty());
        assertFalse(input.isNeedPage());
        assertFalse(input.isOr());
        assertFalse(input.isAll());
        assertEquals(-1, input.getOffset());
        assertEquals(-1, input.getLimit());
        assertEquals(0, input.getPage());
        assertEquals(10, input.getSize());
    }

    @Test
    void retainsImplicitPagingAndCopiesNamedOptions() {
        SearchParam searchParam = SearchParam.builder()
                .putParam("scope", "active")
                .addColumn("tag", List.of("one", "two"), OpType.IN)
                .needPage(true)
                .page(2)
                .size(7)
                .build();

        SearchInput.Param input = searchParam.toRestSearchInput();
        // offset과 limit의 미지정 상태를 보존해 수신 쪽 SearchParam이 같은 값을 계산하게 한다.
        assertEquals(-1, input.getOffset());
        assertEquals(-1, input.getLimit());
        assertEquals(2, input.getPage());
        assertEquals(7, input.getSize());
        SearchParam received = input.toSearchParam();
        assertEquals(14, received.getOffset());
        assertEquals(7, received.getLimit());
        assertEquals(searchParam.getColumnList(), received.getColumnList());
        assertEquals("active", received.getParam("scope"));

        // 전송 항목을 바꿔도 원래 검색 옵션이나 다음 변환이 달라져서는 안 된다.
        input.getParams().getFirst().setValue("changed");
        assertEquals("active", searchParam.getParam("scope"));
        assertEquals("active", searchParam.toRestSearchInput().getParam("scope"));
    }

    @Test
    void rejectsOriginForRemoteSearchOnly() {
        SearchParam searchParam = SearchParam.builder().isOrigin(true).build();

        // 내부 검색에서 설정할 수 있는 옵션이지만 원격 전송으로 승격되면 안 된다.
        assertTrue(searchParam.isOrigin());
        assertThrowsExactly(IllegalArgumentException.class, searchParam::toRestSearchInput);
    }

    /** 그룹이 비었거나 깊이와 총 조건 수 중 하나라도 한도를 초과하면 실행하지 않는다. */
    @Test
    void rejectsEmptyDeepAndOversizedGroups() {
        SearchInput.Param input = new SearchInput.Param();
        input.setGroup(new SearchInput.Group(false, List.of(), List.of()));
        assertThrowsExactly(IllegalArgumentException.class, input::toSearchParam);
        SearchInput.Column column = new SearchInput.Column("key", "value", OpType.EQUAL);
        input.setGroup(new SearchInput.Group(true, Collections.nCopies(64, column), List.of()));
        assertThrowsExactly(IllegalArgumentException.class, input::toSearchParam);
        SearchInput.Group group = new SearchInput.Group(false, List.of(column), List.of());
        for (int i = 0; i < 5; i++) {
            group = new SearchInput.Group(true, List.of(), List.of(group));
        }
        input.setGroup(group);
        assertThrowsExactly(IllegalArgumentException.class, input::toSearchParam);
    }
}
