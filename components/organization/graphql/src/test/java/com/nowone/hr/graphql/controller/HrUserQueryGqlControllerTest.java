package com.nowone.hr.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import com.nowone.hr.graphql.service.HrUserGqlService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
class HrUserQueryGqlControllerTest {

    // 관리자 SDL에서 이 요청에 필요한 필드만 옮긴다. get의 String!과 metaList의 선택형 String을 유지한다.
    private static final String SDL = """
            type Query { hrUser: HrUserQuery }
            type HrUserQuery { get(oid: String!): HrUser }
            type HrUser { oid: ID!, metaList(itemStatus: String): [HrUserMeta], deptList(itemStatus: String): [HrGroupUser] }
            type HrGroupUser { oid: ID! }
            type HrUserMeta { oid: ID! }
            """;

    @Mock
    private HrGroupUserGqlService hrGroupUserGqlService;

    @Mock
    private HrUserGqlService hrUserGqlService;

    @Mock
    private GqlService<HrUserMeta.DTO, String> hrUserMetaGqlService;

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
                HrUserQueryGqlController.class,
                () -> new HrUserQueryGqlController(
                        hrUserGqlService,
                        hrUserMetaGqlService,
                        hrGroupUserGqlService,
                        loggedInfoService,
                        batchLoaderRegistry));
        applicationContext.refresh();
        AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
        configurer.setApplicationContext(applicationContext);
        configurer.afterPropertiesSet();
        GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                .schemaResources(new ByteArrayResource(SDL.getBytes(StandardCharsets.UTF_8), "HR 사용자 테스트 SDL"))
                .configureRuntimeWiring(configurer)
                .build();
        executionService = new DefaultExecutionGraphQlService(source);
        executionService.addDataLoaderRegistrar(batchLoaderRegistry);
    }

    @AfterEach
    void tearDown() {
        applicationContext.close();
    }

    /** 한 사용자의 두 하위 목록을 서로 다른 순서로 요청해 첫 별칭의 상태가 다른 결과를 가리지 않는지 검증한다. */
    @Test
    void separatesAliasesInBothOrders() {
        stubUser("u1");
        HrUserMeta.DTO enabled =
                HrUserMeta.DTO.builder().oid("m1").userOid("u1").build();
        HrUserMeta.DTO disabled =
                HrUserMeta.DTO.builder().oid("m2").userOid("u1").build();
        HrGroupUser.DTO active =
                HrGroupUser.DTO.builder().oid("d1").userOid("u1").build();
        HrGroupUser.DTO inactive =
                HrGroupUser.DTO.builder().oid("d2").userOid("u1").build();
        when(hrUserMetaGqlService.list(any(SearchParam.class)))
                .thenAnswer(i -> filtered(i.getArgument(0), enabled, disabled));
        when(hrGroupUserGqlService.list(any(SearchParam.class)))
                .thenAnswer(i -> filtered(i.getArgument(0), active, inactive));

        List<String> aliases = List.of(
                "ma: metaList(itemStatus: \"ENABLED\") { oid }",
                "mi: metaList(itemStatus: \"DISABLED\") { oid }",
                "mall: metaList { oid }",
                "di: deptList(itemStatus: \"DISABLED\") { oid }",
                "da: deptList(itemStatus: \"ENABLED\") { oid }",
                "dall: deptList(itemStatus: null) { oid }");
        for (List<String> order : List.of(aliases, aliases.reversed())) {
            ExecutionGraphQlResponse response =
                    execute("aliases", "{ hrUser { get(oid: \"u1\") { " + String.join(" ", order) + " } } }");
            assertData(
                    response,
                    Map.of(
                            "get",
                            Map.of(
                                    "ma",
                                    rows("m1"),
                                    "mi",
                                    rows("m2"),
                                    "mall",
                                    rows("m1", "m2"),
                                    "da",
                                    rows("d1"),
                                    "di",
                                    rows("d2"),
                                    "dall",
                                    rows("d1", "d2"))));
            assertFalse(response.getExecutionInput().getGraphQLContext().hasKey("userMetaStatus"));
            assertFalse(response.getExecutionInput().getGraphQLContext().hasKey("userDeptStatus"));
        }
        verify(hrUserMetaGqlService, times(6)).list(any(SearchParam.class));
        verify(hrGroupUserGqlService, times(6)).list(any(SearchParam.class));
    }

    /** 두 부모와 중복 별칭이 상태별 조회 한 번을 공유해도 자식이 없는 사용자는 빈 목록을 받는다. */
    @Test
    void batchesParentsAndCoalescesDuplicateAliases() {
        stubUser("u1");
        stubUser("empty");
        when(hrUserMetaGqlService.list(any(SearchParam.class)))
                .thenReturn(
                        List.of(HrUserMeta.DTO.builder().oid("m").userOid("u1").build()));
        when(hrGroupUserGqlService.list(any(SearchParam.class)))
                .thenReturn(
                        List.of(HrGroupUser.DTO.builder().oid("d").userOid("u1").build()));

        ExecutionGraphQlResponse response = execute("batch", """
                { hrUser {
                    a: get(oid: "u1") {
                        m: metaList(itemStatus: "ENABLED") { oid }
                        m2: metaList(itemStatus: "ENABLED") { oid }
                        d: deptList(itemStatus: "DISABLED") { oid }
                        d2: deptList(itemStatus: "DISABLED") { oid }
                    }
                    b: get(oid: "empty") {
                        m: metaList(itemStatus: "ENABLED") { oid }
                        d: deptList(itemStatus: "DISABLED") { oid }
                    }
                } }
                """);
        assertData(
                response,
                Map.of(
                        "a",
                        Map.of("m", rows("m"), "m2", rows("m"), "d", rows("d"), "d2", rows("d")),
                        "b",
                        Map.of("m", List.of(), "d", List.of())));
        ArgumentCaptor<SearchParam> meta = ArgumentCaptor.forClass(SearchParam.class);
        ArgumentCaptor<SearchParam> dept = ArgumentCaptor.forClass(SearchParam.class);
        verify(hrUserMetaGqlService).list(meta.capture());
        verify(hrGroupUserGqlService).list(dept.capture());
        assertBatch(meta.getValue(), "ENABLED");
        assertBatch(dept.getValue(), "DISABLED");
    }

    private static void assertBatch(SearchParam search, String status) {
        assertEquals(status, search.getColumnMap().get("itemStatus"));
        assertTrue(search.getColumnList().stream()
                .anyMatch(c -> "userOid".equals(c.getColumn()) && c.getOpType() == OpType.IN));
        List<?> users = (List<?>) search.getColumnMap().get("userOid");
        assertEquals(2, users.size());
        assertEquals(Set.of("u1", "empty"), new HashSet<>(users));
    }

    /** 같은 사용자와 조건을 다시 요청해도 이전 요청의 값이 남지 않고 현재 요청 스코프에서 다시 조회한다. */
    @Test
    void reloadsInNextRequest() {
        stubUser("u1");
        when(hrUserMetaGqlService.list(any(SearchParam.class)))
                .thenAnswer(i -> List.of(HrUserMeta.DTO
                        .builder()
                        .oid(CmScopedHelper.ctx().getRequestId())
                        .userOid("u1")
                        .build()));
        when(hrGroupUserGqlService.list(any(SearchParam.class)))
                .thenAnswer(i -> List.of(HrGroupUser.DTO
                        .builder()
                        .oid(CmScopedHelper.ctx().getRequestId())
                        .userOid("u1")
                        .build()));
        for (String id : List.of("first", "second")) {
            ExecutionGraphQlResponse response = execute(id, """
                    { hrUser { get(oid: "u1") {
                        metaList(itemStatus: "DISABLED") { oid }
                        deptList(itemStatus: "ENABLED") { oid }
                    } } }
                    """);
            assertData(response, Map.of("get", Map.of("metaList", rows(id), "deptList", rows(id))));
        }
        verify(hrUserMetaGqlService, times(2)).list(any(SearchParam.class));
        verify(hrGroupUserGqlService, times(2)).list(any(SearchParam.class));
    }

    private static <T> List<T> filtered(SearchParam search, T enabled, T disabled) {
        Object status = search.getColumnMap().get("itemStatus");
        if (status == null) return List.of(enabled, disabled);
        if ("ENABLED".equals(status)) return List.of(enabled);
        if ("DISABLED".equals(status)) return List.of(disabled);
        throw new AssertionError(status);
    }

    private void stubUser(String oid) {
        when(hrUserGqlService.get(oid)).thenReturn(HrUser.DTO.builder().oid(oid).build());
    }

    private ExecutionGraphQlResponse execute(String id, String query) {
        CmRequestContext requestContext = new CmRequestContext(id, "session", null);
        DefaultExecutionGraphQlRequest request = new DefaultExecutionGraphQlRequest(
                query, null, Map.of(), Map.of(), requestContext.getRequestId(), Locale.ROOT);
        ExecutionGraphQlResponse response = ScopedValue.where(CmScopedHelper.CTX, requestContext)
                .call(() -> executionService.execute(request).block(Duration.ofSeconds(10)));
        assertTrue(response.getErrors().isEmpty(), () -> response.getErrors().toString());
        return response;
    }

    private static List<Map<String, String>> rows(String... oids) {
        return List.of(oids).stream().map(oid -> Map.of("oid", oid)).toList();
    }

    private static void assertData(ExecutionGraphQlResponse response, Map<String, Object> fields) {
        assertEquals(Map.of("hrUser", fields), response.getExecutionResult().getData());
    }
}
