package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.graphql.service.CmsRouteGqlService;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * SDL 텍스트·매핑 반사·직접 호출 위임의 세 경계에서 라우트 공개 계약을 검증한다.
 * Spring GraphQL 런타임 바인딩 검증은 관리자 서버 CmsGraphqlSchemaTest가 담당한다.
 */
@ExtendWith(MockitoExtension.class)
class CmsRouteGqlControllerTest {
    @Mock
    private CmsRouteGqlService cmsRouteGqlService;

    @Mock
    private LoggedInfoService loggedInfoService;

    private CmsRouteQueryGqlController queryController;
    private CmsRouteMutationGqlController mutationController;

    /** 기존 콘텐츠 컨트롤러 테스트처럼 mock 서비스와 컨트롤러를 직접 구성한다. */
    @BeforeEach
    void 준비한다() {
        queryController = new CmsRouteQueryGqlController(cmsRouteGqlService, loggedInfoService);
        mutationController = new CmsRouteMutationGqlController(cmsRouteGqlService, loggedInfoService);
    }

    @Test
    void 실제_SDL에_해석_결과와_조회_변경_계약이_선언되어_있다() throws IOException {
        String sdl = CmsSchema.source("route");
        String result = typeBody(sdl, "CmsRouteResolveResult");
        assertTrue(
                Pattern.compile("\\broute\\s*:\\s*CmsRoute\\b").matcher(result).find());
        assertTrue(Pattern.compile("\\bcontent\\s*:\\s*CmsContent\\b")
                .matcher(result)
                .find());
        assertTrue(Pattern.compile("resolve\\s*\\(\\s*locale\\s*:\\s*String\\s*,\\s*path\\s*:\\s*String!\\s*\\)"
                        + "\\s*:\\s*CmsRouteResolveResult\\b")
                .matcher(typeBody(sdl, "CmsRouteQuery"))
                .find());
        String mutation = typeBody(sdl, "CmsRouteMutation");
        for (String operation : List.of("disable", "enable")) {
            assertTrue(
                    Pattern.compile(operation + "\\s*\\(\\s*oid\\s*:\\s*String!\\s*\\)\\s*:\\s*CmsRoute\\b")
                            .matcher(mutation)
                            .find(),
                    operation);
        }
    }

    @Test
    void 컨트롤러_매핑과_인자_이름이_SDL과_일치한다() throws ReflectiveOperationException {
        assertEquals(
                "CmsRouteQuery",
                CmsRouteQueryGqlController.class
                        .getAnnotation(SchemaMapping.class)
                        .typeName());
        assertEquals(
                "CmsRouteMutation",
                CmsRouteMutationGqlController.class
                        .getAnnotation(SchemaMapping.class)
                        .typeName());
        assertMapping(
                CmsRouteQueryGqlController.class.getMethod("resolve", String.class, String.class),
                "resolve",
                List.of("locale", "path"),
                CmsRoute.ResolveResult.class);
        assertMapping(
                CmsRouteMutationGqlController.class.getMethod("disable", String.class),
                "disable",
                List.of("oid"),
                CmsRoute.DTO.class);
        assertMapping(
                CmsRouteMutationGqlController.class.getMethod("enable", String.class),
                "enable",
                List.of("oid"),
                CmsRoute.DTO.class);
    }

    @Test
    void 해석은_입력_원문을_그대로_위임한다() {
        CmsRoute.ResolveResult result = new CmsRoute.ResolveResult(
                CmsRoute.DTO.builder().oid("route").build(),
                CmsContent.DTO.builder().oid("content").cntBody("게시 본문").build());
        when(cmsRouteGqlService.resolve("KO_KR", "/a/")).thenReturn(result);
        assertSame(result, inScope(() -> queryController.resolve("KO_KR", "/a/")));
        // 회사는 스키마로 구분되므로 위임 인자에는 회사 값이 없다.
        ArgumentCaptor<String> locale = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> path = ArgumentCaptor.forClass(String.class);
        verify(cmsRouteGqlService).resolve(locale.capture(), path.capture());
        assertEquals("KO_KR", locale.getValue());
        assertEquals("/a/", path.getValue());
    }

    @Test
    void 로케일_생략과_해석_실패_null을_보존한다() {
        assertNull(inScope(() -> queryController.resolve(null, "/missing")));
        verify(cmsRouteGqlService).resolve(null, "/missing");
    }

    @Test
    void 비활성화는_oid를_위임한다() {
        CmsRoute.DTO result =
                CmsRoute.DTO.builder().oid("route").itemStatus("DISABLED").build();
        when(cmsRouteGqlService.disable("route")).thenReturn(result);
        assertSame(result, inScope(() -> mutationController.disable("route")));
        // 회사는 스키마로 구분되므로 위임 인자에는 회사 값이 없다.
        ArgumentCaptor<String> oid = ArgumentCaptor.forClass(String.class);
        verify(cmsRouteGqlService).disable(oid.capture());
        assertEquals("route", oid.getValue());
    }

    @Test
    void 재활성화는_oid를_위임한다() {
        CmsRoute.DTO result =
                CmsRoute.DTO.builder().oid("route").itemStatus("ENABLED").build();
        when(cmsRouteGqlService.enable("route")).thenReturn(result);
        assertSame(result, inScope(() -> mutationController.enable("route")));
        // 회사는 스키마로 구분되므로 위임 인자에는 회사 값이 없다.
        ArgumentCaptor<String> oid = ArgumentCaptor.forClass(String.class);
        verify(cmsRouteGqlService).enable(oid.capture());
        assertEquals("route", oid.getValue());
    }

    /** 타입별 본문을 추출해 다른 네임스페이스의 동명 선언으로 오검증하지 않는다. */
    private String typeBody(String sdl, String typeName) {
        Matcher matcher = Pattern.compile("\\btype\\s+" + typeName + "\\s*\\{([^}]*)}", Pattern.DOTALL)
                .matcher(sdl);
        assertTrue(matcher.find(), () -> "SDL 타입이 없다: " + typeName);
        return matcher.group(1);
    }

    /** 메서드·인자 애너테이션과 반환형까지 공개 스키마와 대조한다. */
    private void assertMapping(Method method, String field, List<String> arguments, Class<?> returnType) {
        SchemaMapping mapping = method.getAnnotation(SchemaMapping.class);
        assertNotNull(mapping);
        assertEquals(field, mapping.field());
        assertEquals(returnType, method.getReturnType());
        List<String> names = Arrays.stream(method.getParameters())
                .map(parameter -> {
                    Argument argument = parameter.getAnnotation(Argument.class);
                    assertNotNull(argument);
                    return argument.name();
                })
                .toList();
        assertEquals(arguments, names);
    }

    /** 요청 컨텍스트 회사가 부모 currentCompOid()를 통해 전달되도록 바인딩한다. */
    private <R> R inScope(Supplier<R> work) {
        CmRequestContext context = new CmRequestContext("request", "session", "company", "schema");
        return ScopedValue.where(CmScopedHelper.CTX, context).call(work::get);
    }
}
