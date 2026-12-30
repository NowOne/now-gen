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
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** #327 전용. 실제 제품과 동일한 JAR을 임시 H2 및 루프백 주소로만 실행한다. */
class M4ViewTest {
    /** 실제 JAR에서 부서 사용자 조회와 M4 화면 계약을 검증한다. */
    @Test
    void checkMembershipRead(@TempDir Path temp) throws Exception {
        Path root = Path.of("../..").toAbsolutePath().normalize();
        Path builds = root.resolve("build/327");
        Path output = Files.createTempDirectory(builds, "run-");
        String db = "jdbc:h2:file:" + temp.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        ProcessBuilder browser = new ProcessBuilder().directory(root.toFile());
        try (E2eData data = E2eData.openJarFixture(temp, db)) {
            Fixture fixture = new Fixture(data);
            Fixture.Account administrator = Fixture.Account.ADMIN;
            browser.environment()
                    .put("ADMIN_LOGIN", fixture.account(administrator).login());
            browser.environment().put("ADMIN_PASSWORD", fixture.password(administrator));
            Fixture.Account denied = Fixture.Account.DENIED;
            browser.environment()
                    .put("DENIED_LOGIN", fixture.account(denied).login());
            browser.environment().put("DENIED_PASSWORD", fixture.password(denied));
        }
        String[] variants = !"app".equals(System.getenv("M4_STAGE"))
                ? new String[] {"root"}
                : new String[] {"root", "app"};
        for (String variant : variants) {
            Path jar = builds.resolve("app.jar");
            assertTrue(Files.isRegularFile(jar));
            int port;
            try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
                port = socket.getLocalPort();
            }
            String context = variant.equals("root") ? "" : "/nowjs-check";
            String origin = "http://127.0.0.1:" + port + context;
            Process server = new ProcessBuilder(
                            ProcessHandle.current().info().command().orElseThrow(),
                            "-jar",
                            jar.toString(),
                            "--spring.profiles.active=test",
                            "--server.servlet.context-path=" + context,
                            "--custapp.extprop.path=file:" + temp.resolve("unused.properties"),
                            "--server.address=127.0.0.1",
                            "--server.port=" + port,
                            "--spring.datasource.url=" + db,
                            "--spring.datasource.driver-class-name=org.h2.Driver",
                            "--spring.datasource.username=sa",
                            "--spring.datasource.password=",
                            "--spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                            "--spring.datasource.hikari.jdbc-url=" + db,
                            "--spring.sql.init.mode=never",
                            "--spring.jpa.hibernate.ddl-auto=none",
                            "--spring.jpa.properties.hibernate.hbm2ddl.auto=none",
                            "--spring.jpa.properties.hibernate.show_sql=false",
                            "--now.a2ui.directory=" + temp,
                            "--logging.level.root=WARN")
                    .directory(temp.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            try {
                waitForApp(server, origin);
                Process test = browser.command(
                                "node",
                                "aiworks/working/2026_12/task_m4_327/probe.cjs",
                                origin,
                                variant,
                                output.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(output.resolve(variant + ".log").toFile())
                        .start();
                try {
                    assertTrue(test.waitFor(5, TimeUnit.MINUTES));
                    assertEquals(0, test.exitValue(), "비식별 근거 확인 " + output);
                } finally {
                    test.destroyForcibly();
                }
            } finally {
                server.destroy();
                if (!server.waitFor(15, TimeUnit.SECONDS)) {
                    server.destroyForcibly().waitFor();
                }
            }
        }
    }

    private static void waitForApp(Process server, String origin) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create(origin + "/adm"))
                .timeout(Duration.ofSeconds(5))
                .build();
        long end = System.nanoTime() + Duration.ofMinutes(2).toNanos();
        while (server.isAlive() && System.nanoTime() < end) {
            try {
                int status = client.send(request, HttpResponse.BodyHandlers.discarding())
                        .statusCode();
                if (status == 200 || status == 302) return;
            } catch (IOException pending) {
                // 임시 서버가 아직 기동 중이다.
            }
            Thread.sleep(250);
        }
        throw new IllegalStateException("격리 JAR 기동 실패");
    }
}
