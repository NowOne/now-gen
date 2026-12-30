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
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.graphql.service.HrGroupGqlService;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.graphql.ExecutionGraphQlResponse;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;

class HrGroupMutationGqlControllerTest {
    private final HrGroupGqlService service = mock(HrGroupGqlService.class);
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final HrGroupMutationGqlController controller = new HrGroupMutationGqlController(service, logged);
    private final CmRequestContext request = new CmRequestContext("req", "session", "company");

    /** A가 부서 등록 시 C를 지정해도 등록자와 수정자는 모두 로그인한 A여야 한다. */
    @Test
    void usesLoginActorOnAdd() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("A").build());
        HrGroup.Input input = HrGroup.Input.builder()
                .groupType("DEPT")
                .insertUser("C")
                .updateUser("C")
                .build();

        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> controller.add(input, null));

        ArgumentCaptor<HrGroup.DTO> added = ArgumentCaptor.forClass(HrGroup.DTO.class);
        verify(service).add(added.capture());
        assertEquals("A", added.getValue().getInsertUser());
        assertEquals("A", added.getValue().getUpdateUser());
    }

    /** 부서와 가상그룹 모두 감사 필드의 생략·다른 값 지정과 무관하게 회사는 요청 컨텍스트, 처리자는 로그인에서 가져온다. */
    @ParameterizedTest
    @CsvSource({"DEPT,C", "DEPT,", "VG,C", "VG,"})
    void keepsBusinessFieldsAndUsesCurrentActor(String type, String supplied) {
        when(logged.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("A").build(),
                        CmUserInfo.builder().oid("B").build());
        HrGroup.Input input = HrGroup.Input.builder()
                .oid("group")
                .compOid("other")
                .ownerOid("owner")
                .groupType(type)
                .groupName("기획")
                .insertUser(supplied)
                .insertTime(1L)
                .updateUser(supplied)
                .updateTime(2L)
                .build();

        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
            controller.add(input, null);
            controller.edit(input, null);
        });

        ArgumentCaptor<HrGroup.DTO> added = ArgumentCaptor.forClass(HrGroup.DTO.class);
        ArgumentCaptor<HrGroup.DTO> edited = ArgumentCaptor.forClass(HrGroup.DTO.class);
        verify(service).add(added.capture());
        verify(service).edit(edited.capture());
        assertEquals("A", added.getValue().getInsertUser());
        assertEquals("A", added.getValue().getUpdateUser());
        assertNull(edited.getValue().getInsertUser());
        assertEquals("B", edited.getValue().getUpdateUser());
        for (HrGroup.DTO row : List.of(added.getValue(), edited.getValue())) {
            assertEquals("company", row.getCompOid());
            assertEquals("group", row.getOid());
            assertEquals("owner", row.getOwnerOid());
            assertEquals(type, row.getGroupType());
            assertEquals("기획", row.getGroupName());
            assertNull(row.getInsertTime());
            assertNull(row.getUpdateTime());
        }
    }

    /** 입력에 C가 있어도 로그인 사용자 또는 OID가 없거나 비어 있으면 등록과 수정 모두 서비스 호출 전에 거부한다. */
    @Test
    void rejectsMissingActor() {
        when(logged.loginUser()).thenReturn(null);
        assertRejected(request, CmErrorCode.ACCESS_DENIED);
        for (CmUserInfo user : List.of(
                CmUserInfo.builder().build(),
                CmUserInfo.builder().oid("").build(),
                CmUserInfo.builder().oid("  ").build())) {
            when(logged.loginUser()).thenReturn(user);
            assertRejected(request, CmErrorCode.ACCESS_DENIED);
        }
    }

    /** 회사 선택이 없으면 입력에 회사가 있어도 공통 회사 검사를 통과할 수 없다. */
    @Test
    void rejectsMissingCompany() {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("A").build());
        assertRejected(new CmRequestContext("req", "session", null), CmErrorCode.NULL_ERROR);
    }

    private void assertRejected(CmRequestContext context, CmErrorCode expected) {
        HrGroup.Input input = HrGroup.Input.builder()
                .compOid("other")
                .insertUser("C")
                .updateUser("C")
                .build();
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            CmException add = assertThrows(CmException.class, () -> controller.add(input, null));
            CmException edit = assertThrows(CmException.class, () -> controller.edit(input, null));
            assertEquals(expected.getErrorId(), add.getErrorId());
            assertEquals(expected.getErrorId(), edit.getErrorId());
        });
        verifyNoInteractions(service);
    }

    /** 실제 GraphQL 등록과 상속된 수정 매핑 모두 요청의 감사 필드 대신 로그인 OID를 서비스로 전달한다. */
    @Test
    void bindsGroupMutations() {
        String schema = """
                type Query { health: Boolean }
                type Mutation { hrGroup: HrGroupMutation }
                input HrGroupInput { oid: String, groupType: String, insertUser: String, updateUser: String }
                type HrGroup { insertUser: String, updateUser: String }
                type HrGroupMutation {
                    add(input: HrGroupInput): HrGroup
                    edit(input: HrGroupInput): HrGroup
                }
                """;
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid("A").build());
        when(service.add(any(HrGroup.DTO.class))).thenAnswer(call -> call.getArgument(0));
        when(service.edit(any(HrGroup.DTO.class))).thenAnswer(call -> call.getArgument(0));
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(HrGroupMutationGqlController.class, () -> controller);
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
                    mutation { hrGroup {
                        add(input: {groupType:"DEPT", insertUser:"C"}) { insertUser updateUser }
                        edit(input: {oid:"group", updateUser:"C"}) { updateUser }
                    } }
                    """;
            DefaultExecutionGraphQlRequest operation = new DefaultExecutionGraphQlRequest(
                    mutation, null, Map.of(), Map.of(), request.getRequestId(), Locale.ROOT);
            ExecutionGraphQlResponse result = ScopedValue.where(CmScopedHelper.CTX, request)
                    .call(() -> execution.execute(operation).block(Duration.ofSeconds(10)));
            assertEquals(List.of(), result.getErrors());
            Map<String, String> added = Map.of("insertUser", "A", "updateUser", "A");
            assertEquals(
                    Map.of("hrGroup", Map.of("add", added, "edit", Map.of("updateUser", "A"))),
                    result.getExecutionResult().getData());
        }
    }
}
