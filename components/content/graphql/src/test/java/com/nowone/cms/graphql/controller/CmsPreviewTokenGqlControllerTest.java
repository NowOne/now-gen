package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.graphql.service.CmsPreviewTokenGqlService;
import graphql.schema.GraphQLSchema;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * 미리보기 토큰 컨트롤러의 위임·매핑·실제 SDL 계약을 검증한다.
 *
 * <p>회사는 요청이 아니라 신뢰된 컨텍스트에서 주입되어야 하고, 토큰 원문은 발급 응답에만
 * 노출되어야 한다.</p>
 */
class CmsPreviewTokenGqlControllerTest {

    private static final String COMP_OID = "company-1";

    private CmsPreviewTokenGqlService cmsPreviewTokenGqlService;
    private LoggedInfoService loggedInfoService;
    private CmsPreviewTokenMutationGqlController mutation;
    private CmsPreviewTokenQueryGqlController query;

    private final CmsPreviewToken.Issued issued = CmsPreviewToken.Issued.builder()
            .token("token-raw")
            .cntOid("cnt-1")
            .cntLocale("ko-kr")
            .cntPath("/news/private")
            .expireTime(100L)
            .build();

    /** 실제 컨트롤러에 서비스 목을 주입하여 요청 경계만 검증한다. */
    @BeforeEach
    void 준비한다() {
        cmsPreviewTokenGqlService = mock(CmsPreviewTokenGqlService.class);
        loggedInfoService = mock(LoggedInfoService.class);
        mutation = new CmsPreviewTokenMutationGqlController(cmsPreviewTokenGqlService, loggedInfoService);
        query = new CmsPreviewTokenQueryGqlController(cmsPreviewTokenGqlService, loggedInfoService);
    }

    /** 발급은 컨텍스트의 회사와 요청 값을 그대로 업무 서비스에 전달한다. */
    @Test
    void 발급은_컨텍스트_회사와_요청값을_위임한다() {
        when(cmsPreviewTokenGqlService.issue("cnt-1", "ko-kr", "/news/private", 100L))
                .thenReturn(issued);

        CmsPreviewToken.Issued result = 컨텍스트에서(() -> mutation.issue("cnt-1", "ko-kr", "/news/private", 100L));

        assertSame(issued, result);
        verify(cmsPreviewTokenGqlService).issue("cnt-1", "ko-kr", "/news/private", 100L);
    }

    /** 폐기는 컨텍스트의 회사와 로그인 사용자를 위임에 포함한다. */
    @Test
    void 폐기는_회사와_로그인사용자를_위임한다() {
        CmUserInfo userInfo = CmUserInfo.builder().oid("user-1").build();
        when(loggedInfoService.loginUser()).thenReturn(userInfo);
        CmsPreviewToken.DTO revoked =
                CmsPreviewToken.DTO.builder().oid("token-1").build();
        when(cmsPreviewTokenGqlService.revoke("token-1", "user-1")).thenReturn(revoked);

        CmsPreviewToken.DTO result = 컨텍스트에서(() -> mutation.revoke("token-1"));

        assertSame(revoked, result);
        verify(cmsPreviewTokenGqlService).revoke("token-1", "user-1");
    }

    /** 활성·만료 목록 조회는 컨텍스트의 회사를 사용한다. */
    @Test
    void 목록조회는_컨텍스트_회사를_사용한다() {
        List<CmsPreviewToken.DTO> rows =
                List.of(CmsPreviewToken.DTO.builder().oid("token-1").build());
        when(cmsPreviewTokenGqlService.listActive()).thenReturn(rows);
        when(cmsPreviewTokenGqlService.listExpired()).thenReturn(rows);

        assertSame(rows, 컨텍스트에서(() -> query.listActive()));
        assertSame(rows, 컨텍스트에서(() -> query.listExpired()));
        verify(cmsPreviewTokenGqlService).listActive();
        verify(cmsPreviewTokenGqlService).listExpired();
    }

    /** 매핑 이름과 인자 이름이 SDL 과 일치하는지 확인한다. */
    @Test
    void 매핑의_이름과_인자가_일치한다() throws Exception {
        assertMapping(
                mutation.getClass().getMethod("issue", String.class, String.class, String.class, Long.class),
                "issue",
                List.of("cntOid", "cntLocale", "cntPath", "expireTime"));
        assertMapping(mutation.getClass().getMethod("revoke", String.class), "revoke", List.of("oid"));
        assertMapping(query.getClass().getMethod("listActive"), "listActive", List.of());
        assertMapping(query.getClass().getMethod("listExpired"), "listExpired", List.of());
        assertEquals(
                "CmsPreviewTokenMutation",
                mutation.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertEquals(
                "CmsPreviewTokenQuery",
                query.getClass().getAnnotation(SchemaMapping.class).typeName());
    }

    /** 실제 SDL 에 도메인 조작이 등록되어 있고 범용 CRUD 가 보존되는지 확인한다. */
    @Test
    void SDL에_도메인_조작이_등록되어_있다() throws Exception {
        GraphQLSchema schema = schema();

        assertNotNull(schema.getObjectType("CmsPreviewTokenQuery").getFieldDefinition("listActive"));
        assertNotNull(schema.getObjectType("CmsPreviewTokenQuery").getFieldDefinition("listExpired"));
        for (String operation : List.of("add", "edit", "remove", "issue", "revoke")) {
            assertNotNull(schema.getObjectType("CmsPreviewTokenMutation").getFieldDefinition(operation), operation);
        }
        assertNotNull(schema.getObjectType("CmsPreviewTokenIssued"));
    }

    /** 발급 결과 타입에는 원문만 있고 해시는 없다. */
    @Test
    void 발급결과_타입에는_해시가_없다() throws Exception {
        GraphQLSchema schema = schema();

        assertNotNull(schema.getObjectType("CmsPreviewTokenIssued").getFieldDefinition("token"));
        assertEquals(null, schema.getObjectType("CmsPreviewTokenIssued").getFieldDefinition("tokenHash"));
    }

    /** 신뢰된 요청 컨텍스트를 바인딩한 뒤 작업을 실행한다. */
    private <T> T 컨텍스트에서(java.util.function.Supplier<T> work) {
        CmRequestContext requestContext = new CmRequestContext("request-1", "session-1", COMP_OID, "schema-1");

        return ScopedValue.where(CmScopedHelper.CTX, requestContext).call(work::get);
    }

    /** 실제 SDL 을 파싱해 스키마가 유효한지 확인한다. */
    private GraphQLSchema schema() throws Exception {
        return CmsSchema.assemble("previewtoken");
    }

    /** 반환형과 인자 배열이 아닌 실제 애너테이션의 공개 이름을 비교한다. */
    private void assertMapping(Method method, String operation, List<String> arguments) {
        assertEquals(operation, method.getAnnotation(SchemaMapping.class).field());
        assertEquals(
                arguments,
                Arrays.stream(method.getParameters())
                        .map(parameter ->
                                parameter.getAnnotation(Argument.class).name())
                        .toList());
    }
}
