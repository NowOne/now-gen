package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.graphql.service.CmsContentPubEventGqlService;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.DataFetcher;
import graphql.schema.FieldCoordinates;
import graphql.schema.GraphQLCodeRegistry;
import graphql.schema.GraphQLSchema;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * 라우트 선례처럼 실제 SDL·애너테이션·컨텍스트 위임을 검증한다.
 * 관리자 서버 없이 스키마를 조립하고 UI 문서를 검증하며, 오류 응답은 명시적 data fetcher로
 * GraphQL Java 실행까지 확인한다. Spring GraphQL 자동 resolver 바인딩 검증은 포함하지 않는다.
 */
class CmsContentPubEventGqlControllerTest {
    private CmsContentPubEventGqlService cmsContentPubEventGqlService;
    private CmsContentPubEventMutationGqlController controller;

    @BeforeEach
    void 준비한다() {
        cmsContentPubEventGqlService = mock(CmsContentPubEventGqlService.class);
        controller = new CmsContentPubEventMutationGqlController(
                cmsContentPubEventGqlService, mock(LoggedInfoService.class));
    }

    @Test
    void 예약은_컨텍스트_회사와_시각을_위임한다() {
        CmsContentPubEvent.DTO result = result("SCHEDULED");
        when(cmsContentPubEventGqlService.schedule("content", 123L)).thenReturn(result);
        assertSame(result, inScope(() -> controller.schedule("content", 123L)));
        verify(cmsContentPubEventGqlService).schedule("content", 123L);
    }

    @Test
    void 시각_null은_즉시_발행_예약으로_보존한다() {
        CmsContentPubEvent.DTO result = result("SCHEDULED");
        when(cmsContentPubEventGqlService.schedule("content", null)).thenReturn(result);
        assertSame(result, inScope(() -> controller.schedule("content", null)));
        verify(cmsContentPubEventGqlService).schedule("content", null);
    }

    @Test
    void 즉시_발행은_컨텍스트_회사를_위임한다() {
        CmsContentPubEvent.DTO result = result("PUBLISHED");
        when(cmsContentPubEventGqlService.publishNow("event")).thenReturn(result);
        assertSame(result, inScope(() -> controller.publishNow("event")));
        verify(cmsContentPubEventGqlService).publishNow("event");
    }

    @Test
    void 취소는_컨텍스트_회사를_위임한다() {
        CmsContentPubEvent.DTO result = result("CANCELED");
        when(cmsContentPubEventGqlService.cancel("event")).thenReturn(result);
        assertSame(result, inScope(() -> controller.cancel("event")));
        verify(cmsContentPubEventGqlService).cancel("event");
    }

    @Test
    void 공개해제는_컨텍스트_회사를_위임한다() {
        CmsContentPubEvent.DTO result = result("UNPUBLISHED");
        when(cmsContentPubEventGqlService.unpublish("event")).thenReturn(result);
        assertSame(result, inScope(() -> controller.unpublish("event")));
        verify(cmsContentPubEventGqlService).unpublish("event");
    }

    @Test
    void 재큐잉은_컨텍스트_회사를_위임한다() {
        CmsContentPubEvent.DTO result = result("SCHEDULED");
        when(cmsContentPubEventGqlService.requeue("event")).thenReturn(result);
        assertSame(result, inScope(() -> controller.requeue("event")));
        verify(cmsContentPubEventGqlService).requeue("event");
    }

    @Test
    void 부적법_전이와_중복_오류는_삼키지_않는다() {
        CmException invalid = new CmException(CmErrorCode.INVALID_STATUS);
        when(cmsContentPubEventGqlService.publishNow("published")).thenThrow(invalid);
        assertSame(invalid, assertThrows(CmException.class, () -> inScope(() -> controller.publishNow("published"))));
        CmException duplicate =
                CmException.builder().errorId("DUPLICATE_SCHEDULE").build();
        when(cmsContentPubEventGqlService.schedule("content", null)).thenThrow(duplicate);
        assertSame(
                duplicate, assertThrows(CmException.class, () -> inScope(() -> controller.schedule("content", null))));
    }

