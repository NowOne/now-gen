package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.graphql.service.CmsBoardGqlService;
import graphql.parser.Parser;
import graphql.schema.GraphQLSchema;
import graphql.validation.Validator;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * 단일 tenant의 회사 인자 없는 위임·매핑·실제 SDL과 UI 문서를 검증한다.
 * Spring 자동 resolver 바인딩은 검증하지 않는다.
 */
class CmsBoardGqlControllerTest {
    private CmsBoardGqlService cmsBoardGqlService;
    private CmsBoardMutationGqlController mutation;
    private CmsBoardQueryGqlController query;
    private final CmsBoard.DTO result = CmsBoard.DTO.builder().oid("board").build();

    /** 실제 컨트롤러와 서비스 목을 조립하여 업무 규칙을 중복 구현하지 않는다. */
    @BeforeEach
    void 준비한다() {
        cmsBoardGqlService = mock(CmsBoardGqlService.class);
        mutation = new CmsBoardMutationGqlController(cmsBoardGqlService, mock(LoggedInfoService.class));
        query = new CmsBoardQueryGqlController(
                cmsBoardGqlService, mock(LoggedInfoService.class), mock(com.nowone.cms.service.CmsStaffAccess.class));
    }

    /** 요청 컨텍스트 없이 반환 객체와 게시판 인자만 전달되는지 확인한다. */
    @Test
    void 비활성화는_회사_인자_없이_위임한다() {
        when(cmsBoardGqlService.disable("board")).thenReturn(result);
        assertSame(result, mutation.disable("board"));
        verify(cmsBoardGqlService).disable("board");
    }

    /** 활성화 역시 클라이언트 회사 인자 없이 처리한다. */
    @Test
    void 활성화는_회사_인자_없이_위임한다() {
        when(cmsBoardGqlService.enable("board")).thenReturn(result);
        assertSame(result, mutation.enable("board"));
        verify(cmsBoardGqlService).enable("board");
    }

    /** 기본 게시판 단일성은 서비스가 담당하며 컨트롤러는 위임만 한다. */
    @Test
    void 기본_지정은_회사_인자_없이_위임한다() {
        when(cmsBoardGqlService.setDefault("board")).thenReturn(result);
        assertSame(result, mutation.setDefault("board"));
        verify(cmsBoardGqlService).setDefault("board");
    }

    /** 부모가 있는 이동과 루트 이동을 모두 보존한다. */
    @Test
    void 이동은_부모와_null을_그대로_전달한다() {
        when(cmsBoardGqlService.move("board", "parent")).thenReturn(result);
        when(cmsBoardGqlService.move("board", null)).thenReturn(result);
        assertSame(result, mutation.move("board", "parent"));
        assertSame(result, mutation.move("board", null));
        verify(cmsBoardGqlService).move("board", "parent");
        verify(cmsBoardGqlService).move("board", null);
    }

    /** 기존 SDL 호환 경로는 회사 인자 없이 위임하고 preOid는 서비스에서 무시한다. */
    @Test
    void 기존_부모변경도_회사_인자_없이_위임한다() {
        when(cmsBoardGqlService.changeParentOrder("board", "parent", "previous"))
                .thenReturn(result);
        assertSame(result, mutation.changeParentOrder("board", "parent", "previous", null));
        verify(cmsBoardGqlService).changeParentOrder("board", "parent", "previous");
    }

    /**
     * 루트 이동은 부모가 없다(parentOid = null) 는 뜻이다.
     *
     * <p>트리 DnD 로 노드를 루트에 놓으면 부모 값이 없어진다. GraphQL 변수가 not-null 로
     * 선언되어 있으면 요청 자체가 "Variable 'parentOid' has coerced Null value" 로
     * 거부되어 루트 이동이 불가능하다. move 와 동일하게 null 을 허용해야 한다.</p>
     */
    @Test
    void 부모변경은_루트이동용으로_null_부모를_허용한다() {
        when(cmsBoardGqlService.changeParentOrder("board", null, null)).thenReturn(result);

        assertSame(result, mutation.changeParentOrder("board", null, null, null));

        verify(cmsBoardGqlService).changeParentOrder("board", null, null);
    }

    /** 기존 Y/N 매핑의 두 값을 회사 인자 없이 전달한다. */
    @Test
    void 기존_상태변경도_회사_인자_없이_위임한다() {
        for (String useYn : List.of("Y", "N")) {
            when(cmsBoardGqlService.changeUseYn("board", useYn)).thenReturn(result);
            assertSame(result, mutation.changeUseYn("board", useYn, null));
            verify(cmsBoardGqlService).changeUseYn("board", useYn);
        }
    }

    /** 부모 생략 시 루트를 조회한다는 서비스 계약을 변경하지 않는다. */
    @Test
    void 직계목록은_부모_생략과_지정을_보존한다() {
        List<CmsBoard.DTO> rows = List.of(result);
        when(cmsBoardGqlService.listByParent(null)).thenReturn(rows);
        when(cmsBoardGqlService.listByParent("parent")).thenReturn(rows);
        assertSame(rows, query.listByParent(null));
        assertSame(rows, query.listByParent("parent"));
        verify(cmsBoardGqlService).listByParent(null);
        verify(cmsBoardGqlService).listByParent("parent");
    }

