package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.login.service.LoginUserInfoService;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import graphql.ExecutionResult;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.GraphQLNamedType;
import graphql.schema.GraphQLObjectType;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class ProtectedHistoryAccessTest {
    /** 업무 이력만 허용한 사용자로 실제 로그인 이력 조회와 복원 요청을 거절하고 변경 전후 원본을 비교한다. */
    @Test
    void deniesOtherHistoryAndRollbackWithoutMutation(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            verifyPublishedOperations(data.bean(GraphQlSource.class), data.bean(ConfigurableEnvironment.class));
            data.bean(ConfigurableEnvironment.class)
                    .getPropertySources()
                    .addFirst(new MapPropertySource(
                            "history-policy",
                            Map.of(
                                    "ssx.gql.access.LoginHistoryQuery.roles",
                                    "login-reviewer",
                                    "ssx.gql.access.ShareHistoryMutation.rollback.roles",
                                    "restorer")));
            CmRequestContext ctx =
                    new CmRequestContext("audit-test", "history-session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, ctx).run(() -> {
                CmUserInfo user = CmUserInfo.builder()
                        .oid("sysuseroid")
                        .compOid("corpcompany0001")
                        .userId("bandisso")
                        .build();
                SecurityContextHolder.getContext()
                        .setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                new SecurityUserDetails(user, "", List.of()), "", List.of()));
                HrUser.DTO before =
                        HrUser.DTO.builder().oid("testoid").userName("previous").build();
                data.bean(EventHistoryService.class)
                        .add(new HrUser.Event(
                                "EDIT", before.toBuilder().userName("current").build(), before));
                JdbcTemplate jdbc = data.jdbc();
                String id = jdbc.queryForObject(
                        "select oid from now_share_history where request_id='audit-test'", String.class);
                List<Map<String, Object>> history = jdbc.queryForList(
                        "select oid,target_version,hist_checksum from now_share_history order by oid");
                List<Map<String, Object>> person = jdbc.queryForList("select * from now_hr_user where oid='testoid'");
                GraphQlSource gql = data.bean(GraphQlSource.class);
                ExecutionResult account = gql.graphQl().execute("""
                        { loginUserInfo { get(oid:"sysuseroid") { userId alias:password passwordSalt loginEncValue } } }
                        """);
                assertTrue(
                        account.getErrors().isEmpty(), () -> account.getErrors().toString());
                Map<String, Map<String, Map<String, Object>>> response = account.getData();
                Map<String, Object> fields = response.get("loginUserInfo").get("get");
                assertEquals("bandisso", fields.get("userId"));
                for (String name : List.of("alias", "passwordSalt", "loginEncValue")) {
                    assertTrue(fields.containsKey(name));
                    assertNull(fields.get(name));
                }
                assertThrows(
                        CmException.class,
                        () -> data.bean(LoginUserInfoService.class)
                                .list(SearchParam.builder()
                                        .addColumn("loginEncValue", "blocked")
                                        .build()));
                ExecutionResult allowed = gql.graphQl()
                        .execute("{shareHistory {get(oid:\"" + id + "\"){oid targetVersion} changes(oid:\"" + id
                                + "\"){version fields}}}");
                assertTrue(
                        allowed.getErrors().isEmpty(), () -> allowed.getErrors().toString());
                assertTrue(
                        allowed.getData().toString().contains("userName"),
                        () -> allowed.getData().toString());
                for (String query : List.of(
                        "{loginHistory {list {oid}}}",
                        "mutation {shareHistory {add(input:{actionType:\"FORGED\"}){oid}}}",
                        "mutation {shareHistory {edit(input:{oid:\"" + id + "\",actionType:\"FORGED\"}){oid}}}",
                        "mutation {shareHistory {remove(oid:\"" + id + "\"){oid}}}",
                        "mutation {shareHistory {rollback(oid:\"" + id + "\",reason:\"restore\"){oid}}}")) {
                    ExecutionResult denied = gql.graphQl().execute(query);
                    assertFalse(denied.getErrors().isEmpty());
                    assertEquals(
                            CmErrorCode.ACCESS_DENIED.getErrorId(),
                            denied.getErrors().getFirst().getExtensions().get("errorId"),
                            () -> denied.getErrors().toString());
                    assertFalse(String.valueOf((Object) denied.getData()).contains(id));
                    assertFalse(String.valueOf((Object) denied.getData()).contains("previous"));
                }
                assertEquals(
                        history,
                        jdbc.queryForList(
                                "select oid,target_version,hist_checksum from now_share_history order by oid"));
                assertEquals(person, jdbc.queryForList("select * from now_hr_user where oid='testoid'"));

                data.bean(ConfigurableEnvironment.class)
                        .getPropertySources()
                        .addFirst(new MapPropertySource(
                                "approved-history-policy",
                                Map.of("ssx.gql.access.ShareHistoryMutation.rollback.roles", "roleoid0001")));
                ExecutionResult restored = gql.graphQl()
                        .execute("mutation {shareHistory {rollback(oid:\"" + id + "\",reason:\"approved\"){oid}}}");
                assertTrue(
                        restored.getErrors().isEmpty(),
                        () -> restored.getErrors().toString());
                assertEquals(
                        2,
                        jdbc.queryForObject(
                                "select target_version from now_share_history where rollback_oid=?",
                                Integer.class,
                                id));
                assertEquals(
                        history,
                        jdbc.queryForList(
                                "select oid,target_version,hist_checksum from now_share_history where rollback_oid is null order by oid"));
                long deadline =
                        System.nanoTime() + java.time.Duration.ofSeconds(5).toNanos();
                String name;
                do {
                    name = jdbc.queryForObject("select user_name from now_hr_user where oid='testoid'", String.class);
                    if ("previous".equals(name)) break;
                    java.util.concurrent.locks.LockSupport.parkNanos(20_000_000);
                } while (System.nanoTime() < deadline);
                assertEquals("previous", name);
            });
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** 기본 배포에서 화면이 호출하는 작업과 선택 CMS를 포함한 스키마의 명시 등록 누락을 찾는다. */
    private void verifyPublishedOperations(GraphQlSource source, ConfigurableEnvironment environment) {
        for (GraphQLNamedType type : source.schema().getAllTypesAsList()) {
            if (!(type instanceof GraphQLObjectType root)
                    || type.getName().startsWith("__")
                    || type.getName().equals("Query")
                    || type.getName().equals("Mutation")
                    || !(type.getName().endsWith("Query") || type.getName().endsWith("Mutation"))) continue;
            String key = "ssx.gql.access." + root.getName() + ".fields";
            List<String> allowed = List.of(environment.getRequiredProperty(key).split(","));
            // 이력은 복원으로만, 발행 이벤트는 전용 명령으로만 변경한다. 공통 CRUD는 스키마에 남아도 거부한다.
            List<String> denied = switch (root.getName()) {
                case "ShareHistoryMutation", "CmsContentPubEventMutation" -> List.of("add", "edit", "remove");
                default -> List.of();
            };
            for (String name : denied) {
                assertNotNull(root.getFieldDefinition(name), key + "." + name);
            }
            for (GraphQLFieldDefinition field : root.getFieldDefinitions()) {
                assertEquals(
                        !denied.contains(field.getName()),
                        allowed.contains(field.getName()),
                        key + "." + field.getName());
            }
        }
    }
}
