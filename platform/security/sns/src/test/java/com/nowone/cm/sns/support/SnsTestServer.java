package com.nowone.cm.sns.support;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 외부 공급자나 실계정 없이 discovery·토큰·JWKS 응답을 제공하는 로컬 HTTP fixture. */
public final class SnsTestServer implements AutoCloseable {
    private final HttpServer httpServer;
    private final Map<String, String> responses = new ConcurrentHashMap<>();

    public SnsTestServer() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        httpServer.createContext("/", exchange -> {
            String response = responses.get(exchange.getRequestURI().getPath());
            byte[] body = (response == null ? "{}" : response).getBytes(StandardCharsets.UTF_8);
            exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(response == null ? 404 : 200, body.length);
            try (java.io.OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(body);
            }
        });
        httpServer.start();
    }

    /** 로컬 서버가 실제 바인딩한 동적 포트의 신뢰 issuer를 반환한다. */
    public String issuer() {
        return "http://127.0.0.1:" + httpServer.getAddress().getPort();
    }

    /** 지정 경로의 다음 요청부터 제공할 JSON 응답을 교체한다. */
    public void respond(String path, String json) {
        responses.put(path, json);
    }

    @Override
    public void close() {
        httpServer.stop(0);
    }
}
