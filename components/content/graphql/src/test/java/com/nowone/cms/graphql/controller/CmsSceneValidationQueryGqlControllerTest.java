package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.util.CmsSceneValidator.ValidationError;
import com.nowone.cms.graphql.controller.CmsSceneValidationQueryGqlController.CmsSceneValidationQueryGate;
import graphql.ExecutionInput;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.DataFetcher;
import graphql.schema.FieldCoordinates;
import graphql.schema.GraphQLCodeRegistry;
import graphql.schema.GraphQLSchema;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/**
 * 관리자 Scene 검증의 SDL·애너테이션·응답·인가를 확인한다.
 *
 * <p>발행 이벤트 테스트와 같이 실제 SDL에 명시적 data fetcher를 연결해 GraphQL Java로 실행한다.
 * Spring의 자동 바인딩 자체는 관리자 서버가 수행한다.</p>
 */
@ExtendWith(MockitoExtension.class)
class CmsSceneValidationQueryGqlControllerTest {

    private static final String COMPANY = "company-1";
    private static final String VALID_DRAFT = """
            {"schemaVersion":"1.0","id":"draft"}
            """;

    @Mock
    private LoggedInfoService loggedInfoService;

    private CmsSceneValidationQueryGqlController controller;

    @BeforeEach
    void setUp() {
        controller = new CmsSceneValidationQueryGqlController(loggedInfoService);
    }

    /** 정상 초안에는 빈 목록, 같은 문서의 실행용 검증에는 경로·원인·코드가 반환된다. */
    @Test
    void 실제_스키마로_정상_초안과_실행용_오류_목록을_조회한다() throws Exception {
        loginAs("ADMIN");
        GraphQLSchema schema = schema();
        Class<CmsSceneValidationQueryGqlController> controllerType = CmsSceneValidationQueryGqlController.class;
        assertNotNull(controllerType.getAnnotation(Controller.class));
        String queryField = controllerType
                .getMethod("gateQuery")
                .getAnnotation(QueryMapping.class)
                .name();
        String queryType = controllerType.getAnnotation(SchemaMapping.class).typeName();
        Method validate = controllerType.getMethod("validate", String.class, boolean.class);
        String validationField = validate.getAnnotation(SchemaMapping.class).field();
        Parameter[] parameters = validate.getParameters();
        String sceneArgument = parameters[0].getAnnotation(Argument.class).name();
        String runtimeArgument = parameters[1].getAnnotation(Argument.class).name();

        // 명시적 data fetcher는 자동 바인딩의 실제 애너테이션 이름을 사용한다.
        GraphQLCodeRegistry codeRegistry = GraphQLCodeRegistry.newCodeRegistry(schema.getCodeRegistry())
                .dataFetcher(
                        FieldCoordinates.coordinates("Query", queryField),
                        (DataFetcher<CmsSceneValidationQueryGate>) environment -> controller.gateQuery())
                .dataFetcher(
                        FieldCoordinates.coordinates(queryType, validationField),
                        (DataFetcher<List<ValidationError>>) environment -> controller.validate(
                                environment.getArgument(sceneArgument), environment.getArgument(runtimeArgument)))
                .build();
        GraphQL graphQL = GraphQL.newGraphQL(schema.transform(builder -> builder.codeRegistry(codeRegistry)))
                .build();

        ExecutionResult authoring = execute(graphQL, false);
        assertEquals(List.of(), authoring.getErrors());
        assertEquals(Map.of("cmsSceneValidation", Map.of("validate", List.of())), authoring.getData());
        ExecutionResult runtime = execute(graphQL, true);
        assertEquals(List.of(), runtime.getErrors());
        assertEquals(
                Map.of(
                        "cmsSceneValidation",
                        Map.of(
                                "validate",
                                List.of(
                                        Map.of(
                                                "path", "cntBody.name",
                                                "reason", "필수 문자열이 없습니다.",
                                                "code", "DATA_VALIDATE_ERROR"),
                                        Map.of(
                                                "path", "cntBody.scene",
                                                "reason", "필수 객체가 없습니다.",
                                                "code", "DATA_VALIDATE_ERROR"),
                                        Map.of(
                                                "path", "cntBody.assets",
                                                "reason", "필수 배열이 없습니다.",
                                                "code", "DATA_VALIDATE_ERROR"),
                                        Map.of(
                                                "path", "cntBody.objects",
                                                "reason", "필수 배열이 없습니다.",
                                                "code", "DATA_VALIDATE_ERROR")))),
                runtime.getData());
    }

    /** 익명 요청에는 검증 데이터를 반환하지 않는다. */
    @Test
    void 미로그인_사용자는_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> controller.validate(VALID_DRAFT, false));
        assertEquals(CmErrorCode.NOT_LOGIN.getErrorId(), exception.getErrorId());
    }

    /** 로그인 및 정상 스키마 컨텍스트만으로는 충분하지 않으며 관리자 역할이 필요하다. */
    @Test
    void 관리자_역할이_없는_로그인_사용자는_거부한다() {
        loginAs("USER");
        CmException exception =
                assertThrows(CmException.class, () -> inScope(() -> controller.validate(VALID_DRAFT, false)));
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 관리자 세션이라도 신뢰된 요청 스키마가 없으면 기존 CMS 경계에서 거부된다. */
    @Test
    void 요청_컨텍스트가_없는_관리자는_거부한다() {
        loginAs("ADMIN");
        CmException exception = assertThrows(CmException.class, () -> controller.validate(VALID_DRAFT, false));
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 공통 인프라의 요청 컨텍스트에서 실제 GraphQL operation을 수행한다. */
    private ExecutionResult execute(GraphQL graphQL, boolean runtime) throws IOException {
        String query = CmsSchema.read("validate-scene.graphql");
        return inScope(() -> graphQL.execute(ExecutionInput.newExecutionInput()
                .query(query)
                .variables(Map.of("sceneJson", VALID_DRAFT, "runtime", runtime))
                .build()));
    }

    private <T> T inScope(Supplier<T> work) {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", COMPANY, "schema-1");
        return ScopedValue.where(CmScopedHelper.CTX, context).call(work::get);
    }

    private void loginAs(String role) {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid("user-1")
                        .compOid(COMPANY)
                        .role(role)
                        .build());
    }

    /** 실제 공통·루트·검증 SDL로 스키마를 조립한다. */
    private GraphQLSchema schema() throws IOException {
        return CmsSchema.assemble("scenevalidation");
    }
}