    @Test
    void 다섯_매핑의_인자와_반환형이_SDL과_일치한다() throws Exception {
        assertEquals(
                "CmsContentPubEventMutation",
                controller.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertMapping(
                controller.getClass().getMethod("schedule", String.class, Long.class),
                "schedule",
                List.of("cntOid", "scheduledTime"));
        for (String operation : List.of("publishNow", "cancel", "unpublish", "requeue")) {
            assertMapping(controller.getClass().getMethod(operation, String.class), operation, List.of("oid"));
        }
        GraphQLSchema schema = schema();
        assertNotNull(schema.getMutationType().getFieldDefinition("cmsContentPubEvent"));
        graphql.schema.GraphQLObjectType mutation = schema.getObjectType("CmsContentPubEventMutation");
        for (String operation :
                List.of("schedule", "publishNow", "cancel", "unpublish", "requeue", "add", "edit", "remove")) {
            assertNotNull(mutation.getFieldDefinition(operation));
        }
    }

    @Test
    void 실제_UI_등록_다섯_문서는_실제_SDL_조립_스키마에서_유효하다() throws Exception {
        GraphQLSchema schema = schema();
        for (String operation : List.of("schedule", "publishNow", "cancel", "unpublish", "requeue")) {
            String key = operation + "CmsContentPubEvent";
            assertTrue(CmsSchema.validate(schema, key).startsWith("mutation " + key));
        }
    }

    @Test
    void 이미_발행된_이벤트의_즉시발행은_GraphQL_오류_응답이_된다() throws Exception {
        when(cmsContentPubEventGqlService.publishNow("published"))
                .thenThrow(new CmException(CmErrorCode.INVALID_STATUS));
        GraphQLSchema schema = schema();
        GraphQLCodeRegistry codeRegistry = GraphQLCodeRegistry.newCodeRegistry(schema.getCodeRegistry())
                .dataFetcher(
                        FieldCoordinates.coordinates("Mutation", "cmsContentPubEvent"),
                        (DataFetcher<Map<String, Object>>) environment -> Map.of())
                .dataFetcher(FieldCoordinates.coordinates("CmsContentPubEventMutation", "publishNow"), (DataFetcher<
                                CmsContentPubEvent.DTO>)
                        environment -> controller.publishNow(environment.getArgument("oid")))
                .build();
        GraphQL graphQL = GraphQL.newGraphQL(schema.transform(builder -> builder.codeRegistry(codeRegistry)))
                .build();
        ExecutionResult result = inScope(
                () -> graphQL.execute("mutation { cmsContentPubEvent { publishNow(oid: \"published\") { oid } } }"));
        assertEquals(1, result.getErrors().size());
        assertEquals(
                List.of("cmsContentPubEvent", "publishNow"),
                result.getErrors().get(0).getPath());
        verify(cmsContentPubEventGqlService).publishNow("published");
    }

    /** 실제 공통·루트·발행 이벤트 SDL로 미정의 타입까지 검증한다. 서버 빌드는 실행하지 않는다. */
    private GraphQLSchema schema() throws IOException {
        return CmsSchema.assemble("contentpubevent");
    }

    /** 명시적 @Argument 이름을 사용하여 컴파일러 파라미터 이름 설정에 의존하지 않는다. */
    private void assertMapping(Method method, String operation, List<String> arguments) {
        assertEquals(operation, method.getAnnotation(SchemaMapping.class).field());
        assertEquals(CmsContentPubEvent.DTO.class, method.getReturnType());
        assertEquals(
                arguments,
                Arrays.stream(method.getParameters())
                        .map(parameter ->
                                parameter.getAnnotation(Argument.class).name())
                        .toList());
    }

    /** 회사 값은 호출 인자가 아니라 기존 currentCompOid() 경로에서 읽도록 한다. */
    private <R> R inScope(Supplier<R> work) {
        return ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("request", "session", "company", "schema"))
                .call(work::get);
    }

    /** operation별로 반환 객체를 바꾸어 응답을 그대로 전달하는지 확인한다. */
    private CmsContentPubEvent.DTO result(String status) {
        return CmsContentPubEvent.DTO.builder().oid("event").pubStatus(status).build();
    }
}
