package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.graphql.service.CmsContentMediaRefGqlService;
import graphql.schema.GraphQLSchema;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/** 미디어 참조 컨트롤러의 위임·매핑·실제 SDL 계약을 검증한다. 자동 resolver 바인딩은 범위 밖이다. */
class CmsContentMediaRefGqlControllerTest {

    private CmsContentMediaRefGqlService cmsContentMediaRefGqlService;
    private CmsContentMediaRefMutationGqlController mutation;
    private CmsContentMediaRefQueryGqlController query;

    private final CmsContentMediaRef.DTO result =
            CmsContentMediaRef.DTO.builder().oid("ref").build();

    /** 실제 컨트롤러에 서비스 목을 주입하여 요청 경계만 검증한다. */
    @BeforeEach
    void 준비한다() {
        cmsContentMediaRefGqlService = mock(CmsContentMediaRefGqlService.class);
        mutation = new CmsContentMediaRefMutationGqlController(
                cmsContentMediaRefGqlService, mock(LoggedInfoService.class));
        query = new CmsContentMediaRefQueryGqlController(cmsContentMediaRefGqlService, mock(LoggedInfoService.class));
    }

    /** 연결은 입력 5종을 그대로 업무 서비스에 전달한다. */
    @Test
    void 연결은_입력을_그대로_위임한다() {
        when(cmsContentMediaRefGqlService.connect("content", "rev", "body", "media", 3L))
                .thenReturn(result);

        assertSame(result, mutation.connect("content", "rev", "body", "media", 3L));
        verify(cmsContentMediaRefGqlService).connect("content", "rev", "body", "media", 3L);
    }

    /** 해제는 참조 OID 를 그대로 업무 서비스에 전달한다. */
    @Test
    void 해제는_참조_OID를_그대로_위임한다() {
        when(cmsContentMediaRefGqlService.unlink("ref")).thenReturn(result);

        assertSame(result, mutation.unlink("ref"));
        verify(cmsContentMediaRefGqlService).unlink("ref");
    }

    /** 리비전·미디어 조회는 결과를 변경하지 않고 반환한다. */
    @Test
    void 조회는_결과를_변경하지_않는다() {
        List<CmsContentMediaRef.DTO> rows = List.of(result);
        when(cmsContentMediaRefGqlService.listByRevision("content", "rev")).thenReturn(rows);
        when(cmsContentMediaRefGqlService.listByMedia("media")).thenReturn(rows);

        assertSame(rows, query.listByRevision("content", "rev"));
        assertSame(rows, query.listByMedia("media"));
        verify(cmsContentMediaRefGqlService).listByRevision("content", "rev");
        verify(cmsContentMediaRefGqlService).listByMedia("media");
    }

    /** 도메인 오류는 동일 객체로 전달하여 공통 오류 처리기가 처리하게 한다. */
    @Test
    void 도메인_오류를_보존한다() {
        CmException denied = new CmException(CmErrorCode.ACCESS_DENIED);
        when(cmsContentMediaRefGqlService.connect("content", "rev", "body", "foreign", null))
                .thenThrow(denied);

        assertSame(
                denied,
                assertThrows(CmException.class, () -> mutation.connect("content", "rev", "body", "foreign", null)));
    }

    /** 매핑 이름과 인자 이름이 SDL 과 일치하는지 확인한다. */
    @Test
    void 매핑의_이름과_인자가_일치한다() throws Exception {
        assertMapping(
                mutation.getClass()
                        .getMethod("connect", String.class, String.class, String.class, String.class, Long.class),
                "connect",
                List.of("cntOid", "revOid", "fieldKey", "mediaOid", "sortOrder"));
        assertMapping(mutation.getClass().getMethod("unlink", String.class), "unlink", List.of("oid"));
        assertMapping(
                query.getClass().getMethod("listByRevision", String.class, String.class),
                "listByRevision",
                List.of("cntOid", "revOid"));
        assertMapping(query.getClass().getMethod("listByMedia", String.class), "listByMedia", List.of("mediaOid"));
        assertEquals(
                "CmsContentMediaRefMutation",
                mutation.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertEquals(
                "CmsContentMediaRefQuery",
                query.getClass().getAnnotation(SchemaMapping.class).typeName());
    }

    /** 실제 SDL 에 도메인 조작이 등록되어 있고 범용 CRUD 가 보존되는지 확인한다. */
    @Test
    void SDL에_도메인_조작이_등록되어_있다() throws Exception {
        GraphQLSchema schema = schema();
        for (String operation : List.of("listByRevision", "listByMedia")) {
            assertNotNull(schema.getObjectType("CmsContentMediaRefQuery").getFieldDefinition(operation), operation);
        }
        for (String operation : List.of("add", "edit", "remove", "connect", "unlink")) {
            assertNotNull(schema.getObjectType("CmsContentMediaRefMutation").getFieldDefinition(operation), operation);
        }
    }

    /** 실제 SDL 을 파싱해 스키마가 유효한지 확인한다. */
    private GraphQLSchema schema() throws Exception {
        return CmsSchema.assemble("contentmediaref");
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
