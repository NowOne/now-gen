package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.graphql.service.CmsWebhookEventGqlService;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.DataFetcher;
import graphql.schema.FieldCoordinates;
import graphql.schema.GraphQLCodeRegistry;
import graphql.schema.GraphQLSchema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 웹훅 이력 공개 operation의 위임·실패 응답·실제 SDL/UI 계약을 검증한다. */
class CmsWebhookEventGqlControllerTest {

    /** FAILED의 재예약 결과를 그대로 반환한다. 상태 전이 자체는 업무 서비스 테스트가 담당한다. */
    @Test
    void retryDelegatesWithoutTenant() {
        CmsWebhookEventGqlService cmsWebhookEventGqlService = mock(CmsWebhookEventGqlService.class);
        CmsWebhookEventMutationGqlController controller = controller(cmsWebhookEventGqlService);
        CmsWebhookEvent.DTO result = CmsWebhookEvent.DTO
                .builder()
                .oid("event")
                .status("PENDING")
                .retryCount(2)
                .scheduledTime(123L)
                .build();
        when(cmsWebhookEventGqlService.retry("event")).thenReturn(result);
        assertSame(result, controller.retry("event"));
        verify(cmsWebhookEventGqlService).retry("event");
    }

    /** 웹훅 식별자 외 회사 조건이나 요청 컨텍스트를 추가하지 않는다. 빈 목록도 보존한다. */
    @Test
    void historyDelegatesWithoutTenant() {
        CmsWebhookEventGqlService cmsWebhookEventGqlService = mock(CmsWebhookEventGqlService.class);
        CmsWebhookEventQueryGqlController controller =
                new CmsWebhookEventQueryGqlController(cmsWebhookEventGqlService, mock(LoggedInfoService.class));
        List<CmsWebhookEvent.DTO> result =
                List.of(CmsWebhookEvent.DTO.builder().oid("event").build());
        when(cmsWebhookEventGqlService.listByWebhook("hook")).thenReturn(result);
        when(cmsWebhookEventGqlService.listByWebhook("empty")).thenReturn(List.of());
        assertSame(result, controller.listByWebhook("hook"));
        assertTrue(controller.listByWebhook("empty").isEmpty());
        verify(cmsWebhookEventGqlService).listByWebhook("hook");
        verify(cmsWebhookEventGqlService).listByWebhook("empty");
    }

    /** FAILED가 아닌 대상의 도메인 오류를 동일 인스턴스로 전달한다. */
    @Test
    void retryPreservesDomainError() {
        CmsWebhookEventGqlService cmsWebhookEventGqlService = mock(CmsWebhookEventGqlService.class);
        CmException failure = new CmException(CmErrorCode.INVALID_STATUS);
        when(cmsWebhookEventGqlService.retry("success")).thenThrow(failure);
        assertSame(
                failure,
                assertThrows(
                        CmException.class,
                        () -> controller(cmsWebhookEventGqlService).retry("success")));
    }

    /** 실제 매핑과 등록된 두 UI 문서가 SDL에 일치하며 기존 CRUD도 남아 있다. */
    @Test
    void schemaAndUiDeclareOperations() throws Exception {
        GraphQLSchema schema = CmsSchema.assemble("webhookevent");
        CmsWebhookGqlControllerTest.assertMapping(
                CmsWebhookEventMutationGqlController.class, "retry", "oid", CmsWebhookEvent.DTO.class);
        CmsWebhookGqlControllerTest.assertMapping(
                CmsWebhookEventQueryGqlController.class, "listByWebhook", "webhookOid", List.class);
        for (String operation : List.of("add", "edit", "remove", "retry")) {
            assertNotNull(schema.getObjectType("CmsWebhookEventMutation").getFieldDefinition(operation));
        }
        assertNotNull(schema.getObjectType("CmsWebhookEventQuery").getFieldDefinition("listByWebhook"));
        CmsSchema.validate(schema, "retryCmsWebhookEvent");
        CmsSchema.validate(schema, "listByWebhookCmsWebhookEvent");
    }

    /** 명시적 fetcher로 GraphQL 실행 오류 경로를 검증한다. Spring 자동 바인딩 검증은 아니다. */
    @Test
    void invalidRetryBecomesGraphqlError() throws Exception {
        CmsWebhookEventGqlService cmsWebhookEventGqlService = mock(CmsWebhookEventGqlService.class);
        when(cmsWebhookEventGqlService.retry("success")).thenThrow(new CmException(CmErrorCode.INVALID_STATUS));
        CmsWebhookEventMutationGqlController controller = controller(cmsWebhookEventGqlService);
        GraphQLSchema schema = CmsSchema.assemble("webhookevent");
        GraphQLCodeRegistry registry = GraphQLCodeRegistry.newCodeRegistry(schema.getCodeRegistry())
                .dataFetcher(
                        FieldCoordinates.coordinates("Mutation", "cmsWebhookEvent"),
                        (DataFetcher<Map<String, Object>>) environment -> Map.of())
                .dataFetcher(FieldCoordinates.coordinates("CmsWebhookEventMutation", "retry"), (DataFetcher<
                                CmsWebhookEvent.DTO>)
                        environment -> controller.retry(environment.getArgument("oid")))
                .build();
        ExecutionResult result = GraphQL.newGraphQL(schema.transform(builder -> builder.codeRegistry(registry)))
                .build()
                .execute("mutation { cmsWebhookEvent { retry(oid: \"success\") { oid } } }");
        assertEquals(1, result.getErrors().size());
        assertEquals(
                List.of("cmsWebhookEvent", "retry"), result.getErrors().get(0).getPath());
    }

    /** GraphQL 서비스와 로그인 서비스를 목 처리하여 tenant 의존이 없음을 확인한다. */
    private CmsWebhookEventMutationGqlController controller(CmsWebhookEventGqlService cmsWebhookEventGqlService) {
        return new CmsWebhookEventMutationGqlController(cmsWebhookEventGqlService, mock(LoggedInfoService.class));
    }
}
