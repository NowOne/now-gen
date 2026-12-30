package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.graphql.service.CmsContentTaxonGqlService;
import com.nowone.cms.graphql.service.CmsTaxonGqlService;
import graphql.schema.GraphQLSchema;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * 분류 트리·콘텐츠 분류 매핑의 위임·SDL 매핑·UI 등록을 검증한다.
 * Spring 자동 resolver 바인딩은 검증하지 않는다.
 */
class CmsTaxonGqlControllerTest {

    private CmsTaxonGqlService cmsTaxonGqlService;
    private CmsContentTaxonGqlService cmsContentTaxonGqlService;
    private CmsTaxonQueryGqlController taxonQuery;
    private CmsContentTaxonQueryGqlController mappingQuery;
    private CmsContentTaxonMutationGqlController mappingMutation;

    private final CmsTaxon.DTO taxon = CmsTaxon.DTO.builder().oid("taxon").build();
    private final CmsContentTaxon.DTO mapping =
            CmsContentTaxon.DTO.builder().oid("mapping").build();

    /** 실제 컨트롤러와 서비스 목을 조립하여 업무 규칙을 중복 구현하지 않는다. */
    @BeforeEach
    void 준비한다() {
        cmsTaxonGqlService = mock(CmsTaxonGqlService.class);
        cmsContentTaxonGqlService = mock(CmsContentTaxonGqlService.class);
        taxonQuery = new CmsTaxonQueryGqlController(cmsTaxonGqlService, mock(LoggedInfoService.class));
        mappingQuery = new CmsContentTaxonQueryGqlController(cmsContentTaxonGqlService, mock(LoggedInfoService.class));
        mappingMutation =
                new CmsContentTaxonMutationGqlController(cmsContentTaxonGqlService, mock(LoggedInfoService.class));
    }

    /** 트리 조회는 인자를 그대로 전달한다. */
    @Test
    void 트리_조회는_인자를_그대로_전달한다() {
        when(cmsTaxonGqlService.listByParent("parent")).thenReturn(List.of(taxon));
        when(cmsTaxonGqlService.listTree("root")).thenReturn(List.of(taxon));
        assertEquals(List.of(taxon), taxonQuery.listByParent("parent"));
        assertEquals(List.of(taxon), taxonQuery.listTree("root"));
        verify(cmsTaxonGqlService).listByParent("parent");
        verify(cmsTaxonGqlService).listTree("root");
    }

    /** 매핑 연결·해제·정렬은 인자를 그대로 전달한다. */
    @Test
    void 매핑_쓰기_연산은_인자를_그대로_전달한다() {
        when(cmsContentTaxonGqlService.connect("cnt", "rev", "taxon", 3L)).thenReturn(mapping);
        when(cmsContentTaxonGqlService.unlink("cnt", "rev", "taxon")).thenReturn(mapping);
        when(cmsContentTaxonGqlService.reorder("cnt", "rev", "taxon", 5L)).thenReturn(mapping);
        assertSame(mapping, mappingMutation.connect("cnt", "rev", "taxon", 3L));
        assertSame(mapping, mappingMutation.unlink("cnt", "rev", "taxon"));
        assertSame(mapping, mappingMutation.reorder("cnt", "rev", "taxon", 5L));
        verify(cmsContentTaxonGqlService).connect("cnt", "rev", "taxon", 3L);
        verify(cmsContentTaxonGqlService).unlink("cnt", "rev", "taxon");
        verify(cmsContentTaxonGqlService).reorder("cnt", "rev", "taxon", 5L);
    }

    /** 분류별 매핑 조회는 인자를 그대로 전달한다. */
    @Test
    void 분류별_매핑_조회는_인자를_그대로_전달한다() {
        when(cmsContentTaxonGqlService.listByTaxon("taxon")).thenReturn(List.of(mapping));
        assertEquals(List.of(mapping), mappingQuery.listByTaxon("taxon"));
        verify(cmsContentTaxonGqlService).listByTaxon("taxon");
    }

    /** 메서드 애너테이션과 명시적 인자 이름을 검사하여 SDL 매핑 오타를 탐지한다. */
    @Test
    void 신규_매핑_이름과_인자가_일치한다() throws Exception {
        assertMapping(
                taxonQuery.getClass().getMethod("listByParent", String.class), "listByParent", List.of("parentOid"));
        assertMapping(taxonQuery.getClass().getMethod("listTree", String.class), "listTree", List.of("rootOid"));
        assertMapping(
                mappingQuery.getClass().getMethod("listByTaxon", String.class), "listByTaxon", List.of("taxonOid"));
        assertMapping(
                mappingMutation.getClass().getMethod("connect", String.class, String.class, String.class, Long.class),
                "connect",
                List.of("cntOid", "revOid", "taxonOid", "sortOrder"));
        assertMapping(
                mappingMutation.getClass().getMethod("unlink", String.class, String.class, String.class),
                "unlink",
                List.of("cntOid", "revOid", "taxonOid"));
        assertMapping(
                mappingMutation.getClass().getMethod("reorder", String.class, String.class, String.class, Long.class),
                "reorder",
                List.of("cntOid", "revOid", "taxonOid", "sortOrder"));
    }

    /** 실제 등록 문서를 실제 SDL로 검증하며 목록 list·단건 item 별칭도 확인한다. */
    @Test
    void UI_등록은_SDL과_응답_별칭을_준수한다() throws Exception {
        GraphQLSchema schema =
                CmsSchema.assemble("taxon", "content", "contentrevision", "contentreview", "contenttaxon");
        for (String operation : List.of("listByParent", "listTree")) {
            CmsSchema.validate(schema, operation + "CmsTaxon");
        }
        for (String operation : List.of("connect", "unlink", "reorder", "listByTaxon")) {
            CmsSchema.validate(schema, operation + "CmsContentTaxon");
        }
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
}
