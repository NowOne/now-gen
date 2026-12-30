package com.nowone.hr.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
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

class HrMetadataGqlControllerTest {
    private final LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
    private final GqlService<HrUserMeta.DTO, String> userMeta = mock(GqlService.class);
    private final GqlService<HrGroupMeta.DTO, String> groupMeta = mock(GqlService.class);

    /** 같은 OID를 서로 다른 세 조회에 사용해 공통 get 매핑이 각 업무의 소유자와 소속을 돌려주는지 확인한다. */
    @Test
    void separatesMetadataAndMembershipQueries() {
        HrGroupUserGqlService membership = mock(HrGroupUserGqlService.class);
        when(userMeta.get("id"))
                .thenReturn(HrUserMeta.DTO.builder().userOid("user").build());
        when(groupMeta.get("id"))
                .thenReturn(HrGroupMeta.DTO.builder().groupOid("group").build());
        when(membership.get("id"))
                .thenReturn(HrGroupUser.DTO.builder().orgYn("N").build());
        String schema = """
                type Query {
                    hrUserMeta: HrUserMetaQuery
                    hrGroupMeta: HrGroupMetaQuery
                    hrGroupUser: HrGroupUserQuery
                }
                type HrUserMetaQuery { get(oid: String!): HrUserMeta }
                type HrGroupMetaQuery { get(oid: String!): HrGroupMeta }
                type HrGroupUserQuery { get(oid: String!): HrGroupUser }
                type HrUserMeta { userOid: String }
                type HrGroupMeta { groupOid: String }
                type HrGroupUser { orgYn: String }
                """;
        String query = """
                {
                    hrUserMeta { get(oid:"id") { userOid } }
                    hrGroupMeta { get(oid:"id") { groupOid } }
                    hrGroupUser { get(oid:"id") { orgYn } }
                }
                """;
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.registerBean(
                    HrUserMetaQueryGqlController.class,
                    () -> new HrUserMetaQueryGqlController(userMeta, loggedInfoService));
            context.registerBean(
                    HrGroupMetaQueryGqlController.class,
                    () -> new HrGroupMetaQueryGqlController(groupMeta, loggedInfoService));
            context.registerBean(
                    HrGroupUserQueryGqlController.class,
                    () -> new HrGroupUserQueryGqlController(membership, loggedInfoService));
            context.refresh();
            AnnotatedControllerConfigurer configurer = new AnnotatedControllerConfigurer();
            configurer.setApplicationContext(context);
            configurer.afterPropertiesSet();
            GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                    .schemaResources(new ByteArrayResource(schema.getBytes(StandardCharsets.UTF_8)))
                    .configureRuntimeWiring(configurer)
                    .build();
            DefaultExecutionGraphQlRequest request =
                    new DefaultExecutionGraphQlRequest(query, null, Map.of(), Map.of(), "request", Locale.ROOT);
            ExecutionGraphQlResponse response =
                    new DefaultExecutionGraphQlService(source).execute(request).block(Duration.ofSeconds(10));

            assertEquals(List.of(), response.getErrors());
            assertEquals(
                    Map.of(
                            "hrUserMeta", Map.of("get", Map.of("userOid", "user")),
                            "hrGroupMeta", Map.of("get", Map.of("groupOid", "group")),
                            "hrGroupUser", Map.of("get", Map.of("orgYn", "N"))),
                    response.getExecutionResult().getData());
        }
    }

    /** 값만 수정하면 서비스가 저장된 유형을 판단하도록 유형과 소유자는 비워 두고 로그인 처리자를 전달한다. */
    @Test
    void keepsOmittedFieldsOnUserMetaEdit() {
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").build());
        when(userMeta.edit(any(HrUserMeta.DTO.class))).thenAnswer(call -> call.getArgument(0));
        HrUserMeta.Input input = new HrUserMeta.Input();
        input.setOid("plan");
        input.setMetaValue("dept");
        HrUserMetaMutationGqlController controller = new HrUserMetaMutationGqlController(userMeta, loggedInfoService);
        HrUserMeta.DTO result = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .call(() -> controller.edit(input, null));

        assertEquals("plan", result.getOid());
        assertEquals("dept", result.getMetaValue());
        assertEquals("admin", result.getUpdateUser());
        assertNull(result.getUserOid());
        assertNull(result.getMetaType());
    }

    /** 삭제 요청은 OID만 받으므로 사용자·그룹 메타 모두 로그인 처리자를 붙이고 소유자는 덮어쓰지 않는다. */
    @Test
    void identifiesActorForBothRemovals() {
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").build());

        new HrUserMetaMutationGqlController(userMeta, loggedInfoService).remove("plan", null);
        new HrGroupMetaMutationGqlController(groupMeta, loggedInfoService).remove("purpose", null);

        ArgumentCaptor<HrUserMeta.DTO> userChange = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        ArgumentCaptor<HrGroupMeta.DTO> groupChange = ArgumentCaptor.forClass(HrGroupMeta.DTO.class);
        verify(userMeta).remove(userChange.capture());
        verify(groupMeta).remove(groupChange.capture());
        assertEquals("plan", userChange.getValue().getOid());
        assertEquals("admin", userChange.getValue().getUpdateUser());
        assertNull(userChange.getValue().getUserOid());
        assertEquals("purpose", groupChange.getValue().getOid());
        assertEquals("admin", groupChange.getValue().getUpdateUser());
        assertNull(groupChange.getValue().getGroupOid());
    }
}
