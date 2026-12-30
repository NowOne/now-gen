package com.nowone.cm.web.http.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientRequestTest {

    @Test
    @DisplayName("ClientRequest의 paramMap/headerMap/cookieMap은 build() 후 외부 변조에 대해 불변이다")
    void mapsAreDefensivelyCopied() {
        Map<String, String> sourceParams = new HashMap<>();
        sourceParams.put("a", "1");
        sourceParams.put("b", "2");

        Map<String, String> sourceHeaders = new HashMap<>();
        sourceHeaders.put("X-Trace", "abc");

        Map<String, String> sourceCookies = new HashMap<>();
        sourceCookies.put("sid", "x");

        ClientRequest req = ClientRequest.builder()
                .url("http://example.com")
                .method("GET")
                .paramMap(sourceParams)
                .headerMap(sourceHeaders)
                .cookieMap(sourceCookies)
                .build();

        // 외부 변조 시도
        sourceParams.put("a", "modified");
        sourceParams.put("c", "added");
        sourceHeaders.put("X-Trace", "modified");
        sourceCookies.put("sid", "modified");

        // 원본 보존
        assertThat(req.getParamMap())
                .containsEntry("a", "1")
                .containsEntry("b", "2")
                .doesNotContainKey("c");
        assertThat(req.getHeaderMap()).containsEntry("X-Trace", "abc");
        assertThat(req.getCookieMap()).containsEntry("sid", "x");

        // 반환된 map은 불변
        assertThat(req.getParamMap()).isUnmodifiable();
        assertThat(req.getHeaderMap()).isUnmodifiable();
        assertThat(req.getCookieMap()).isUnmodifiable();
    }

    @Test
    @DisplayName("null map은 빈 immutable map으로 저장된다")
    void nullMapsBecomeEmpty() {
        ClientRequest req =
                ClientRequest.builder().url("http://example.com").method("GET").build();

        assertThat(req.getParamMap()).isEmpty();
        assertThat(req.getHeaderMap()).isEmpty();
        assertThat(req.getCookieMap()).isEmpty();
    }
}