    /** DFS 평탄화 결과는 컨트롤러에서 재정렬하거나 중첩 구조로 바꾸지 않는다. */
    @Test
    void 트리는_루트와_평탄화_결과를_보존한다() {
        List<CmsBoard.DTO> rows = List.of(result);
        when(cmsBoardGqlService.listTree(null)).thenReturn(rows);
        when(cmsBoardGqlService.listTree("root")).thenReturn(rows);
        assertSame(rows, query.listTree(null));
        assertSame(rows, query.listTree("root"));
        verify(cmsBoardGqlService).listTree(null);
        verify(cmsBoardGqlService).listTree("root");
    }

    /** 회사 검증 override 없이 상속한 base get(oid)를 사용한다. */
    @Test
    void 단건은_상속한_base_매핑을_사용한다() throws Exception {
        assertEquals(
                com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController.class,
                query.getClass()
                        .getMethod("get", Object.class, graphql.schema.DataFetchingEnvironment.class)
                        .getDeclaringClass());
        when(cmsBoardGqlService.get("board")).thenReturn(result);
        assertSame(result, query.get("board", null));
        verify(cmsBoardGqlService).get("board");
    }

    /**
     * 조회에는 회사 조건을 넣지 않는다.
     *
     * <p>{@code comp_oid} 컬럼이 제거되어 테넌트는 스키마로만 구분된다
     * (multi-tenant.md §5.3). 서버가 조회 조건으로 회사 컬럼을 추가하지 않음을 확인한다.</p>
     */
    @Test
    void 조회에는_회사_조건이_붙지_않는다() {
        when(cmsBoardGqlService.listWithPage(any())).thenReturn(new PageResult<>(List.of()));

        inScope(() -> {
            query.listWithPage(new SearchInput.Param(), null);
            return null;
        });

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(cmsBoardGqlService).listWithPage(captor.capture());
        assertTrue(
                captor.getValue().getColumnList().stream().noneMatch(column -> "compOid".equals(column.getColumn())));
    }

    /** 조회 컨트롤러는 회사 조건 훅을 재정의하지 않는다. */
    @Test
    void 조회는_회사_조건_override가_없다() {
        assertTrue(Arrays.stream(query.getClass().getDeclaredMethods())
                .noneMatch(method -> method.getName().equals("isCompOid")));
    }

    /** 소유권 오류를 포장하거나 삼키지 않고 동일 예외 객체로 전달한다. */
    @Test
    void 도메인_오류를_보존한다() {
        CmException denied = new CmException(CmErrorCode.ACCESS_DENIED);
        when(cmsBoardGqlService.get("foreign")).thenThrow(denied);
        assertSame(denied, assertThrows(CmException.class, () -> query.get("foreign", null)));
    }

    /** 메서드 애너테이션과 명시적 인자 이름을 검사하여 SDL 매핑 오타를 탐지한다. */
    @Test
    void 신규_매핑_이름과_인자가_일치한다() throws Exception {
        for (String operation : List.of("disable", "enable", "setDefault")) {
            assertMapping(mutation.getClass().getMethod(operation, String.class), operation, List.of("oid"));
        }
        assertMapping(
                mutation.getClass().getMethod("move", String.class, String.class), "move", List.of("oid", "parentOid"));
        assertMapping(query.getClass().getMethod("listByParent", String.class), "listByParent", List.of("parentOid"));
        assertMapping(query.getClass().getMethod("listTree", String.class), "listTree", List.of("rootOid"));
        assertEquals(
                "CmsBoardMutation",
                mutation.getClass().getAnnotation(SchemaMapping.class).typeName());
        assertEquals(
                "CmsBoardQuery",
                query.getClass().getAnnotation(SchemaMapping.class).typeName());
    }

    /** 실제 등록 문서를 실제 SDL로 검증하며 목록 list·단건 item 별칭도 확인한다. */
    @Test
    void UI_등록은_SDL과_응답_별칭을_준수한다() throws Exception {
        GraphQLSchema schema = CmsSchema.assemble("board");
        for (String operation :
                List.of("getByTenant", "listByParent", "listTree", "disable", "enable", "setDefault", "move")) {
            String key = operation + "CmsBoard";
            CmsSchema.validate(schema, key);
        }
        for (String operation : List.of("add", "edit", "remove", "changeParentOrder", "changeUseYn")) {
            assertNotNull(schema.getObjectType("CmsBoardMutation").getFieldDefinition(operation));
        }
    }

