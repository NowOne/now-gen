package com.nowone.cm.web.http.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HttpUrlConnServiceTest {

    private HttpServer server;
    private int port;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newSingleThreadExecutor());
        port = server.getAddress().getPort();
        baseUrl = "http://127.0.0.1:" + port;
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("GET 호출 시 status code·body·content-type이 정상 반환된다")
    void getCallReturnsBodyAndStatus() throws Exception {
        registerHandler("/hello", 200, "text/plain", "hello world");

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req =
                ClientRequest.builder().url(baseUrl + "/hello").method("GET").build();

        HttpUrlConnService.Result result = svc.call(req);

        assertThat(result.getHttpStatusCode()).isEqualTo(200);
        assertThat(result.getContent()).isEqualTo("hello world");
        // headerMap에 어떤 Content-Type 변형이 들어오는지 확인
        String anyContentType = result.getHeaderMap().entrySet().stream()
                .filter(e -> e.getKey().toLowerCase().contains("content-type"))
                .flatMap(e -> e.getValue().stream())
                .findFirst()
                .orElse("");
        assertThat(anyContentType.toLowerCase()).contains("text/plain");
    }

    @Test
    @DisplayName("POST 호출 시 body가 서버에 전달된다")
    void postCallSendsBody() throws Exception {
        StringBuilder captured = new StringBuilder();
        registerCaptureHandler("/echo", 200, "text/plain", captured);

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req = ClientRequest.builder()
                .url(baseUrl + "/echo")
                .method("POST")
                .contentType("text/plain")
                .content("ping")
                .build();

        HttpUrlConnService.Result result = svc.call(req);

        assertThat(result.getHttpStatusCode()).isEqualTo(200);
        assertThat(captured.toString()).isEqualTo("ping");
    }

    @Test
    @DisplayName("4xx/5xx 응답도 status code가 보존된다")
    void non2xxStatusIsPreserved() throws Exception {
        registerHandler("/missing", 404, "text/plain", "nope");

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req =
                ClientRequest.builder().url(baseUrl + "/missing").method("GET").build();

        HttpUrlConnService.Result result = svc.call(req);

        assertThat(result.getHttpStatusCode()).isEqualTo(404);
    }

    @Test
    @DisplayName("Set-Cookie 응답 헤더가 Result.cookies로 수집된다")
    void setCookieHeaderCollected() throws Exception {
        server.createContext("/cookie", exchange -> {
            exchange.getResponseHeaders().add("Set-Cookie", "sid=abc; Path=/");
            exchange.getResponseHeaders().add("Set-Cookie", "uid=42; Path=/");
            byte[] body = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req =
                ClientRequest.builder().url(baseUrl + "/cookie").method("GET").build();

        HttpUrlConnService.Result result = svc.call(req);

        assertThat(result.getCookies()).containsExactly("sid=abc; Path=/", "uid=42; Path=/");
    }

    @Test
    @DisplayName("Result record의 headerMap·cookies�� 외부 변조에 대해 불변이다")
    void resultIsDefensivelyCopied() throws Exception {
        registerHandler("/x", 200, "application/json", "{}");

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req =
                ClientRequest.builder().url(baseUrl + "/x").method("GET").build();

        HttpUrlConnService.Result result = svc.call(req);

        // record는 final 필드, Map.copyOf/List.copyOf는 immutable map/list 반환
        // 외부에서 headerMap/cookies를 가져와 변조 시도 → 원본은 영향 없음
        List<String> firstCookies = result.getCookies();
        Map<String, List<String>> headerMapView = result.getHeaderMap();

        assertThat(firstCookies).isUnmodifiable();
        assertThat(headerMapView).isUnmodifiable();
        // getHeaders(name)도 immutable List 반환
        assertThat(result.getHeaders("X-Missing")).isEmpty();
    }

    @Test
    @DisplayName("Result.withContent는 새 인스턴스를 반환하고 원본은 변하지 않는다 (불변성)")
    void resultWithContentReturnsNewInstance() throws Exception {
        registerHandler("/x", 200, "text/plain", "orig");

        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        ClientRequest req =
                ClientRequest.builder().url(baseUrl + "/x").method("GET").build();

        HttpUrlConnService.Result original = svc.call(req);
        HttpUrlConnService.Result updated = original.withContent("new");

        assertThat(original.getContent()).isEqualTo("orig");
        assertThat(updated.getContent()).isEqualTo("new");
        assertThat(original).isNotSameAs(updated);
    }

    @Test
    @DisplayName("buildParamString는 URL-encoded form body를 생성한��")
    void buildParamStringEncodes() {
        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        Map<String, String> params = new HashMap<>();
        params.put("a", "1");
        params.put("b c", "2&3");

        String body = svc.buildParamString(params);

        assertThat(body).contains("a=1");
        assertThat(body).contains("b+c=2%263"); // space → '+', '&' → '%26'
        assertThat(body).contains("&");
    }

    @Test
    @DisplayName("buildParamString는 null 또는 빈 map에서 null을 반환한다")
    void buildParamStringHandlesEmpty() {
        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        assertThat(svc.buildParamString(null)).isNull();
        assertThat(svc.buildParamString(Map.of())).isNull();
    }

    @Test
    @DisplayName("buildCookieString는 key=value 쌍을 '; '로 연결한다")
    void buildCookieStringJoins() {
        HttpUrlConnService svc = new HttpUrlConnService(5_000);
        Map<String, String> cookies = new HashMap<>();
        cookies.put("a", "1");
        cookies.put("b", " 2 ");

        String header = svc.buildCookieString(cookies);

        assertThat(header).contains("a=1");
        assertThat(header).contains("b=2");
        assertThat(header).contains("; ");
    }

    private void registerHandler(String path, int status, String contentType, String body) {
        server.createContext(path, exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", contentType);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
    }

    private void registerCaptureHandler(String path, int status, String contentType, StringBuilder sink) {
        server.createContext(path, exchange -> {
            byte[] in = exchange.getRequestBody().readAllBytes();
            sink.append(new String(in, StandardCharsets.UTF_8));
            byte[] out = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", contentType);
            exchange.sendResponseHeaders(status, out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        });
    }
}
