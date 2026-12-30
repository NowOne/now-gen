package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import graphql.language.Document;
import graphql.language.OperationDefinition;
import graphql.parser.Parser;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import graphql.validation.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.core.io.ClassPathResource;

/** 컨트롤러가 배포하는 SDL과 화면에서 사용하는 문서 원본을 함께 검증한다. */
final class CmsSchema {
    private CmsSchema() {}

    static GraphQLSchema assemble(String... entities) throws IOException {
        StringBuilder sdl = new StringBuilder(read("graphqlall/root.schema.graphqls"))
                .append('\n')
                .append(read("graphqlall/common.graphqls"));
        for (String entity : entities) {
            sdl.append('\n').append(source(entity));
        }
        return UnExecutableSchemaGenerator.makeUnExecutableSchema(new SchemaParser().parse(sdl.toString()));
    }

    static String source(String entity) throws IOException {
        return read("graphqlall/cms/cms." + entity + ".graphqls");
    }

    static JsonObject fields() throws IOException {
        return JsonParser.parseString(read("ui/fields.json")).getAsJsonObject();
    }

    static String validate(GraphQLSchema schema, String key) throws IOException {
        JsonObject queries = JsonParser.parseString(read("ui/operations.json")).getAsJsonObject();
        assertNotNull(queries.get(key), key);
        String text = queries.get(key).getAsString();
        Document document = new Parser().parseDocument(text);
        assertEquals(
                key,
                document.getDefinitionsOfType(OperationDefinition.class)
                        .getFirst()
                        .getName());
        assertTrue(text.contains(key.startsWith("list") ? "list:" : "item:"), key);
        assertTrue(
                new Validator().validateDocument(schema, document, Locale.ROOT).isEmpty(), key);
        return text;
    }

    static String read(String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
    }
}
