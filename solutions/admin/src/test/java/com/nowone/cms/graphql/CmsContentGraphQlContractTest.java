package com.nowone.cms.graphql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.nowone.cms.graphql.controller.CmsContentMutationGqlController;
import com.nowone.cms.graphql.controller.CmsContentQueryGqlController;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.GraphQLInputObjectField;
import graphql.schema.GraphQLInputObjectType;
import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLSchema;
import graphql.schema.GraphQLTypeUtil;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * CMS 콘텐츠 GraphQL SDL 과 컨트롤러 계약 검증.
 *
 * <p>저장 단위는 "메타 1건 + 새 리비전 1건" 이므로 {@code add} / {@code edit} 가 단일
 * {@code CmsContentInput} 을 받는다. 리비전은 불변이므로 리비전 직접 쓰기 operation 이 SDL 에 남아
 * 있으면 안 된다. 리뷰 이력도 불변이므로 리뷰 직접 쓰기 operation 이 SDL 에 남아 있으면 안 된다.
 * SDL 에 선언된 필드와 컨트롤러의 {@code @SchemaMapping} 이 1:1 로 대응하는지 확인한다.</p>
 */
class CmsContentGraphQlContractTest {

    /** {@code now_cms_cnt_rev} 대응 입력 필드. */
    private static final Set<String> REVISION_INPUT_FIELDS = Set.of(
            "bodyFormat",
            "cntBody",
            "metaJson",
            "seoTitle",
            "seoDescription",
            "canonicalUrl",
            "robots",
            "ogImageMediaOid",
            "changeNote");

    private GraphQLSchema schema;

    @BeforeEach
    void setUp() throws IOException {
        List<String> sources = new ArrayList<>();
        sources.add(readResource("graphqlall/cms/cms.content.graphqls"));
        sources.add(readResource("graphqlall/cms/cms.contentrevision.graphqls"));
        // reviews(cntOid) 가 CmsContentReview 를 참조하므로 리뷰 SDL 도 함께 조립해야 한다.
        sources.add(readResource("graphqlall/cms/cms.contentreview.graphqls"));
        sources.add(readResource("graphqlall/root.schema.graphqls"));
        sources.add(readResource("graphqlall/common.graphqls"));

        schema = UnExecutableSchemaGenerator.makeUnExecutableSchema(
                new SchemaParser().parse(String.join("\n", sources)));
    }

    @Test
    void 콘텐츠_저장_계약은_표준_추가와_수정과_삭제를_노출한다() {
        GraphQLObjectType mutationType = schema.getObjectType("CmsContentMutation");
        assertNotNull(mutationType);

        Set<String> fields = fieldNames(mutationType);

        assertEquals(
                Set.of(
                        "add",
                        "edit",
                        "remove",
                        "compose",
                        "trash",
                        "recover",
                        "restore",
                        "submitReview",
                        "approveReview",
                        "rejectReview",
                        "publishImmediately",
                        "stopPublication"),
                fields);
        assertFalse(fields.contains("addWithRevision"), "구형 결합 저장 operation 이 남아 있다");
        assertFalse(fields.contains("editWithRevision"), "구형 결합 저장 operation 이 남아 있다");
    }

    /** 휴지통 이동과 복구에는 화면을 열었을 때의 작업본과 수정 시각이 모두 필요하다. */
    @Test
    void requiresTrashConcurrencyChecks() {
        for (String name : List.of("trash", "recover")) {
            GraphQLFieldDefinition command =
                    schema.getObjectType("CmsContentMutation").getFieldDefinition(name);
            assertEquals(
                    List.of("oid:String!", "draftRevOid:String!", "updateTime:Long!"),
                    command.getArguments().stream()
                            .map(arg -> arg.getName() + ":" + GraphQLTypeUtil.simplePrint(arg.getType()))
                            .toList());
        }
        assertTrue(fieldNames(schema.getObjectType("CmsContentQuery")).contains("history"));
    }