    /**
     * 루트 이동을 위해 changeParentOrder 의 parentOid 는 nullable 이어야 한다.
     *
     * <p>not-null 로 선언하면 트리 DnD 로 루트에 옮긴 노드의 요청이
     * "Variable 'parentOid' has coerced Null value for NonNull type 'String!'" 로
     * 거부되어 루트 이동이 불가능해진다. move 와 동일하게 nullable 이어야 한다.</p>
     */
    @Test
    void 부모변경_SDL과_화면_쿼리는_루트이동을_위해_부모를_선택으로_선언한다() throws Exception {
        GraphQLSchema schema = CmsSchema.assemble("board");
        String sdl = CmsSchema.source("board");
        Matcher declaration = Pattern.compile("changeParentOrder\\([^)]*\\)").matcher(sdl);
        assertTrue(declaration.find());
        String signature = declaration.group();
        assertTrue(
                signature.contains("parentOid:String"), "parentOid 는 선택이어야 한다(not-null 이면 루트 이동이 불가능하다): " + signature);
        assertFalse(signature.contains("parentOid:String!"), "parentOid 는 not-null 이면 루트 이동이 불가능하다: " + signature);

        // 화면 쿼리: $parentOid:String 이어야 한다.
        String document = CmsSchema.validate(schema, "changeParentOrderCmsBoard");
        assertTrue(document.contains("$parentOid:String"));
        assertFalse(document.contains("$parentOid:String!"));

        // 루트 이동(부모 없음) 요청이 SDL 검증 을 통과해야 한다.
        assertTrue(new Validator()
                .validateDocument(
                        schema,
                        new Parser()
                                .parseDocument("mutation changeParentOrderCmsBoard($oid: String!, $parentOid:String, "
                                        + "$preOid:String) { cmsBoard { item: changeParentOrder(oid: $oid, "
                                        + "parentOid: $parentOid, preOid: $preOid) { oid } } }"),
                        Locale.ROOT)
                .isEmpty());
    }

    /** GraphQLContext나 환경 인자 없이 명시된 @Argument 순서를 검증한다. */
    private void assertMapping(Method method, String operation, List<String> arguments) {
        assertEquals(operation, method.getAnnotation(SchemaMapping.class).field());
        assertEquals(
                arguments,
                Arrays.stream(method.getParameters())
                        .map(parameter ->
                                parameter.getAnnotation(Argument.class).name())
                        .toList());
    }

    /** 저장 시 회사는 요청 컨텍스트에서 결정한다. 클라이언트 값을 그대로 쓰지 않는다. */
    @Test
    void 저장은_요청_컨텍스트의_회사를_사용한다() {
        when(cmsBoardGqlService.add(any())).thenReturn(result);

        inScope(() -> {
            CmsBoard.Input input = new CmsBoard.Input();
            input.setBoardName("게시판");
            // 클라이언트가 다른 회사를 값으로 보내도 서버가 요청 컨텍스트 회사로 덮어쓴다.
            input.setCompOid("othercompany");

            assertSame(result, mutation.add(input, null));

            ArgumentCaptor<CmsBoard.DTO> captor = ArgumentCaptor.forClass(CmsBoard.DTO.class);
            verify(cmsBoardGqlService).add(captor.capture());
            assertEquals("company", captor.getValue().getCompOid());
            return null;
        });
    }

    /** 수정 시에도 회사는 요청 컨텍스트에서 결정한다. */
    @Test
    void 수정은_요청_컨텍스트의_회사를_사용한다() {
        when(cmsBoardGqlService.edit(any())).thenReturn(result);

        inScope(() -> {
            CmsBoard.Input input = new CmsBoard.Input();
            input.setOid("board");
            input.setCompOid("othercompany");

            assertSame(result, mutation.edit(input, null));

            ArgumentCaptor<CmsBoard.DTO> captor = ArgumentCaptor.forClass(CmsBoard.DTO.class);
            verify(cmsBoardGqlService).edit(captor.capture());
            assertEquals("company", captor.getValue().getCompOid());
            return null;
        });
    }

    /**
     * 저장 경로만 회사 조건을 활성화한다. 조회는 단일 테넌트 운영이므로 회사 조건을 쓰지 않는다.
     *
     * <p>{@code now_cms_board} 에 {@code comp_oid} 컬럼이 없어 저장 시 회사 값은 저장 컬럼이 아닌
     * DTO 호환 필드로만 전달된다. 조회 조건에는 회사를 넣지 않는다.</p>
     */
    @Test
    void 저장은_회사_조건을_활성화하고_조회는_그대로_둔다() throws Exception {
        assertTrue(isCompOid(mutation), "저장 경로는 회사 조건을 활성화한다");
        assertFalse(isCompOid(query), "조회 경로는 회사 조건을 쓰지 않는다");
    }

    /** 컨트롤러가 상속한 회사 조건 활성화 여부를 그대로 판정한다. */
    private boolean isCompOid(Object controller) throws Exception {
        for (Class<?> type = controller.getClass(); type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals("isCompOid")) {
                    method.setAccessible(true);
                    return (Boolean) method.invoke(controller);
                }
            }
        }
        throw new AssertionError("isCompOid 메서드를 찾을 수 없다: " + controller.getClass());
    }

    /** 요청 컨텍스트 회사가 부모 currentCompOid()를 통해 전달되도록 바인딩한다. */
    private <R> R inScope(Supplier<R> work) {
        CmRequestContext context = new CmRequestContext("request", "session", "company", "schema");
        return ScopedValue.where(CmScopedHelper.CTX, context).call(work::get);
    }
}
