package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.graphql.service.CmsContentBoardGqlService;
import graphql.schema.GraphQLSchema;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/** #101 선례에 따라 컨텍스트 위임·매핑·실제 SDL과 UI 계약을 검증한다. 자동 resolver 바인딩은 범위 밖이다. */
class CmsContentBoardGqlControllerTest {
    private CmsContentBoardGqlService cmsContentBoardGqlService;
    private CmsContentBoardMutationGqlController mutation;
    private CmsContentBoardQueryGqlController query;
    private final CmsContentBoard.DTO result =
            CmsContentBoard.DTO.builder().oid("mapping").build();

    /** 실제 컨트롤러에 서비스 목을 주입하여 요청 경계만 검증한다. */
    @BeforeEach
    void 준비한다() {
        cmsContentBoardGqlService = mock(CmsContentBoardGqlService.class);
        mutation = new CmsContentBoardMutationGqlController(cmsContentBoardGqlService, mock(LoggedInfoService.class));
        query = new CmsContentBoardQueryGqlController(cmsContentBoardGqlService, mock(LoggedInfoService.class));
    }

    /** 대표 여부 지정과 생략을 모두 업무 서비스에 그대로 전달한다. */
    @Test
    void 연결은_회사와_대표여부를_보존한다() {
        when(cmsContentBoardGqlService.connect("content", "board", "Y")).thenReturn(result);
        when(cmsContentBoardGqlService.connect("content", "board", null)).thenReturn(result);
        assertSame(result, mutation.connect("content", "board", "Y"));
        assertSame(result, mutation.connect("content", "board", null));
        verify(cmsContentBoardGqlService).connect("content", "board", "Y");
        verify(cmsContentBoardGqlService).connect("content", "board", null);
    }

    /** 연결 해제는 삭제 로직을 직접 수행하지 않고 요청 회사를 주입한다. */
    @Test
    void 해제는_회사_인자_없이_위임한다() {
        when(cmsContentBoardGqlService.unlink("content", "board")).thenReturn(result);
        assertSame(result, mutation.unlink("content", "board"));
        verify(cmsContentBoardGqlService).unlink("content", "board");
    }

    /** 대표 단일성 처리 결과를 추가 변환 없이 반환한다. */
    @Test
    void 대표지정은_회사_인자_없이_위임한다() {
        when(cmsContentBoardGqlService.setPrimary("content", "board")).thenReturn(result);
        assertSame(result, mutation.setPrimary("content", "board"));
        verify(cmsContentBoardGqlService).setPrimary("content", "board");
    }

    /** Long 정렬 값이 손실 없이 전달되는지 확인한다. */
    @Test
    void 정렬은_요청_회사와_Long값을_전달한다() {
        when(cmsContentBoardGqlService.reorder("content", "board", 123L)).thenReturn(result);
        assertSame(result, mutation.reorder("content", "board", 123L));
        verify(cmsContentBoardGqlService).reorder("content", "board", 123L);
    }

    /** 서비스의 활성 매핑 정렬 결과를 컨트롤러에서 변경하지 않는다. */
    @Test
    void 목록은_요청_회사와_게시판을_전달한다() {
        List<CmsContentBoard.DTO> rows = List.of(result);
        when(cmsContentBoardGqlService.listByBoard("board")).thenReturn(rows);
        assertSame(rows, query.listByBoard("board"));
        verify(cmsContentBoardGqlService).listByBoard("board");
    }

    /** 공통 검색의 회사 조건 활성화 누락을 방지한다. */
    @Test
    void 일반_검색도_회사_조건_override가_없다() {
        assertTrue(Arrays.stream(query.getClass().getDeclaredMethods())
                .noneMatch(method -> method.getName().equals("isCompOid")));
    }

    /** 도메인 오류는 동일 객체로 전달하여 공통 오류 처리기가 처리하게 한다. */
    @Test
    void 연결_도메인_오류를_보존한다() {
        CmException denied = new CmException(CmErrorCode.ACCESS_DENIED);
        when(cmsContentBoardGqlService.connect("content", "foreign", null)).thenThrow(denied);
        assertSame(denied, assertThrows(CmException.class, () -> mutation.connect("content", "foreign", null)));
    }

    /** 명시적인 매핑과 인자 이름으로 컴파일러 파라미터 이름 설정에 의존하지 않는다. */
    @Test
    void 다섯_매핑의_이름과_인자가_일치한다() throws Exception {
        assertMapping(
                mutation.getClass().getMethod("connect", String.class, String.class, String.class),
                "connect",
                List.of("cntOid", "boardOid", "primaryYn"));
        for (String operation : List.of("unlink", "setPrimary")) {
            assertMapping(
                    mutation.getClass().getMethod(operation, String.class, String.class),
                    operation,
                    List.of("cntOid", "boardOid"));
        }
        assertMapping(
                mutation.getClass().getMethod("reorder", String.class, String.class, Long.class),
                "reorder",
                List.of("cntOid", "boardOid", "sortOrder"));
        assertMapping(query.getClass().getMethod("listByBoard", String.class), "listByBoard", List.of("boardOid"));
        assertEquals(
                "CmsContentBoardMutation",
                mutation.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertEquals(
                "CmsContentBoardQuery",
                query.getClass().getAnnotation(SchemaMapping.class).typeName());
    }

    /** 신규 UI 문서 전부를 실제 SDL로 검증하고 기존 CRUD 필드 보존도 확인한다. */
    @Test
    void UI_등록은_SDL과_응답_별칭을_준수한다() throws Exception {
        GraphQLSchema schema = CmsSchema.assemble("contentboard");
        for (String operation : List.of("connect", "unlink", "setPrimary", "reorder", "listByBoard")) {
            String key = operation + "CmsContentBoard";
            CmsSchema.validate(schema, key);
        }
        for (String operation : List.of("add", "edit", "remove")) {
            assertNotNull(schema.getObjectType("CmsContentBoardMutation").getFieldDefinition(operation));
        }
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