    @Test
    void 저장_입력은_리비전_본문과_SEO_9개_필드를_담는다() {
        GraphQLInputObjectType inputType = (GraphQLInputObjectType) schema.getType("CmsContentInput");
        assertNotNull(inputType);

        Set<String> fields = inputType.getFieldDefinitions().stream()
                .map(GraphQLInputObjectField::getName)
                .collect(Collectors.toSet());

        assertTrue(fields.containsAll(REVISION_INPUT_FIELDS), "저장 입력에 리비전 9개 필드가 모두 있어야 한다: " + fields);
    }

    @Test
    void 구형_결합_저장_입력_타입은_제거되었다() {
        assertNull(schema.getType("CmsContentDraftInput"), "구형 결합 저장 입력 타입이 남아 있다");
    }

    @Test
    void 리비전_직접_쓰기_계약은_제거되었다() {
        assertNull(schema.getType("CmsContentRevisionMutation"), "리비전 직접 쓰기 타입이 남아 있다");

        GraphQLObjectType rootMutation = schema.getObjectType("Mutation");
        assertNotNull(rootMutation);
        assertNull(rootMutation.getFieldDefinition("cmsContentRevision"), "리비전 Mutation 진입점이 남아 있다");
    }

    @Test
    void 리비전_이력_조회_계약이_추가되었다() {
        GraphQLObjectType queryType = schema.getObjectType("CmsContentQuery");
        assertNotNull(queryType);
        assertNotNull(queryType.getFieldDefinition("revisions"));
    }

    @Test
    void 리뷰_계약이_추가되었다() {
        GraphQLObjectType mutationType = schema.getObjectType("CmsContentMutation");
        assertNotNull(mutationType);

        Set<String> mutationFields = fieldNames(mutationType);

        assertTrue(mutationFields.contains("submitReview"));
        assertTrue(mutationFields.contains("approveReview"));
        assertTrue(mutationFields.contains("rejectReview"));

        GraphQLObjectType queryType = schema.getObjectType("CmsContentQuery");
        assertNotNull(queryType);
        assertNotNull(queryType.getFieldDefinition("reviews"));
    }

    /** 기존 심사는 결재 대상을 생략할 수 있으며 처리자와 전이 상태는 서버에서만 정한다. */
    @Test
    void 리뷰_요청은_콘텐츠와_의견_및_선택적_결재_대상만_받는다() {
        assertEquals(
                Set.of("cntOid:String!", "feedback:String", "reviewTarget:CmsReviewTargetInput"),
                inputFields("CmsContentReviewRequest"));
    }

    /** 발행 관리에서 조회한 요청·리비전·버전을 모두 그대로 승인·반려 입력으로 전달할 수 있어야 한다. */
    @Test
    void 결재_대상의_조회와_입력은_동일한_필수_필드를_사용한다() {
        GraphQLObjectType publication = (GraphQLObjectType) schema.getType("CmsPublication");
        assertNotNull(publication);
        GraphQLFieldDefinition field = publication.getFieldDefinition("reviewTarget");
        assertNotNull(field);
        assertEquals("CmsReviewTarget", GraphQLTypeUtil.simplePrint(field.getType()));
        GraphQLObjectType target = (GraphQLObjectType) schema.getType("CmsReviewTarget");
        assertNotNull(target);
        Set<String> expected = Set.of("approvalOid:String!", "draftRevOid:String!", "version:Long!");
        assertEquals(
                expected,
                target.getFieldDefinitions().stream()
                        .map(item -> item.getName() + ":" + GraphQLTypeUtil.simplePrint(item.getType()))
                        .collect(Collectors.toSet()));
        assertEquals(expected, inputFields("CmsReviewTargetInput"));
    }

    private Set<String> inputFields(String typeName) {
        GraphQLInputObjectType input = (GraphQLInputObjectType) schema.getType(typeName);
        assertNotNull(input);
        return input.getFieldDefinitions().stream()
                .map(field -> field.getName() + ":" + GraphQLTypeUtil.simplePrint(field.getType()))
                .collect(Collectors.toSet());
    }

