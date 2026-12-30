package com.nowone.web.mvc.spring.config;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/** 로컬 임의 포트에서 요청 순서를 확인한다. 헤더와 본문을 기록하지 않는다. */
final class HttpStub implements AutoCloseable {
    private record Reply(String method, String path, int status, String json) {}

    private final Queue<Reply> replies = new ConcurrentLinkedQueue<>();
    private final AtomicInteger unexpected = new AtomicInteger();
    private final HttpServer server;

    HttpStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::respond);
        server.start();
    }

    URI origin() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    void expect(String method, String path, int status, String json) {
        replies.add(new Reply(method, path, status, json));
    }

    private void respond(HttpExchange exchange) throws IOException {
        try (exchange) {
            Reply reply = replies.poll();
            if (reply == null
                    || !reply.method.equals(exchange.getRequestMethod())
                    || !reply.path.equals(exchange.getRequestURI().toString())) {
                unexpected.incrementAndGet();
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] body = reply.json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(reply.status, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    @Override
    public void close() {
        server.stop(0);
        if (!replies.isEmpty() || unexpected.get() != 0) throw new AssertionError("대역 요청 수 또는 순서 불일치");
    }
}
