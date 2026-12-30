/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import graphql.parser.Parser;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import graphql.validation.ValidationError;
import graphql.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * CMS GraphQL 스키마 로딩 검증.
 *
 * <p>관리 화면과 Scene 편집기의 문서를 서버가 로드하는 분할 SDL과 대조한다.</p>
 *
 * <p>SDL 파싱과 별개로 공통 타입을 포함한 스키마를 조립하고 실제 WebUI 문서를 검증한다.
 * resolver 바인딩과 실행 시 권한 검증은 이 테스트의 범위가 아니다.</p>
 */
class CmsGraphqlSchemaTest {

    @Test
    void webuiQueries_shouldValidateAgainstCmsSchema() throws Exception {
        List<String> sources = readSchemaSources();
        sources.add(readResource("graphqlall/root.schema.graphqls"));
        sources.add(readResource("graphqlall/common.graphqls"));
        TypeDefinitionRegistry registry = new SchemaParser().parse(String.join("\n", sources));
        GraphQLSchema schema = UnExecutableSchemaGenerator.makeUnExecutableSchema(registry);

        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("tools/verification/export-cms-queries.cjs"))) {
            root = root.getParent();
        }
        assertNotNull(root, "CMS 쿼리 추출 스크립트를 찾을 수 없다");
        Process process = new ProcessBuilder(
                        "node",
                        root.resolve("tools/verification/export-cms-queries.cjs")
                                .toString())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor() == 0, output);
        assertTrue(!output.isBlank(), "CMS 쿼리가 추출되지 않았다");

        List<String> failures = new ArrayList<>();
        for (String line : output.lines().toList()) {
            String[] entry = line.split("\t", 2);
            String query = new String(Base64.getDecoder().decode(entry[1]), StandardCharsets.UTF_8);
            List<ValidationError> errors =
                    new Validator().validateDocument(schema, new Parser().parseDocument(query), Locale.ROOT);
            if (!errors.isEmpty()) {
                failures.add(entry[0] + ": " + errors);
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void cmsSchema_shouldDeclareContentDomainOperations() throws Exception {
        String merged = String.join("\n", readSchemaSources());

        // #98 콘텐츠 저장 경로. 단일 CmsContentInput 을 받는 표준 add/edit 다.
        assertTrue(
                merged.contains("add(input: CmsContentInput!)"),
                "CMS 스키마에 콘텐츠 저장 operation 'add(input: CmsContentInput!)' 이 선언되어 있지 않다");
        assertTrue(
                merged.contains("edit(input: CmsContentInput!)"),
                "CMS 스키마에 콘텐츠 수정 operation 'edit(input: CmsContentInput!)' 이 선언되어 있지 않다");

        // #74~#82에서 구현한 CMS 도메인 operation이 스키마에 선언돼 있어야 한다.
        // 이들이 없으면 화면이 도메인 기능을 사용할 수 없다.
        List<String> required = List.of(
                // #75 워크플로우
                "submitReview",
                "approveReview",
                "rejectReview",
                // #76 라우팅
                "resolve",
                "setPrimary",
                // #77 발행
                "schedule",
                "publishNow",
                "cancel",
                "unpublish",
                "requeue",
                // #78 게시판
                "connect",
                "unlink",
                "setPrimary",
                "reorder",
                "listTree",
                // #80 미디어
                "disable",
                "enable",
                // #81 미리보기
                "issue",
                "revoke",
                // #82 웹훅
                "retry");

        for (String op : required) {
            assertTrue(merged.contains(op + "("), "CMS 스키마에 '" + op + "' operation이 선언되어 있지 않다");
        }
    }

    @Test
    void cmsSchema_shouldDeclareRootEntries() throws Exception {
        String merged = String.join("\n", readSchemaSources());

        List<String> roots = List.of(
                "cmsContent",
                "cmsRoute",
                "cmsContentPubEvent",
                "cmsBoard",
                "cmsContentBoard",
                "cmsTaxon",
                "cmsContentTaxon",
                "cmsContentMediaRef",
                "cmsPreviewToken",
                "cmsWebhook",
                "cmsWebhookEvent",
                "cmsSceneValidation");

        for (String root : roots) {
            assertTrue(merged.contains(root + ":"), "CMS 루트 진입점 '" + root + "' 이 선언되어 있지 않다");
        }
    }

    /**
     * CMS 스키마 파일을 모두 읽는다.
     */
    private List<String> readSchemaSources() throws IOException {
        Resource[] files =
                new PathMatchingResourcePatternResolver().getResources("classpath*:graphqlall/cms/*.graphqls");
        assertTrue(files.length > 0, "CMS 스키마를 찾을 수 없다");
        List<String> sources = new ArrayList<>();
        for (Resource file : files) {
            sources.add(file.getContentAsString(StandardCharsets.UTF_8));
        }
        return sources;
    }

    /**
     * 클래스패스 리소스를 문자열로 읽는다.
     */
    private String readResource(String path) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "리소스를 찾을 수 없다: " + path);

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
