package com.nowone.hr.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.graphql.service.HrGroupGqlService;
import graphql.GraphQLContext;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.graphql.ExecutionGraphQlResponse;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.DefaultBatchLoaderRegistry;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;

@ExtendWith(MockitoExtension.class)
class HrGroupQueryGqlControllerTest {

    // 관리자 SDL에서 이 요청에 필요한 필드만 옮긴다. get의 String!과 metaList의 선택형 String을 유지한다.
    private static final String SDL = """
            type Query { hrGroup: HrGroupQuery }
            type HrGroupQuery { get(oid: String!): HrGroup }
            type HrGroup { oid: ID!, metaList(itemStatus: String): [HrGroupMeta] }
            type HrGroupMeta { oid: ID! }
            """;

    private static final String GROUP_META_STATUS = "groupMetaStatus";
    private static final String GROUP_OID = "groupOid";
    private static final String ITEM_STATUS = "itemStatus";
    private static final String ENABLED = "ENABLED";
    private static final String DISABLED = "DISABLED";

    @Mock
    private HrGroupGqlService hrGroupGqlService;

    @Mock
    private GqlService<HrGroupMeta.DTO, String> hrGroupMetaGqlService;

    @Mock
    private LoggedInfoService loggedInfoService;

    private GenericApplicationContext applicationContext;
    private DefaultExecutionGraphQlService executionService;

    @BeforeEach
    void setUp() {
        // HTTP·DB·인가 Aspect 없이 실제 컨트롤러 매핑과 요청별 DataLoader 등록을 연결한다.
        DefaultBatchLoaderRegistry batchLoaderRegistry = new DefaultBatchLoaderRegistry();
        applicationContext = new GenericApplicationContext();
        applicationContext.registerBean(
                HrGroupQueryGqlController.class,
                () -> new HrGroupQueryGqlController(
                        hrGroupGqlService, hrGroupMetaGqlService, loggedInfoService, batchLoaderRegistry));
        applicationContext.refresh();
        AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
        configurer.setApplicationContext(applicationContext);
        configurer.afterPropertiesSet();
        GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                .schemaResources(new ByteArrayResource(SDL.getBytes(StandardCharsets.UTF_8), "HR 그룹 테스트 SDL"))
                .configureRuntimeWiring(configurer)
                .build();
        executionService = new DefaultExecutionGraphQlService(source);
        executionService.addDataLoaderRegistrar(batchLoaderRegistry);
    }

    @AfterEach
    void tearDown() {
        applicationContext.close();
    }

    @Test
    void separatesEnabledDisabledAndNullInOneRequest() {
        HrGroup.DTO parent = stubParent("parent");
        HrGroupMeta.DTO enabled = meta("enabled", "parent");
        HrGroupMeta.DTO disabled = meta("disabled", "parent");
        ConcurrentLinkedQueue<WorkerCall> workerCalls = new ConcurrentLinkedQueue<>();
        when(hrGroupMetaGqlService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            SearchParam searchParam = invocation.getArgument(0);
            workerCalls.add(new WorkerCall(CmScopedHelper.ctx(), Thread.currentThread()));
            Object status = searchParam.getColumnMap().get(ITEM_STATUS);
            if (status == null) {
                return List.of(enabled, disabled);
            }
            return ENABLED.equals(status) ? List.of(enabled) : List.of(disabled);
        });

