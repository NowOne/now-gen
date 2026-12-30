package com.nowone.cm.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.persistence.impl.DefaultMapDataAdapter;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.GqlService;
import graphql.ExecutionResult;
import graphql.GraphQL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.stereotype.Controller;

@ExtendWith(MockitoExtension.class)
class AbstractBaseQueryGqlControllerTest {

    /** 회사가 필요한 조회는 요청 컨텍스트 자체가 없어도 필수값 누락 오류를 내고 서비스 호출을 생략한다. */
    @Test
    void rejectsUnboundRequestBeforeQuerying() {
        TestQueryController controller = new TestQueryController(gqlService, true);
        CmException error = assertThrows(CmException.class, () -> controller.list(null, null));
        assertEquals(CmErrorCode.NULL_ERROR.getErrorId(), error.getErrorId());
        assertEquals(List.of("CmRequestContext.compOid"), List.of(error.getMsgArgs()));
        verifyNoInteractions(gqlService);
    }

    // 검색 입력은 서버 공통 SDL과 동일하게 정의한다. 반환값은 위임 검증에 필요한 필드만 노출한다.
    private static final String SDL = """
            type Query { sample: SampleQuery }
            type SampleQuery {
                list(searchParam: SearchParam): [Sample]
                listWithPage(searchParam: SearchParam): SamplePage
                count(searchParam: SearchParam): Int
            }
            type Sample { oid: ID }
            type SamplePage { totalCount: Int }
            enum SortOrder { ASC DESC }
            enum OpType {
                EQUAL NOT_EQUAL LIKE LIKE_FIRST LIKE_LAST LIKE_BOTH LT LE GT GE NULL NOT_NULL IN NOT_IN
            }
            input Sort { column: String!, order: SortOrder }
            input SearchColumn { column: String!, keyword: String!, opType: OpType }
            input SearchParamEntry { key: String!, value: String! }
            input SearchGroup { or: Boolean, columnList: [SearchColumn!], groups: [SearchGroup!] }
            input SearchParam {
                group: SearchGroup
                columnList: [SearchColumn]
                needPage: Boolean
                isAll: Boolean
                offset: Int
                limit: Int
                page: Int
                size: Int
                sortList: [Sort]
                params: [SearchParamEntry]
            }
            """;

