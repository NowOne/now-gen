package com.nowone.share.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** 관리자 서버의 공유 스키마와 서비스 모듈이 제공하는 클래스패스의 경계를 검증한다. */
class ShareGraphqlSchemaTest {

    private final PathMatchingResourcePatternResolver resources = new PathMatchingResourcePatternResolver();

    /** 구형 루트 필드와 날짜가 붙은 백업 파일이 서비스 JAR에 다시 들어오면 실패한다. */
    @Test
    void excludesLegacyShareSchemasFromClasspath() throws IOException {
        Resource[] copies = resources.getResources("classpath*:graphql/**/mvc.Share*.graphqls*");
        assertEquals(0, copies.length, () -> "중복 스키마 " + copies[0]);
    }

    /** 공통 타입과 공유 SDL을 함께 조립해 아홉 도메인의 조회와 변경 진입점을 모두 확인한다. */
    @Test
    void assemblesShareQueriesAndMutationsFromAdminSchemas() throws IOException {
        StringBuilder sdl = new StringBuilder();
        for (String path : Set.of("root.schema.graphqls", "common.graphqls", "share/*.graphqls")) {
            for (Resource resource : resources.getResources("classpath*:graphqlall/" + path)) {
                sdl.append(resource.getContentAsString(StandardCharsets.UTF_8)).append('\n');
            }
        }
        GraphQLSchema schema =
                UnExecutableSchemaGenerator.makeUnExecutableSchema(new SchemaParser().parse(sdl.toString()));
        for (String field : Set.of(
                "shareAuthCode",
                "shareCode",
                "shareConfig",
                "shareDbCache",
                "shareGroup",
                "shareHistory",
                "shareIpFilter",
                "shareServerKey",
                "shareSolidCache")) {
            for (GraphQLObjectType root : Set.of(schema.getQueryType(), schema.getMutationType())) {
                assertNotNull(root.getFieldDefinition(field), root.getName() + "." + field);
            }
        }
    }
}
