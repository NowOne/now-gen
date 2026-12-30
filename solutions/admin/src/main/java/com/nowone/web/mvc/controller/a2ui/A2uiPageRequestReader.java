package com.nowone.web.mvc.controller.a2ui;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

/** 저장과 검증 요청의 크기와 JSON 형식을 확인한다. 원본 권한과 화면 규칙은 호출자가 확인한다. */
final class A2uiPageRequestReader {
    private static final int MAX_BYTES = 65536;
    private static final Set<String> FIELDS = Set.of("source", "revision", "spec");
    private final ObjectReader reader;

    record Body(String source, long revision, JsonNode spec) {}

    A2uiPageRequestReader(ObjectMapper objectMapper) {
        reader = objectMapper
                .reader()
                .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    Body read(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) throw new ResponseStatusException(HttpStatus.valueOf(413));
        JsonNode body;
        try {
            body = reader.readTree(bytes);
        } catch (JacksonException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 JSON 오류", error);
        }

        if (body == null || !body.isObject() || !FIELDS.equals(body.propertyNames())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        JsonNode source = body.get("source");
        JsonNode revision = body.get("revision");
        if (!source.isString()
                || !revision.isIntegralNumber()
                || !revision.canConvertToLong()
                || revision.asLong() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return new Body(source.asString(), revision.asLong(), body.get("spec"));
    }
}