    @Test
    void 리뷰_직접_쓰기_계약은_제거되었다() {
        assertNull(schema.getType("CmsContentReviewMutation"), "리뷰 직접 쓰기 타입이 남아 있다");

        GraphQLObjectType rootMutation = schema.getObjectType("Mutation");
        assertNotNull(rootMutation);
        assertNull(rootMutation.getFieldDefinition("cmsContentReview"), "리뷰 Mutation 진입점이 남아 있다");
    }

    @Test
    void 리뷰_직접_쓰기_컨트롤러는_제거되었다() {
        try {
            Class.forName("com.nowone.cms.graphql.controller.CmsContentReviewMutationGqlController");
            fail("리뷰 직접 쓰기 컨트롤러가 아직 존재한다");
        } catch (ClassNotFoundException expected) {
            assertNotNull(expected);
        }
    }

    @Test
    void 컨트롤러의_스키마_매핑이_SDL_필드와_대응한다() {
        Set<String> mutationMappings = mappedFields(CmsContentMutationGqlController.class);
        Set<String> queryMappings = mappedFields(CmsContentQueryGqlController.class);

        Set<String> mutationFields = fieldNames(schema.getObjectType("CmsContentMutation"));
        Set<String> queryFields = fieldNames(schema.getObjectType("CmsContentQuery"));

        assertTrue(mutationMappings.containsAll(mutationFields), "컨트롤러에 매핑되지 않은 Mutation 필드: " + mutationFields);
        assertTrue(queryMappings.containsAll(queryFields), "컨트롤러에 매핑되지 않은 Query 필드: " + queryFields);

        assertTrue(mutationMappings.contains("add"));
        assertTrue(mutationMappings.contains("edit"));
        assertTrue(mutationMappings.contains("remove"));
        assertTrue(mutationMappings.contains("submitReview"));
        assertTrue(mutationMappings.contains("approveReview"));
        assertTrue(mutationMappings.contains("rejectReview"));
        assertTrue(queryMappings.contains("revisions"));
        assertTrue(queryMappings.contains("reviews"));
    }

    @Test
    void 리비전_직접_쓰기_컨트롤러는_제거되었다() {
        try {
            Class.forName("com.nowone.cms.graphql.controller.CmsContentRevisionMutationGqlController");
            fail("리비전 직접 쓰기 컨트롤러가 아직 존재한다");
        } catch (ClassNotFoundException expected) {
            assertNotNull(expected);
        }
    }

    /**
     * 그래프QL 타입의 필드명을 모은다.
     *
     * @param type 그래프QL 타입
     * @return 필드명 집합
     */
    private Set<String> fieldNames(GraphQLObjectType type) {
        assertNotNull(type);

        return type.getFieldDefinitions().stream()
                .map(GraphQLFieldDefinition::getName)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 컨트롤러가 선언한 스키마 매핑 필드명을 모은다.
     *
     * <p>공통 기반 컨트롤러가 선언한 매핑(get·list 등)도 포함해야 하므로 상속된 공개 메서드를 함께
     * 확인한다.</p>
     *
     * @param controllerClass 컨트롤러 클래스
     * @return 매핑 필드명 집합
     */
    private Set<String> mappedFields(Class<?> controllerClass) {
        Set<String> fields = new LinkedHashSet<>();

        for (Method method : controllerClass.getMethods()) {
            SchemaMapping mapping = method.getAnnotation(SchemaMapping.class);
            if (mapping == null) {
                continue;
            }

            fields.add(mapping.field().isEmpty() ? method.getName() : mapping.field());
        }

        return fields;
    }

    /**
     * 클래스패스 리소스를 문자열로 읽는다.
     *
     * @param path 리소스 경로
     * @return 리소스 내용
     * @throws IOException 리소스를 읽을 수 없는 경우
     */
    private String readResource(String path) throws IOException {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(inputStream, "리소스를 찾을 수 없다: " + path);

            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