        // 동일 부모의 별칭 세 개를 한 요청에서 실행해 필터 미지정과 두 상태가 서로 영향을 주지 않는지 확인한다.
        CmRequestContext requestContext = new CmRequestContext("aliases", "session", null);
        ExecutionGraphQlResponse response = execute(requestContext, """
                { hrGroup { get(oid: "parent") {
                    enabled: metaList(itemStatus: "ENABLED") { oid }
                    disabled: metaList(itemStatus: "DISABLED") { oid }
                    unfiltered: metaList(itemStatus: null) { oid }
                } } }
                """, null);
        assertData(
                response,
                Map.of(
                        "get",
                        Map.of(
                                "enabled", rows("enabled"),
                                "disabled", rows("disabled"),
                                "unfiltered", rows("enabled", "disabled"))));
        assertFalse(response.getExecutionInput().getGraphQLContext().hasKey(GROUP_META_STATUS));
        assertEquals(ENABLED, parent.getItemStatus());

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(hrGroupMetaGqlService, times(3)).list(captor.capture());
        Set<Map<String, Object>> filters = new HashSet<>();
        for (SearchParam searchParam : captor.getAllValues()) {
            filters.add(searchParam.getColumnMap());
            assertTrue(searchParam.getColumnList().stream().allMatch(column -> column.getOpType() == OpType.EQUAL));
        }
        assertEquals(
                Set.of(
                        Map.of(GROUP_OID, "parent", ITEM_STATUS, ENABLED),
                        Map.of(GROUP_OID, "parent", ITEM_STATUS, DISABLED),
                        Map.of(GROUP_OID, "parent")),
                filters);
        // 각 상태 그룹의 기존 helper가 구독 전에 실제 요청 컨텍스트를 캡처해야 세 작업 모두 같은 참조를 본다.
        assertEquals(3, workerCalls.size());
        for (WorkerCall call : workerCalls) {
            assertSame(requestContext, call.context());
            assertNotSame(Thread.currentThread(), call.thread());
        }
    }

    @Test
    void coalescesSameParentAndSameStatusAliases() {
        stubParent("parent");
        when(hrGroupMetaGqlService.list(any(SearchParam.class))).thenReturn(List.of(meta("enabled", "parent")));

        // 응답 별칭은 다르지만 같은 부모·상태 키이므로 실제 서비스 조회는 한 번이다.
        ExecutionGraphQlResponse response = execute(new CmRequestContext("duplicates", "session", null), """
                { hrGroup { get(oid: "parent") {
                    first: metaList(itemStatus: "ENABLED") { oid }
                    second: metaList(itemStatus: "ENABLED") { oid }
                } } }
                """, null);
        assertData(response, Map.of("get", Map.of("first", rows("enabled"), "second", rows("enabled"))));
        verifySingleParentFilter(ENABLED);
    }

    @Test
    void batchesSameStatusAcrossParentsWithInAndPreservesEmptyList() {
        stubParent("parent");
        stubParent("empty");
        when(hrGroupMetaGqlService.list(any(SearchParam.class))).thenReturn(List.of(meta("enabled", "parent")));

        // 같은 상태의 두 부모가 한 IN 조회를 공유하되, 자식이 없는 부모에게 다른 부모의 결과를 주지 않는다.
        ExecutionGraphQlResponse response = execute(new CmRequestContext("parents", "session", null), """
                { hrGroup {
                    first: get(oid: "parent") { metaList(itemStatus: "ENABLED") { oid } }
                    second: get(oid: "empty") { metaList(itemStatus: "ENABLED") { oid } }
                } }
                """, null);
        assertData(
                response,
                Map.of(
                        "first", Map.of("metaList", rows("enabled")),
                        "second", Map.of("metaList", List.of())));
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(hrGroupMetaGqlService).list(captor.capture());
        SearchParam searchParam = captor.getValue();
        assertEquals(ENABLED, searchParam.getColumnMap().get(ITEM_STATUS));
        assertEquals(2, searchParam.getColumnList().size());
        assertTrue(searchParam.getColumnList().stream()
                .anyMatch(column -> GROUP_OID.equals(column.getColumn()) && column.getOpType() == OpType.IN));
        List<?> groupOids = (List<?>) searchParam.getColumnMap().get(GROUP_OID);
        assertEquals(2, groupOids.size());
        assertEquals(Set.of("parent", "empty"), new HashSet<>(groupOids));
    }

    @Test
    void singleStatusRequestsDoNotShareContextOrCachedResults() {
        stubParent("parent");
        ConcurrentLinkedQueue<WorkerCall> workerCalls = new ConcurrentLinkedQueue<>();
        when(hrGroupMetaGqlService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            CmRequestContext context = CmScopedHelper.ctx();
            workerCalls.add(new WorkerCall(context, Thread.currentThread()));
            return List.of(meta(context.getRequestId(), "parent"));
        });
        String query = """
                { hrGroup { get(oid: "parent") { metaList(itemStatus: "DISABLED") { oid } } } }
                """;
        CmRequestContext firstContext = new CmRequestContext("request-a", "session-a", null);
        CmRequestContext secondContext = new CmRequestContext("request-b", "session-b", null);

        // 같은 부모·상태로 두 요청을 실행한다. 미리 채운 GraphQL 상태는 조회 필터보다 우선하지도, 덮어쓰이지도 않는다.
        ExecutionGraphQlResponse first = execute(firstContext, query, ENABLED);
        assertData(first, Map.of("get", Map.of("metaList", rows("request-a"))));
        assertEquals(ENABLED, first.getExecutionInput().getGraphQLContext().get(GROUP_META_STATUS));
        verifySingleParentFilter(DISABLED);

        ExecutionGraphQlResponse second = execute(secondContext, query, null);
        assertData(second, Map.of("get", Map.of("metaList", rows("request-b"))));
        assertFalse(second.getExecutionInput().getGraphQLContext().hasKey(GROUP_META_STATUS));
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(hrGroupMetaGqlService, times(2)).list(captor.capture());
        assertEquals(
                Map.of(GROUP_OID, "parent", ITEM_STATUS, DISABLED),
                captor.getValue().getColumnMap());
        List<WorkerCall> calls = List.copyOf(workerCalls);
        assertEquals(2, calls.size());
        assertSame(firstContext, calls.getFirst().context());
        assertSame(secondContext, calls.getLast().context());
    }

    private ExecutionGraphQlResponse execute(CmRequestContext requestContext, String query, String existingStatus) {
        DefaultExecutionGraphQlRequest request = new DefaultExecutionGraphQlRequest(
                query, null, Map.of(), Map.of(), requestContext.getRequestId(), Locale.ROOT);
        if (existingStatus != null) {
            request.configureExecutionInput((input, builder) -> {
                GraphQLContext graphQLContext = input.getGraphQLContext();
                graphQLContext.put(GROUP_META_STATUS, existingStatus);
                return builder.build();
            });
        }
        // 실제 요청 실행과 배치 dispatch를 ScopedValue 바인딩 안에서 시작한다. worker 전파는 기존 helper에 맡긴다.
        ExecutionGraphQlResponse response = ScopedValue.where(CmScopedHelper.CTX, requestContext)
                .call(() -> executionService.execute(request).block(Duration.ofSeconds(10)));
        assertTrue(response.getErrors().isEmpty(), () -> response.getErrors().toString());
        return response;
    }

    private void verifySingleParentFilter(String status) {
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(hrGroupMetaGqlService).list(captor.capture());
        assertEquals(
                Map.of(GROUP_OID, "parent", ITEM_STATUS, status),
                captor.getValue().getColumnMap());
    }

    private HrGroup.DTO stubParent(String oid) {
        HrGroup.DTO parent = HrGroup.DTO.builder().oid(oid).itemStatus(ENABLED).build();
        when(hrGroupGqlService.get(oid)).thenReturn(parent);
        return parent;
    }

    private static HrGroupMeta.DTO meta(String oid, String groupOid) {
        return HrGroupMeta.DTO.builder().oid(oid).groupOid(groupOid).build();
    }

    private static List<Map<String, String>> rows(String... oids) {
        return List.of(oids).stream().map(oid -> Map.of("oid", oid)).toList();
    }

    private static void assertData(ExecutionGraphQlResponse response, Map<String, Object> fields) {
        assertEquals(Map.of("hrGroup", fields), response.getExecutionResult().getData());
    }

    private record WorkerCall(CmRequestContext context, Thread thread) {}
}
