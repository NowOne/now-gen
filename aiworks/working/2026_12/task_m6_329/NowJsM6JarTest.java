package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "NOWJS_TEST_JAR", matches = ".+")
class NowJsM6JarTest {
    /** 격리 HR 데이터에서 부서 선택 해제·지연 응답과 소속 쓰기 계약을 확인한다. */
    @Test
    void packagedSurfacePreservesHrBindingAndStudioContracts(@TempDir Path directory) throws Exception {
        Path evidence = Path.of(System.getenv("NOWJS_TEST_EVIDENCE")).toAbsolutePath();
        Files.createDirectories(evidence);
        Path jar = Path.of(System.getenv("NOWJS_TEST_JAR")).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), "실행 JAR 경로 확인");
        String url = "jdbc:h2:file:" + directory.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        String login;
        String password;
        String deniedLogin;
        String deniedPassword;
        try (E2eData data = E2eData.openJarFixture(directory, url)) {
            Fixture fixture = new Fixture(data);
            login = fixture.account(Fixture.Account.ADMIN).login();
            password = fixture.password(Fixture.Account.ADMIN);
            deniedLogin = fixture.account(Fixture.Account.DENIED).login();
            deniedPassword = fixture.password(Fixture.Account.DENIED);
        }

        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        URI origin = URI.create("http://127.0.0.1:" + port);
        String contextPath = System.getenv().getOrDefault("NOWJS_TEST_CONTEXT_PATH", "");
        Path javaExecutable =
                ProcessHandle.current().info().command().map(Path::of).orElseThrow();
        Process server = new ProcessBuilder(
                        javaExecutable.toString(),
                        "-jar",
                        jar.toString(),
                        "--spring.profiles.active=test",
                        "--server.address=127.0.0.1",
                        "--server.port=" + port,
                        "--server.servlet.context-path=" + contextPath,
                        "--spring.datasource.url=" + url,
                        "--spring.datasource.hikari.jdbc-url=" + url,
                        "--spring.sql.init.mode=never",
                        "--spring.jpa.hibernate.ddl-auto=none",
                        "--spring.jpa.properties.hibernate.hbm2ddl.auto=none",
                        "--spring.jpa.properties.hibernate.show_sql=false",
                        "--now.a2ui.directory=" + directory,
                        "--logging.level.root=WARN")
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(evidence.resolve("jar-server.log").toFile())
                .start();
        try {
            awaitServer(server, origin.resolve(contextPath + "/adm"));
            ProcessBuilder command = new ProcessBuilder(
                    "node", "../../aiworks/working/2026_12/task_m6_329/probe.cjs", "jar", origin.toString(), evidence.toString());
            command.environment().put("A2UI_TEST_LOGIN", login);
            command.environment().put("A2UI_TEST_PASSWORD", password);
            command.environment().put("A2UI_TEST_DENIED_LOGIN", deniedLogin);
            command.environment().put("A2UI_TEST_DENIED_PASSWORD", deniedPassword);
            Process browser = command.redirectErrorStream(true)
                    .redirectOutput(evidence.resolve("jar-browser.log").toFile())
                    .start();
            try {
                assertTrue(browser.waitFor(3, TimeUnit.MINUTES), "브라우저 시간 초과");
                assertEquals(0, browser.exitValue(), "jar-browser.log와 jar.json 확인");
            } finally {
                browser.destroyForcibly();
            }
        } finally {
            server.destroyForcibly();
            server.waitFor(10, TimeUnit.SECONDS);
        }
    }

    private static void awaitServer(Process server, URI entry) throws InterruptedException {
        HttpRequest request =
                HttpRequest.newBuilder(entry).timeout(Duration.ofSeconds(2)).build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            Instant deadline = Instant.now().plusSeconds(90);
            while (server.isAlive() && Instant.now().isBefore(deadline)) {
                try {
                    int status = client.send(request, HttpResponse.BodyHandlers.discarding())
                            .statusCode();
                    if (status == 200 || status == 302) return;
                } catch (IOException ignored) {
                    // 아직 서버 소켓을 열지 않았다.
                }
                Thread.sleep(250);
            }
        }
        throw new IllegalStateException("관리자 실행 JAR가 준비되지 않았습니다. jar-server.log를 확인하세요.");
    }
}
