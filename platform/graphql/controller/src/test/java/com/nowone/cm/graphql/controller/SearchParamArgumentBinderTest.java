package com.nowone.cm.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;
import org.springframework.graphql.data.GraphQlArgumentBinder;

/**
 * GraphQL 입력(input SearchParam) 이 서버 DTO(SearchInput.Param) 로 바인딩되는지 검증한다.
 *
 * <p>SDL 에 {@code params:[SearchParamEntry]} 가 정의되어 있어야 GraphQL 이 목록을 내려주고,
 * 서버는 {@code SearchParam.getParam(...)} 로 값을 읽을 수 있다.</p>
 */
class SearchParamArgumentBinderTest {

    /** 전체 인자의 생략과 명시적 null은 빈 입력 객체와 다르게 바인딩된다. */
    @Test
    void omittedAndNullArgumentsBindToNullButEmptyObjectDoesNot() throws Exception {
        GraphQlArgumentBinder binder = new GraphQlArgumentBinder();
        ResolvableType type = ResolvableType.forClass(SearchInput.Param.class);

        assertNull(binder.bind(null, true, type));
        assertNull(binder.bind(null, false, type));

        SearchInput.Param empty = bind(Map.of());
        // 바인더는 DTO 기본값을 유지하며 페이징 활성화는 컨트롤러가 맡는다.
        assertFalse(empty.isNeedPage());
        assertEquals(0, empty.getPage());
        assertEquals(10, empty.getSize());
        assertTrue(empty.getParamMap().isEmpty());
    }

    /**
     * GraphQL 입력 형태의 맵을 SearchInput.Param 으로 바인딩한다.
     */
    private SearchInput.Param bind(Map<String, Object> raw) throws org.springframework.validation.BindException {

        Object bound = new GraphQlArgumentBinder().bind(raw, false, ResolvableType.forClass(SearchInput.Param.class));

        assertNotNull(bound, "SearchInput.Param 으로 바인딩되어야 한다");

        return (SearchInput.Param) bound;
    }

    /**
     * params(key/value) 가 바인딩되어 SearchParam 의 파라미터로 조회되는지 검사한다.
     */
    @Test
    void paramsEntriesAreBoundAndReadableByGetParam() throws Exception {

        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("needPage", true);
        raw.put("page", 2);
        raw.put("size", 5);
        raw.put("params", List.of(Map.of("key", "type", "value", "admin")));

        SearchInput.Param bound = bind(raw);

        assertEquals("admin", bound.getParam("type"));
        assertEquals("admin", bound.getParamMap().get("type"));
        assertTrue(bound.isNeedPage());

        SearchParam searchParam = bound.toSearchParam();

        assertEquals("admin", searchParam.getParam("type"));
    }

    /**
     * params 가 없으면 빈 맵으로 처리되는지 검사한다.
     */
    @Test
    void missingParamsBecomesEmptyMap() throws Exception {

        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("needPage", false);

        SearchInput.Param bound = bind(raw);

        assertTrue(bound.getParamMap().isEmpty());
        assertTrue(bound.toSearchParam().getParam("type") == null);
    }
}
