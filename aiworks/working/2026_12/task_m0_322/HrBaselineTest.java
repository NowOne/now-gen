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

/** #322 전용. 실제 제품과 동일한 JAR을 임시 H2 및 루프백 주소로만 실행한다. */
class HrBaselineTest {
    /**
     * 같은 회사에서 관리 계정과 제한 계정의 부서 사용자 조회를 비교한다.
     * 여러 소속 중 한 직무만 고를 수 있는 연구소를 사용해 전체 6명과 joboid05 1명의 소속 ID가
     * 세 화면에서 같은지 확인한다. 제한 계정에는 목록이 보이지 않아야 하며, 기본 JAR로 복귀하면
     * 표본 없이 기존 화면과 A2UI의 조회 결과가 유지되어야 한다.
     */
    @Test
    void compareReadPaths(@TempDir Path temp) throws Exception {
        Path root = Path.of("../..").toAbsolutePath().normalize();
        Path builds = root.resolve("build/322");
        Path output = Files.createTempDirectory(builds, "run-");
        String db = "jdbc:h2:file:" + temp.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        ProcessBuilder browser = new ProcessBuilder().directory(root.toFile());
        try (E2eData data = E2eData.openJarFixture(temp, db)) {
            Fixture fixture = new Fixture(data);
            for (Fixture.Account account : new Fixture.Account[] {Fixture.Account.ADMIN, Fixture.Account.DENIED}) {
                browser.environment()
                        .put(account.name() + "_LOGIN", fixture.account(account).login());
                browser.environment().put(account.name() + "_PASSWORD", fixture.password(account));
            }
            assertEquals(
                    fixture.account(Fixture.Account.ADMIN).company(),
                    fixture.account(Fixture.Account.DENIED).company());
        }
        for (String variant : new String[] {"vite", "default"}) {
            Path jar = builds.resolve(variant + ".jar");
            assertTrue(Files.isRegularFile(jar));
            int port;
            try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
                port = socket.getLocalPort();
            }
            String origin = "http://127.0.0.1:" + port;
            Process server = new ProcessBuilder(
                            ProcessHandle.current().info().command().orElseThrow(),
                            "-jar",
                            jar.toString(),
                            "--spring.profiles.active=test",
                            "--server.address=127.0.0.1",
                            "--server.port=" + port,
                            "--spring.datasource.url=" + db,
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
                                "aiworks/working/2026_12/task_m0_322/read.cjs",
                                origin,
                                variant,
                                output.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(output.resolve(variant + ".log").toFile())
                        .start();
                try {
                    assertTrue(test.waitFor(3, TimeUnit.MINUTES));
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
