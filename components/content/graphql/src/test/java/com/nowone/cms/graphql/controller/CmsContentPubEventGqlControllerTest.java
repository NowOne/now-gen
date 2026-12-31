package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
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
        LoggedInfoService logged = mock(LoggedInfoService.class);
        when(logged.isLogin()).thenReturn(true);
        when(logged.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("editor").compOid("company").build());
        controller = new CmsContentPubEventMutationGqlController(cmsContentPubEventGqlService, logged);
    }

    /** 발행 상태를 조작하는 일반 입력을 보내면 승인 없이 이벤트를 쓰거나 지울 수 없어야 한다. */
    @Test
    void rejectDirectLifecycleWrites() {
        CmsContentPubEvent.Input input =
                CmsContentPubEvent.Input.builder().pubStatus("PUBLISHED").build();
        assertThrows(CmException.class, () -> inScope(() -> controller.add(input, null)));
        assertThrows(CmException.class, () -> inScope(() -> controller.edit(input, null)));
        assertThrows(CmException.class, () -> inScope(() -> controller.remove("event", null)));
        verifyNoInteractions(cmsContentPubEventGqlService);
    }

    /** 회사가 다르면 예약·취소·재시도·즉시 발행·중단을 모두 위임 전에 거부한다. */
    @Test
    void denyCrossCompanyCommands() {
        LoggedInfoService logged = mock(LoggedInfoService.class);
        when(logged.isLogin()).thenReturn(true);
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("editor").compOid("other").build());
        controller = new CmsContentPubEventMutationGqlController(cmsContentPubEventGqlService, logged);
        assertThrows(CmException.class, () -> inScope(() -> controller.schedule("content", 123L, "revision")));
        assertThrows(CmException.class, () -> inScope(() -> controller.cancel("event")));
        assertThrows(CmException.class, () -> inScope(() -> controller.requeue("event")));
        assertThrows(CmException.class, () -> inScope(() -> controller.publishNow("event")));
        assertThrows(CmException.class, () -> inScope(() -> controller.unpublish("event")));
        verifyNoInteractions(cmsContentPubEventGqlService);
    }

    /** 예약 대상이 편집 중 바뀌지 않도록 작업 리비전 확인값을 요청에 요구한다. */
    @Test
    void requireExpectedDraftOnSchedule() throws IOException {
        graphql.schema.GraphQLFieldDefinition schedule =
                schema().getObjectType("CmsContentPubEventMutation").getFieldDefinition("schedule");
        for (String name : List.of("cntOid", "scheduledTime", "draftRevOid")) {
            assertTrue(
                    graphql.schema.GraphQLTypeUtil.isNonNull(
                            schedule.getArgument(name).getType()),
                    name);
        }
    }

    @Test
    void 예약은_컨텍스트_회사와_시각을_위임한다() {
        CmsContentPubEvent.DTO result = result("SCHEDULED");
        when(cmsContentPubEventGqlService.schedule("content", 123L, "revision")).thenReturn(result);
        assertSame(result, inScope(() -> controller.schedule("content", 123L, "revision")));
        verify(cmsContentPubEventGqlService).schedule("content", 123L, "revision");
    }

    /** 즉시 발행과 예약은 별도 명령이다. 예약 시각 또는 사용자가 확인한 버전이 없으면 거부한다. */
    @Test
    void rejectUnconfirmedSchedule() {
        assertThrows(CmException.class, () -> inScope(() -> controller.schedule("content", null, "revision")));
        assertThrows(CmException.class, () -> inScope(() -> controller.schedule("content", 123L, " ")));
        verifyNoInteractions(cmsContentPubEventGqlService);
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
        when(cmsContentPubEventGqlService.schedule("content", 123L, "revision")).thenThrow(duplicate);
        assertSame(
                duplicate,
                assertThrows(CmException.class, () -> inScope(() -> controller.schedule("content", 123L, "revision"))));
    }

    @Test
    void 다섯_매핑의_인자와_반환형이_SDL과_일치한다() throws Exception {
        assertEquals(
                "CmsContentPubEventMutation",
                controller.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertMapping(
                controller.getClass().getMethod("schedule", String.class, Long.class, String.class),
                "schedule",
                List.of("cntOid", "scheduledTime", "draftRevOid"));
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

    /** 운영자가 버전을 확인하고 실행하는 화면의 세 문서를 배포 스키마에서 검증한다. */
    @Test
    void validatePublicationCommands() throws IOException {
        GraphQLSchema schema = CmsSchema.assemble("content", "contentreview", "contentrevision");
        CmsSchema.validate(schema, "publicationCmsContent");
        CmsSchema.validate(schema, "publishImmediatelyCmsContent");
        CmsSchema.validate(schema, "stopPublicationCmsContent");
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
