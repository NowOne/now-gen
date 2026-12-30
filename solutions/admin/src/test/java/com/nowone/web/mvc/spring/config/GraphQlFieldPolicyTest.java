package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import graphql.GraphQL;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class GraphQlFieldPolicyTest {
    /** 개인 보기와 쿼리의 별칭으로 인사 권한을 얻지 못한다. 거부한 필드의 조회도 실행하지 않는다. */
    @Test
    void doesNotCallRestrictedFetcherForAliasesOrFragments() {
        LoggedInfoService logged = mock(LoggedInfoService.class);
        var calls = new AtomicInteger();
        var schema = new SchemaParser().parse("""
            type Query { user: HrUser! }
            type HrUser { name: String!, email: String }
            """);
        var wiring = RuntimeWiring.newRuntimeWiring()
                .type("Query", type -> type.dataFetcher("user", env -> Map.of("name", "operator")))
                .type(
                        "HrUser",
                        type -> type.dataFetcher("email", env -> {
                            calls.incrementAndGet();
                            return "private@example.org";
                        }))
                .build();
        var api = GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(schema, wiring))
                .instrumentation(new GraphQlFieldPolicy(logged, "HrUser.email=HR_VIEW"))
                .build();
        String query = "query { user { name ...Fields } } fragment Fields on HrUser { alias:email }";
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("me").role("ADMIN").build());
        assertThat(api.execute(query).toSpecification().toString())
                .contains("operator")
                .doesNotContain("private@example.org");
        assertThat(calls.get()).isZero();
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("allowed").role("HR_VIEW").build());
        assertThat(api.execute(query).toSpecification().toString()).contains("private@example.org");
        assertThat(calls.get()).isEqualTo(1);
        when(logged.loginUser()).thenReturn(null);
        assertThat(api.execute(query).toSpecification().toString()).doesNotContain("private@example.org");
        assertThat(calls.get()).isEqualTo(1);
    }

    /** 관리자 역할이나 별칭으로도 계정 비밀값을 읽을 수 없다. 설정 미지정 시에도 동일하다. */
    @Test
    void protectsAccountCredentialsBeforeRoleChecks() {
        LoggedInfoService logged = mock(LoggedInfoService.class);
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").role("ADMIN").build());
        var schema = new SchemaParser().parse("""
            type Query { user: LoginUserInfo! }
            type LoginUserInfo { userId: String!, password: String, passwordSalt: String, loginEncValue: String }
            """);
        var wiring = RuntimeWiring.newRuntimeWiring()
                .type(
                        "Query",
                        type -> type.dataFetcher(
                                "user",
                                env -> Map.of(
                                        "userId",
                                        "operator",
                                        "password",
                                        "hidden",
                                        "passwordSalt",
                                        "hidden",
                                        "loginEncValue",
                                        "hidden")))
                .build();
        for (String rule : java.util.List.of("", "LoginUserInfo.password=ADMIN")) {
            var graph = GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(schema, wiring))
                    .instrumentation(new GraphQlFieldPolicy(logged, rule))
                    .build();
            var result = graph.execute("{user { userId alias: password passwordSalt loginEncValue }}");
            assertThat(result.getErrors()).isEmpty();
            assertThat(result.toSpecification().toString())
                    .contains("operator", "alias=null", "passwordSalt=null", "loginEncValue=null")
                    .doesNotContain("hidden");
        }
    }
}
