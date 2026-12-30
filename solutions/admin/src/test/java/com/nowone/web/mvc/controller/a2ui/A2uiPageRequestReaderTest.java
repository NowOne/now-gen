package com.nowone.web.mvc.controller.a2ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class A2uiPageRequestReaderTest {
    private static final String VALID = """
            {"source":"hr-user","revision":3,"spec":{"title":"사용자"}}""";
    private final A2uiPageRequestReader reader = new A2uiPageRequestReader(new ObjectMapper());

    /** 한글이 들어간 본문은 문자 수와 바이트 수가 다르므로 64 KiB 경계와 한 바이트 초과를 구분한다. */
    @Test
    void enforcesByteLimit() throws IOException {
        String exact = VALID + " ".repeat(65536 - VALID.getBytes(StandardCharsets.UTF_8).length);
        A2uiPageRequestReader.Body body = reader.read(input(exact));
        assertThat(body.source()).isEqualTo("hr-user");
        assertThat(body.revision()).isEqualTo(3);
        assertThat(body.spec().path("title").asString()).isEqualTo("사용자");
        assertRejected(exact + " ", 413);
    }

    /** 같은 리더를 재사용해도 중복 키, 뒤따르는 문서, 음수·범위 초과 버전과 추가 속성은 모두 거부한다. */
    @Test
    void rejectsAmbiguousOrInvalidDocuments() {
        assertRejected(VALID.replace("\"title\":", "\"title\":\"old\",\"title\":"), 400);
        assertRejected(VALID + " {}", 400);
        assertRejected(VALID.replace(":3", ":-1"), 400);
        assertRejected(VALID.replace(":3", ":9223372036854775808"), 400);
        assertRejected(VALID.replace(":3", ":3,\"other\":false"), 400);
    }

    private void assertRejected(String json, int status) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> reader.read(input(json)));
        assertThat(error.getStatusCode().value()).isEqualTo(status);
    }

    private static ByteArrayInputStream input(String json) {
        return new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
    }
}
