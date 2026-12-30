package com.nowone.solutions.access;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** 두 솔루션의 공개 HTTP 계약을 같은 임시 계정과 격리한 브라우저 세션으로 확인한다. */
public final class SolutionServer implements AutoCloseable {
    private final String password = UUID.randomUUID().toString();
    private final ConfigurableApplicationContext context;
    private final URI origin;

    public SolutionServer(Class<?> application, String... arguments) {
        String hash = new BCryptPasswordEncoder().encode(password);
        List<String> settings = new ArrayList<>(List.of(
                "--server.port=0",
                "--server.address=127.0.0.1",
                "--solution.access.accounts[0].username=editor",
                "--solution.access.accounts[0].password=" + hash,
                "--solution.access.accounts[0].role=EDITOR",
                "--solution.access.accounts[1].username=reader",
                "--solution.access.accounts[1].password=" + hash,
                "--solution.access.accounts[1].role=READER"));
        settings.addAll(List.of(arguments));
        context = new SpringApplicationBuilder(application).run(settings.toArray(String[]::new));
        int port = ((WebServerApplicationContext) context).getWebServer().getPort();
        origin = URI.create("http://127.0.0.1:" + port);
    }

    /** HTTP 요청의 최종 저장 결과와 롤백을 실제 계약으로 확인한다. */
    public <T> T bean(Class<T> type) {
        return context.getBean(type);
    }

    /** 각 사용자 전용 쿠키 저장소를 사용한다. */
    public Session login(String username) {
        return new Session(username, password);
    }

    public final class Session {
        private final HttpClient client =
                HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        private final String authorization;

        private Session(String username, String password) {
            authorization = username == null
                    ? null
                    : "Basic "
                            + Base64.getEncoder()
                                    .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        }

        public HttpResponse<String> get(String path) throws IOException, InterruptedException {
            return send(request(path).GET());
        }

        public HttpResponse<String> post(String path, String body, String csrf)
                throws IOException, InterruptedException {
            HttpRequest.Builder request = request(path).header("Content-Type", "application/json");
            if (csrf != null) request.header("X-CSRF-TOKEN", csrf);
            return send(request.POST(HttpRequest.BodyPublishers.ofString(body)));
        }

        private HttpRequest.Builder request(String path) {
            HttpRequest.Builder request =
                    HttpRequest.newBuilder(origin.resolve(path)).timeout(Duration.ofSeconds(10));
            if (authorization != null) request.header("Authorization", authorization);
            return request;
        }

        private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @Override
    public void close() {
        context.close();
    }
}