    @Mock
    private GqlService<CmmDTO.DTO, String> gqlService;

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "(searchParam: null)",
                "(searchParam: {})",
                "(searchParam: {columnList: [], params: [], sortList: [], needPage: false, isAll: false,"
                        + " page: 0, size: 10, offset: -1, limit: -1})"
            })
    void defaultArgumentsReachAllServicesWithBoundedPaging(String argument) {
        // 입력 형태마다 실제 필드 매핑과 인자 바인딩을 거쳐 세 서비스 호출을 모두 검증한다.
        for (SearchParam searchParam : executeAndCaptureAll(argument)) {
            assertBoundedDefault(searchParam);
            assertTrue(searchParam.getColumnList().isEmpty());
            assertTrue(searchParam.getSortList().isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", ", offset: 13, limit: 4"})
    void explicitSearchPreservesFiltersSortParamsAndPageControls(String range) {
        String argument = """
                (searchParam: {
                    columnList: [{column: "name", keyword: "alpha", opType: LIKE_BOTH}]
                    sortList: [{column: "name", order: DESC}]
                    params: [{key: "type", value: "admin"}]
                    needPage: true, page: 2, size: 5%s
                })
                """.formatted(range);

        // 명시 범위가 없으면 페이지에서 계산하고, 있으면 서비스까지 그대로 전달한다.
        for (SearchParam searchParam : executeAndCaptureAll(argument)) {
            assertEquals(1, searchParam.getColumnList().size());
            assertEquals("name", searchParam.getColumnList().getFirst().getColumn());
            assertEquals("alpha", searchParam.getColumnList().getFirst().getKeyword());
            assertEquals(
                    OpType.LIKE_BOTH, searchParam.getColumnList().getFirst().getOpType());
            assertEquals(Map.of("name", SortOrderType.DESC), searchParam.getSortMap());
            assertEquals("admin", searchParam.getParam("type"));
            assertTrue(searchParam.isNeedPage());
            assertEquals(2, searchParam.getPage());
            assertEquals(5, searchParam.getSize());
            assertEquals(range.isEmpty() ? 10 : 13, searchParam.getOffset());
            assertEquals(range.isEmpty() ? 5 : 4, searchParam.getLimit());
        }
    }

    /**
     * null 항목과 키 없는 항목만 있으면 검색 조건이 없으므로 임시 맵을 만들지 않고 기본 첫 페이지를 적용한다.
     */
    @Test
    void appliesDefaultPageWhenNoParameterHasAKey() {
        TestQueryController controller = new TestQueryController(gqlService, false);
        SearchInput.Param input = spy(new SearchInput.Param());
        input.getParams().add(null);
        input.getParams().add(new SearchInput.Entry());

        assertBoundedDefault(controller.toSearchParam(input));
        verify(input, never()).getParamMap();
    }

    /**
     * 키가 있는 항목을 무효 항목 뒤에 두어 목록을 끝까지 확인해야 하는 경우를 검증한다.
     * 값이 null이어도 명시적인 검색으로 처리해 기본 페이징을 적용하지 않고 빈 문자열로 전달해야 한다.
     */
    @Test
    void preservesParameterWithNullValueWithoutBuildingMap() {
        TestQueryController controller = new TestQueryController(gqlService, false);
        SearchInput.Param input = spy(new SearchInput.Param());
        input.getParams().add(new SearchInput.Entry());
        input.addParam("type", null);

        SearchParam result = controller.toSearchParam(input);

        assertFalse(result.isNeedPage());
        assertEquals("", result.getParam("type"));
        verify(input, never()).getParamMap();
    }

    /**
     * 다른 조건 없이 빈 문자열 키만 전달해도 GraphQL 목록과 건수 조회는 명시한 파라미터를 유지해야 한다.
     */
    @Test
    void preservesEmptyParameterKeyAcrossGraphqlQueries() {
        String argument = """
                (searchParam: {params: [{key: "", value: "kept"}]})
                """;

        for (SearchParam searchParam : executeAndCaptureAll(argument)) {
            assertFalse(searchParam.isNeedPage());
            assertEquals("kept", searchParam.getParam(""));
        }
    }

    @Test
    void defaultReplacementLeavesCallerInputUnchanged() {
        TestQueryController controller = new TestQueryController(gqlService, false);
        SearchInput.Param input = new SearchInput.Param();
        input.setColumnList(null);
        input.setSortList(null);

        // null 컬렉션도 빈 검색으로 취급하지만 원본 페이징 값은 수정하지 않는다.
        assertBoundedDefault(controller.toSearchParam(input));
        assertFalse(input.isNeedPage());
        assertFalse(input.isAll());
        assertEquals(0, input.getPage());
        assertEquals(10, input.getSize());
        assertEquals(-1, input.getOffset());
        assertEquals(-1, input.getLimit());
    }

    @Test
    void explicitAllOnTypedInputPreservesUnpagedConversion() {
        TestQueryController controller = new TestQueryController(gqlService, false);
        SearchInput.Param input = new SearchInput.Param();
        input.setAll(true);

        // 이미 타입이 정해진 입력에서는 isAll만으로도 기본 빈 검색과 구분해야 한다.
        SearchParam searchParam = controller.toSearchParam(input);
        assertTrue(searchParam.isAll());
        assertFalse(searchParam.isNeedPage());
        assertEquals(-1, searchParam.getOffset());
        assertEquals(-1, searchParam.getLimit());
        assertTrue(input.isAll());
        assertFalse(input.isNeedPage());
    }

    @Test
    void requiredCompOidIsAddedAfterDefaultNormalization() {
        CmRequestContext cmRequestContext = new CmRequestContext("request", "session", "company-1");
        when(gqlService.count(any(SearchParam.class))).thenReturn(42L);

        // 실제 ScopedValue에 바인딩된 값이 기본 검색의 필수 조건으로 전달된다.
        ExecutionResult result = ScopedValue.where(CmScopedHelper.CTX, cmRequestContext)
                .call(() -> execute(true, "{ sample { count } }"));
        assertTrue(result.getErrors().isEmpty(), () -> result.getErrors().toString());
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(gqlService).count(captor.capture());
        assertBoundedDefault(captor.getValue());
        assertEquals(Map.of("compOid", "company-1"), captor.getValue().getColumnMap());
    }

    @Test
    void missingRequiredCompOidFailsBeforeServiceInvocation() {
        CmRequestContext cmRequestContext = new CmRequestContext("request", "session", null);

        // 컨텍스트 자체는 존재하지만 필수 값이 없으므로 모든 필드가 서비스 호출 전에 실패한다.
        ExecutionResult result = ScopedValue.where(CmScopedHelper.CTX, cmRequestContext)
                .call(() -> execute(true, "{ sample { list { oid } listWithPage { totalCount } count } }"));
        assertEquals(3, result.getErrors().size());
        assertEquals(
                List.of("count", "list", "listWithPage"),
                result.getErrors().stream()
                        .map(error -> error.getPath().getLast().toString())
                        .sorted()
                        .toList());
        verifyNoInteractions(gqlService);
    }

    private List<SearchParam> executeAndCaptureAll(String argument) {
        when(gqlService.list(any(SearchParam.class))).thenReturn(List.of());
        when(gqlService.listWithPage(any(SearchParam.class))).thenReturn(new PageResult<>(List.of(), 0, 10, 42));
        when(gqlService.count(any(SearchParam.class))).thenReturn(42L);
        ExecutionResult result = execute(false, """
                { sample {
                    list%s { oid }
                    listWithPage%s { totalCount }
                    count%s
                } }
                """.formatted(argument, argument, argument));

        assertTrue(result.getErrors().isEmpty(), () -> result.getErrors().toString());
        // 모의 서비스의 전체 건수를 그대로 반환하는지만 검증한다. DB 페이징을 검증하지 않는다.
        assertEquals(
                Map.of("sample", Map.of("list", List.of(), "listWithPage", Map.of("totalCount", 42), "count", 42)),
                result.getData());

        ArgumentCaptor<SearchParam> listCaptor = ArgumentCaptor.forClass(SearchParam.class);
        ArgumentCaptor<SearchParam> pageCaptor = ArgumentCaptor.forClass(SearchParam.class);
        ArgumentCaptor<SearchParam> countCaptor = ArgumentCaptor.forClass(SearchParam.class);
        verify(gqlService).list(listCaptor.capture());
        verify(gqlService).listWithPage(pageCaptor.capture());
        verify(gqlService).count(countCaptor.capture());
        return List.of(listCaptor.getValue(), pageCaptor.getValue(), countCaptor.getValue());
    }

    private static void assertBoundedDefault(SearchParam searchParam) {
        assertTrue(searchParam.isNeedPage());
        assertFalse(searchParam.isAll());
        assertFalse(searchParam.isOr());
        assertEquals(0, searchParam.getPage());
        assertEquals(10, searchParam.getSize());
        assertEquals(0, searchParam.getOffset());
        assertEquals(10, searchParam.getLimit());
    }

    private ExecutionResult execute(boolean requiresCompOid, String document) {
        // Aspect나 HTTP 서버를 띄우지 않고 실제 컨트롤러 매핑과 입력 바인딩만 연결한다.
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(TestQueryController.class, () -> new TestQueryController(gqlService, requiresCompOid));
            context.refresh();
            AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
            configurer.setApplicationContext(context);
            configurer.afterPropertiesSet();
            GraphQL graphQL = GraphQlSource.schemaResourceBuilder()
                    .schemaResources(new ByteArrayResource(SDL.getBytes(StandardCharsets.UTF_8), "검색 계약 테스트 SDL"))
                    .configureRuntimeWiring(configurer)
                    .build()
                    .graphQl();
            return graphQL.execute(document);
        }
    }

    /** 그룹만 지정한 요청을 빈 검색으로 바꾸면 다른 행까지 집계하게 된다. */
    @Test
    void bindsNestedSearchWithoutLosingFilters() {
        when(gqlService.count(any(SearchParam.class))).thenAnswer(call -> {
            SearchParam search = call.getArgument(0);
            return new DefaultMapDataAdapter(
                            List.of(Map.of("key", "one", "color", "red"), Map.of("key", "two", "color", "blue")))
                    .count(search);
        });
        ExecutionResult result = execute(false, """
                {sample{count(searchParam:{group:{or:false,groups:[{or:true,columnList:[
                  {column:"color",keyword:"red"},{column:"color",keyword:"green"}]}]}})}}
                """);
        assertTrue(result.getErrors().isEmpty(), () -> result.getErrors().toString());
        assertEquals(Map.of("sample", Map.of("count", 1)), result.getData());
    }

    /** 권한 회수 후 원래 입력, 저장 검색, 평면 조건, 정렬을 모두 저장소 호출 이전에 거부한다. */
    @Test
    void rechecksDirectAndSavedFieldsAfterRevocation() {
        TestQueryController controller = new TestQueryController(gqlService, false);
        Set<String> allowed = new HashSet<>(Set.of("name", "salary"));
        controller.setSearchPolicies(List.of(resource -> allowed));
        SearchParam search = SearchParam.builder()
                .addColumn("name", "kim")
                .group(new SearchGroup(true, List.of(new SearchColumn("salary", "10")), List.of()))
                .build();
        SearchInput.Param input = search.toRestSearchInput();
        String saved = controller.toSearchParam(input).save();
        allowed.remove("salary");
        assertThrows(CmException.class, () -> controller.list(input, null));
        assertThrows(CmException.class, () -> controller.count(SearchInput.Param.restore(saved), null));
        assertThrows(
                CmException.class,
                () -> controller.listWithPage(
                        SearchParam.builder().addColumn("salary", "10").build().toRestSearchInput(), null));
        assertThrows(
                CmException.class,
                () -> controller.list(
                        SearchParam.builder()
                                .addSort("salary", SortOrderType.DESC)
                                .build()
                                .toRestSearchInput(),
                        null));
        verifyNoInteractions(gqlService);
    }

    /** 사용자 OR와 서버 필수 회사를 AND 결합하고 외부 회사 행을 집계하지 않는다. */
    @Test
    void requiredCompanyStaysOutsideUserDisjunction() {
        TestQueryController controller = new TestQueryController(gqlService, true);
        SearchInput.Param input = SearchParam.builder()
                .addColumn("color", "red")
                .addColumn("color", "blue")
                .isOr(true)
                .build()
                .toRestSearchInput();
        SearchParam checked = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "sess", "tenant"))
                .call(() -> controller.toSearchParam(input));
        DefaultMapDataAdapter rows = new DefaultMapDataAdapter(List.of(
                Map.of("key", "1", "compOid", "other", "color", "red"),
                Map.of("key", "2", "compOid", "tenant", "color", "blue"),
                Map.of("key", "3", "compOid", "tenant", "color", "green")));
        assertEquals(1L, rows.count(checked));
        assertEquals("2", rows.list(checked).getFirst().get("key"));
    }

    @Controller
    @SchemaMapping(typeName = "SampleQuery")
    static class TestQueryController extends AbstractBaseQueryGqlController<CmmDTO.DTO, String> {

        private final boolean requiresCompOid;

        TestQueryController(GqlService<CmmDTO.DTO, String> gqlService, boolean requiresCompOid) {
            super(gqlService, null);
            this.requiresCompOid = requiresCompOid;
        }

        @QueryMapping(name = "sample")
        public Object sample() {
            return new Object();
        }

        @Override
        protected boolean isCompOid() {
            return requiresCompOid;
        }
    }
}
