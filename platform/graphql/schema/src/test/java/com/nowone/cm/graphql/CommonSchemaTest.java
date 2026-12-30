package com.nowone.cm.graphql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.BooleanValue;
import graphql.language.FloatValue;
import graphql.language.InputObjectTypeDefinition;
import graphql.language.ObjectTypeDefinition;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.GraphQLScalarType;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * 공통 GraphQL SDL(input SearchParam) 구조를 검증한다.
 *
 * <p>검색 파라미터(params)를 GraphQL 로 전달하려면 SDL 에 필드가 정의되어 있어야 한다.
 * 필드가 없으면 서버는 {@code SearchParam.getParam(...)} 로 값을 받을 수 없다.</p>
 */
class CommonSchemaTest {

    private static final String COMMON_SDL = "graphqlall/common.graphqls";

    private static final String ROOT_SDL = "graphqlall/root.schema.graphqls";

    /**
     * 리소스로부터 SDL 을 읽는다.
     */
    private String readResource(String path) throws Exception {

        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "SDL 을 찾을 수 없다: " + path);

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 공통 SDL 을 읽어 타입 정의 레지스트리를 만든다.
     */
    private TypeDefinitionRegistry loadRegistry() throws Exception {

        return new SchemaParser().parse(readResource(COMMON_SDL));
    }

    /**
     * input 타입 정의의 필드 이름 목록을 돌려준다.
     */
    private List<String> fieldNames(TypeDefinitionRegistry registry, String typeName) {

        InputObjectTypeDefinition definition =
                registry.getType(typeName, InputObjectTypeDefinition.class).orElse(null);
        assertNotNull(definition, typeName + " 이 정의되어 있어야 한다");

        return definition.getInputValueDefinitions().stream()
                .map(d -> d.getName())
                .toList();
    }

    /**
     * input SearchParam 에 params 필드가 정의되어 있고 key·value 항목 타입을 갖는지 검사한다.
     */
    @Test
    void searchParamHasParamsFieldWithKeyValueEntries() throws Exception {

        TypeDefinitionRegistry registry = loadRegistry();

        assertTrue(fieldNames(registry, "SearchParam").contains("params"), "input SearchParam 에 params 필드가 있어야 한다");

        assertTrue(fieldNames(registry, "SearchParamEntry").contains("key"), "input SearchParamEntry 에 key 필드가 있어야 한다");
        assertTrue(
                fieldNames(registry, "SearchParamEntry").contains("value"),
                "input SearchParamEntry 에 value 필드가 있어야 한다");
    }

    /** 관리자 조회의 원본·OR 조건과 Int 범위를 넘는 집계값을 공통 스키마도 지원해야 한다. */
    @Test
    void preservesSearchFlagsAndLongValues() throws Exception {
        TypeDefinitionRegistry registry = loadRegistry();
        assertTrue(fieldNames(registry, "SearchParam").containsAll(List.of("isOrigin", "isOr")));
        ObjectTypeDefinition map =
                registry.getType("LongMap", ObjectTypeDefinition.class).orElseThrow();
        assertEquals(
                "Long!",
                graphql.language.AstPrinter.printAstCompact(map.getFieldDefinitions().stream()
                        .filter(field -> field.getName().equals("value"))
                        .findFirst()
                        .orElseThrow()
                        .getType()));
    }

    /**
     * 공통 SDL 전체가 파싱되고 스키마로 조립되는지 검사한다.
     */
    @Test
    void commonSchemaIsParsable() throws Exception {

        TypeDefinitionRegistry registry =
                new SchemaParser().parse(readResource(ROOT_SDL) + "\n" + readResource(COMMON_SDL));

        RuntimeWiring wiring = RuntimeWiring.newRuntimeWiring()
                .scalar(passthroughScalar("Long"))
                .scalar(passthroughScalar("BigDecimal"))
                .scalar(passthroughScalar("Date"))
                .scalar(passthroughScalar("DateTime"))
                .build();

        assertNotNull(
                new SchemaGenerator().makeExecutableSchema(registry, wiring).getType("SearchParam"));
    }

    /**
     * 값 그대로 통과시키는 스칼라를 만든다. (SDL 선언 스칼라의 구현체역)
     */
    private GraphQLScalarType passthroughScalar(String name) {

        return GraphQLScalarType.newScalar()
                .name(name)
                .coercing(new Coercing<Object, Object>() {

                    @Override
                    public Object serialize(Object dataFetcherResult, GraphQLContext graphQLContext, Locale locale) {
                        return dataFetcherResult;
                    }

                    @Override
                    public Object parseValue(Object input, GraphQLContext graphQLContext, Locale locale) {
                        return input;
                    }

                    @Override
                    public Object parseLiteral(
                            Value<?> input, CoercedVariables variables, GraphQLContext graphQLContext, Locale locale) {

                        if (input instanceof StringValue stringValue) {
                            return stringValue.getValue();
                        }
                        if (input instanceof FloatValue floatValue) {
                            return floatValue.getValue();
                        }
                        if (input instanceof BooleanValue booleanValue) {
                            return booleanValue.isValue();
                        }

                        return String.valueOf(input);
                    }
                })
                .build();
    }
}
