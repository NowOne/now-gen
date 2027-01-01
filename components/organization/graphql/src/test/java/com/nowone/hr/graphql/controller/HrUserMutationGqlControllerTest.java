package com.nowone.hr.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.graphql.service.HrUserGqlService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.graphql.ExecutionGraphQlResponse;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;

class HrUserMutationGqlControllerTest {
    private final HrUserGqlService service = mock(HrUserGqlService.class);
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final HrUserMutationGqlController controller = new HrUserMutationGqlController(service, logged);

    /** 위조한 감사 정보는 제거하고 로그인한 관리자의 OID와 원본 비교용 시각만 전달한다. */
    @Test
    void usesAuthenticatedActor() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        HrUser.Input input = HrUser.Input.builder()
                .oid("target")
                .updateUser("other")
                .insertUser("other")
                .insertTime(1L)
                .updateTime(1L)
                .deleteUser("other")
                .deleteTime(1L)
                .build();

        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .run(() -> controller.edit(input, null));

        ArgumentCaptor<HrUser.DTO> change = ArgumentCaptor.forClass(HrUser.DTO.class);
        verify(service).edit(change.capture());
        assertEquals("admin", change.getValue().getUpdateUser());
        assertNull(change.getValue().getInsertUser());
        assertNull(change.getValue().getInsertTime());
        assertEquals(1L, change.getValue().getUpdateTime());
        assertNull(change.getValue().getDeleteUser());
        assertNull(change.getValue().getDeleteTime());
    }

    /** 미인증 관리 요청에 수정자를 직접 지정해도 업무 서비스에는 전달하지 않는다. */
    @Test
    void rejectsMissingActor() {
        HrUser.Input input =
                HrUser.Input.builder().oid("target").updateUser("forged").build();
        assertThrows(
                CmException.class,
                () -> ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                        .run(() -> controller.edit(input, null)));
        verifyNoInteractions(service);
    }

    /** 입력에 다른 회사를 지정하면 요청 회사로 바꾸어 저장하지 않고 서비스 호출 전에 거절한다. */
    @Test
    void rejectsForeignTarget() {
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").compOid("A").build());
        HrUser.Input input = HrUser.Input.builder().oid("target").compOid("B").build();
        assertThrows(
                CmException.class,
                () -> ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                        .run(() -> controller.edit(input, null)));
        verifyNoInteractions(service);
    }

    /** 삭제 거부 기록에 사용할 대상과 실제 관리자 OID를 서비스까지 전달한다. */
    @Test
    void identifiesRejectedRemoval() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        when(service.remove(any(HrUser.DTO.class)))
                .thenThrow(new CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED));
        assertThrows(CmException.class, () -> controller.remove("target", null));
        ArgumentCaptor<HrUser.DTO> change = ArgumentCaptor.forClass(HrUser.DTO.class);
        verify(service).remove(change.capture());
        assertEquals("target", change.getValue().getOid());
        assertEquals("admin", change.getValue().getUpdateUser());
    }

    /** 관리자 서버의 실제 열거형과 입력·응답을 사용해 휴직·복직 두 방향의 바인딩을 검사한다. */
    @Test
    void bindsLeaveAndReturn() throws java.io.IOException {
        String sdl = new ClassPathResource("graphqlall/hr/hr.user.graphqls").getContentAsString(StandardCharsets.UTF_8);
        String statuses = definition(sdl, "enum UserStatusType");
        org.junit.jupiter.api.Assertions.assertTrue(statuses.contains("LEAVE"), "관리자 상태 목록에 휴직 누락");
        org.junit.jupiter.api.Assertions.assertTrue(statuses.contains("CHANGE_PW"));
        // 다른 도메인과 사용자 조회를 제외하고 실제 변경 요청에 쓰이는 선언만 구성한다.
        String responseField = definition(sdl, "type HrUser implements")
                .lines()
                .filter(line -> line.trim().startsWith("userStatus:"))
                .findFirst()
                .orElseThrow();
        String schema = String.join(
                "\n",
                statuses,
                definition(sdl, "input HrUserInput"),
                "type HrUser { " + responseField + " }",
                definition(sdl, "type HrUserMutation"),
                "type Query { health: Boolean }",
                definition(sdl, "extend type Mutation").replace("extend ", ""));
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        when(service.edit(any(HrUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(HrUserMutationGqlController.class, () -> controller);
            context.refresh();
            AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
            configurer.setApplicationContext(context);
            configurer.afterPropertiesSet();
            GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                    .schemaResources(new ByteArrayResource(schema.getBytes(StandardCharsets.UTF_8)))
                    .configureRuntimeWiring(configurer)
                    .build();
            DefaultExecutionGraphQlService execution = new DefaultExecutionGraphQlService(source);
            for (String status : List.of("LEAVE", "ACTIVE")) {
                String mutation = """
                    mutation { hrUser { edit(input: {oid:"u1", userId:"u1", userName:"A", userStatus:%s}) {
                        userStatus
                    } } }
                    """.formatted(status);
                ExecutionGraphQlResponse response = execute(execution, mutation);
                assertEquals(List.of(), response.getErrors());
                assertEquals(
                        Map.of("hrUser", Map.of("edit", Map.of("userStatus", status))),
                        response.getExecutionResult().getData());
            }
            // 실제 삭제 매핑이 거부 예외를 GraphQL 오류로 반환하고 로그인한 처리자를 전달한다.
            when(service.remove(any(HrUser.DTO.class)))
                    .thenThrow(new CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED));
            ExecutionGraphQlResponse removal =
                    execute(execution, "mutation { hrUser { remove(oid: \"u1\") { userStatus } } }");
            assertEquals(1, removal.getErrors().size());
            assertEquals(
                    List.of("hrUser", "remove"), removal.getErrors().getFirst().getParsedPath());
            ArgumentCaptor<HrUser.DTO> target = ArgumentCaptor.forClass(HrUser.DTO.class);
            verify(service).remove(target.capture());
            assertEquals("admin", target.getValue().getUpdateUser());
            assertEquals("u1", target.getValue().getOid());
        }
    }

    private ExecutionGraphQlResponse execute(DefaultExecutionGraphQlService execution, String mutation) {
        CmRequestContext requestContext = new CmRequestContext("req", "session", "company");
        DefaultExecutionGraphQlRequest request = new DefaultExecutionGraphQlRequest(
                mutation, null, Map.of(), Map.of(), requestContext.getRequestId(), Locale.ROOT);
        return ScopedValue.where(CmScopedHelper.CTX, requestContext)
                .call(() -> execution.execute(request).block(Duration.ofSeconds(10)));
    }

    private static String definition(String source, String name) {
        int start = source.indexOf(name);
        return source.substring(start, source.indexOf('}', start) + 1);
    }
}
