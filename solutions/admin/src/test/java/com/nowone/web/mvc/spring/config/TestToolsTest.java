package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class TestToolsTest {
    /** 5분 만료 경계에 도달하면 다른 시간대로 조회해도 같은 시점이다. */
    @Test
    void advancesWithoutWaiting() {
        TestClock clock = new TestClock(Instant.EPOCH);
        Clock seoul = clock.withZone(ZoneId.of("Asia/Seoul"));
        Instant expires = clock.instant().plusSeconds(300);
        clock.advance(Duration.ofMillis(299999));
        assertTrue(seoul.instant().isBefore(expires));
        clock.advance(Duration.ofMillis(1));
        assertEquals(expires, seoul.instant());
        assertThrows(IllegalArgumentException.class, () -> clock.advance(Duration.ofSeconds(-1)));
    }

    /** 같은 호출에서 장애 후 재시도 성공을 순서대로 재현한다. */
    @Test
    void stubReturnsScriptedResponses() throws Exception {
        try (HttpStub stub = new HttpStub();
                HttpClient client = HttpClient.newHttpClient()) {
            stub.expect("POST", "/notify", 503, "{}");
            stub.expect("POST", "/notify", 200, "{\"ok\":true}");
            HttpRequest request = HttpRequest.newBuilder(stub.origin().resolve("/notify"))
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .build();
            assertEquals(
                    503,
                    client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
            assertEquals(
                    "{\"ok\":true}",
                    client.send(request, HttpResponse.BodyHandlers.ofString()).body());
        }
        assertThrows(AssertionError.class, () -> {
            try (HttpStub stub = new HttpStub()) {
                stub.expect("GET", "/missing", 200, "{}");
            }
        });
    }
}
