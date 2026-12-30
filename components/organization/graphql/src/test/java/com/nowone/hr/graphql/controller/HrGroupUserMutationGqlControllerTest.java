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
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.graphql.ExecutionGraphQlResponse;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;

class HrGroupUserMutationGqlControllerTest {

    private final HrGroupUserGqlService service = mock(HrGroupUserGqlService.class);
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final HrGroupUserMutationGqlController controller = new HrGroupUserMutationGqlController(service, logged);
    private final CmRequestContext request = new CmRequestContext("req", "session", "company");

    /** 삭제 요청은 관계 OID만 받으므로 서비스에 전달할 처리자는 서버에서 채워야 한다. */
    @Test
    void identifiesRemovalActor() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        controller.remove("membership", null);

        ArgumentCaptor<HrGroupUser.DTO> change = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        verify(service).remove(change.capture());
        assertEquals("membership", change.getValue().getOid());
        assertEquals("admin", change.getValue().getUpdateUser());
    }

    /** 대상과 등록자·수정자를 다르게 지정해도 대상과 회사는 유지하고 실제 관리자를 기록한다. */
    @Test
    void ignoresForgedActorOnAddAndEdit() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        HrGroupUser.Input input = HrGroupUser.Input.builder()
                .oid("membership")
                .userOid("target")
                .insertUser("forged")
                .updateUser("other")
                .build();
        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
            controller.add(input, null);
            controller.edit(input, null);
        });

        ArgumentCaptor<HrGroupUser.DTO> added = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        ArgumentCaptor<HrGroupUser.DTO> edited = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        verify(service).add(added.capture());
        verify(service).edit(edited.capture());
        assertEquals("admin", added.getValue().getInsertUser());
        assertNull(edited.getValue().getInsertUser());
        for (HrGroupUser.DTO row : List.of(added.getValue(), edited.getValue())) {
            assertEquals("company", row.getCompOid());
            assertEquals("target", row.getUserOid());
            assertEquals("admin", row.getUpdateUser());
        }
    }

    /** 로그인 정보가 없거나 OID가 공백이면 입력에 처리자가 있어도 세 변경 모두 저장 전에 거부한다. */
    @Test
    void rejectsMissingActor() {
        HrGroupUser.Input input =
                HrGroupUser.Input.builder().updateUser("forged").build();
        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
            rejectChanges(input);
            when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid(" ").build());
            rejectChanges(input);
        });
        verifyNoInteractions(service);
    }

    private void rejectChanges(HrGroupUser.Input input) {
        assertThrows(CmException.class, () -> controller.add(input, null));
        assertThrows(CmException.class, () -> controller.edit(input, null));
        assertThrows(CmException.class, () -> controller.remove("membership", null));
    }

    /** 처리자 필드를 생략한 GraphQL 요청도 세 매핑 모두 로그인 OID를 서비스까지 전달한다. */
    @Test
    void bindsActorInGraphqlMappings() {
        // 소속 변경에 필요한 필드만 구성해 다른 도메인과 사용자 정의 스칼라 의존성을 제외한다.
        String schema = """
                type Query { health: Boolean }
                type Mutation { hrGroupUser: HrGroupUserMutation }
                input HrGroupUserInput { oid: String, userOid: String }
                type HrGroupUser { updateUser: String }
                type HrGroupUserMutation {
                    add(input: HrGroupUserInput): HrGroupUser
                    edit(input: HrGroupUserInput): HrGroupUser
                    remove(oid: String!): HrGroupUser
                }
                """;
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("admin").build());
        when(service.add(any(HrGroupUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        when(service.edit(any(HrGroupUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        when(service.remove(any(HrGroupUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(HrGroupUserMutationGqlController.class, () -> controller);
            context.refresh();
            AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
            configurer.setApplicationContext(context);
            configurer.afterPropertiesSet();
            GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                    .schemaResources(new ByteArrayResource(schema.getBytes(StandardCharsets.UTF_8)))
                    .configureRuntimeWiring(configurer)
                    .build();
            DefaultExecutionGraphQlService execution = new DefaultExecutionGraphQlService(source);
            String mutation = """
                    mutation { hrGroupUser {
                        add(input: {userOid:"target"}) { updateUser }
                        edit(input: {oid:"membership"}) { updateUser }
                        remove(oid:"membership") { updateUser }
                    } }
                    """;
            DefaultExecutionGraphQlRequest operation = new DefaultExecutionGraphQlRequest(
                    mutation, null, Map.of(), Map.of(), request.getRequestId(), Locale.ROOT);
            ExecutionGraphQlResponse result = ScopedValue.where(CmScopedHelper.CTX, request)
                    .call(() -> execution.execute(operation).block(Duration.ofSeconds(10)));
            assertEquals(List.of(), result.getErrors());
            Map<String, String> actor = Map.of("updateUser", "admin");
            assertEquals(
                    Map.of("hrGroupUser", Map.of("add", actor, "edit", actor, "remove", actor)),
                    result.getExecutionResult().getData());
        }
    }
}
