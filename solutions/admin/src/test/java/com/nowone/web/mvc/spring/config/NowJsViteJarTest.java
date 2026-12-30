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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "NOWJS_TEST_JAR", matches = ".+")
class NowJsViteJarTest {
    /** 격리 HR 데이터로 부서 6명·직무 1명과 실행 JAR의 Vite 자산 요청을 확인한다. */
    @Test
    void packagedViteSampleUsesExistingDepartmentQueries(@TempDir Path directory) throws Exception {
        runJar(directory);
    }

    private void runJar(Path directory) throws Exception {
        Path evidence = Path.of(System.getenv("NOWJS_TEST_EVIDENCE")).toAbsolutePath();
        Files.createDirectories(evidence);
        Path jar = Path.of(System.getenv("NOWJS_TEST_JAR")).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), "실행 JAR 경로 확인");
        assertNoPackagedUi25d(jar);
        String url = "jdbc:h2:file:" + directory.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        String login;
        String password;
        boolean flm = "true".equals(System.getenv("NOWJS_M9_FLM"));
        String roleTestLogin = null;
        String roleTestPassword = null;
        String regularLogin = null;
        String regularPassword = null;
        try (E2eData data = E2eData.openJarFixture(directory, url)) {
            Fixture fixture = new Fixture(data);
            login = fixture.account(Fixture.Account.ADMIN).login();
            password = fixture.password(Fixture.Account.ADMIN);
            if (flm) {
                data.jdbc()
                        .update(
                                """
                        insert into now_flm_file_folder (oid, folder_name, folder_type, owner_oid, full_path, node_depth, sort_order, item_status, insert_user, insert_time, update_user, update_time)
                        values ('m9FixtureFolder','M9 fixture','PERSONAL',?,'/m9FixtureFolder',0,0,'ENABLED',?,1700000000000,?,1700000000000)
                        """,
                                fixture.account(Fixture.Account.ADMIN).oid(),
                                fixture.account(Fixture.Account.ADMIN).oid(),
                                fixture.account(Fixture.Account.ADMIN).oid());
            }
            if ("true".equals(System.getenv("NOWJS_M8_SHARE"))) {
                data.jdbc().update("""
                        insert into now_share_ip_filter (oid,entity_oid,entity_type,ip_title,ip_value,ip_type,access_type,item_status,insert_user,insert_time,update_user,update_time)
                        values ('e2eM8Ip','client0001','CLIENT','M8 격리 IP','192.0.2.123','IP','ALLOW','DISABLED','sysuseroid',1700000000000,'sysuseroid',1700000000000)
                        """);
            }
            if ("true".equals(System.getenv("NOWJS_M8_CMS"))) {
                regularLogin = fixture.account(Fixture.Account.READ_ONLY).login();
                regularPassword = fixture.password(Fixture.Account.READ_ONLY);
                roleTestLogin = fixture.account(Fixture.Account.MANAGER).login();
                roleTestPassword = fixture.password(Fixture.Account.MANAGER);
                data.jdbc().update("""
                        insert into now_am_role_subject (oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,insert_user,insert_time,update_user,update_time)
                        values ('e2eM8Reviewer','roleoid0001','USER','e2eManager','M8 검토자',0,4102441199000,'sysuseroid',1700000000000,'sysuseroid',1700000000000)
                        """);
            }
            if ("true".equals(System.getenv("NOWJS_M8_AM")) && roleTestLogin == null) {
                roleTestLogin = fixture.account(Fixture.Account.READ_ONLY).login();
                roleTestPassword = fixture.password(Fixture.Account.READ_ONLY);
            }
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
                        "--file.upload.path=" + directory.resolve("uploads"),
                        "--logging.level.root=WARN")
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(evidence.resolve("jar-server.log").toFile())
                .start();
        try {
            awaitServer(server, origin.resolve(contextPath + "/adm"));
            String script = flm
                    ? "../../aiworks/working/2026_12/task_m9_332_probe.cjs"
                    : "../../tools/verification/test/nowjs-vite.cjs";
            ProcessBuilder command = new ProcessBuilder("node", script, "jar", origin.toString(), evidence.toString());
            command.environment().put("A2UI_TEST_LOGIN", login);
            command.environment().put("A2UI_TEST_PASSWORD", password);
            if (roleTestLogin != null) {
                command.environment().put("NOWJS_AM_TEST_LOGIN", roleTestLogin);
                command.environment().put("NOWJS_AM_TEST_PASSWORD", roleTestPassword);
            }
            if (regularLogin != null) {
                command.environment().put("NOWJS_CMS_REGULAR_LOGIN", regularLogin);
                command.environment().put("NOWJS_CMS_REGULAR_PASSWORD", regularPassword);
            }
            Process browser = command.redirectErrorStream(true)
                    .redirectOutput(evidence.resolve("jar-browser.log").toFile())
                    .start();
            try {
                assertTrue(browser.waitFor(3, TimeUnit.MINUTES), "브라우저 시간 초과");
                assertEquals(0, browser.exitValue(), "jar-browser.log와 브라우저 검사 결과 확인");
            } finally {
                browser.destroyForcibly();
            }
        } finally {
            server.destroyForcibly();
            server.waitFor(10, TimeUnit.SECONDS);
        }
        if (flm) {
            boolean fileManager = "true".equals(System.getenv("NOWJS_M9_FILE_MANAGER"));
            int extraCancelled = "true".equals(System.getenv("NOWJS_M9_CANCEL_RECOVERY")) ? 3 : 0;
            try (Connection connection = DriverManager.getConnection(url, "sa", "");
                    Statement statement = connection.createStatement();
                    ResultSet result = statement.executeQuery(
                            "select count(*), count(case when item_status='DISABLED' then 1 end) from now_flm_file_item")) {
                assertTrue(result.next());
                assertEquals(
                        (fileManager ? 2 : 1) + extraCancelled, result.getInt(1), "응답 유실 재전송으로 임시 항목이 중복되어서는 안 된다");
                assertEquals(1 + extraCancelled, result.getInt(2), "취소된 임시 항목은 비활성 상태여야 한다");
                if (extraCancelled > 0) {
                    try (ResultSet markers = statement.executeQuery(
                            "select count(*) from now_flm_file_item where item_status='DISABLED' and storage_key like '.temporary-upload-cancelled/%'")) {
                        assertTrue(markers.next());
                        assertEquals(1, markers.getInt(1), "저장 전 취소가 늦은 전송을 차단할 비활성 예약을 남겨야 한다");
                    }
                }
            }
            try (Stream<Path> files = Files.walk(directory.resolve("uploads"))) {
                assertEquals(
                        fileManager ? 1 : 0,
                        files.filter(Files::isRegularFile).count(),
                        "임시 물리 파일만 정리하고 일반 파일을 보존해야 한다");
            }
        }
    }

    /** 실행 JAR의 관리자 클래스·리소스와 WebUI 라이브러리에서 제거한 산출물이 다시 포함되지 않는지 확인한다. */
    private static void assertNoPackagedUi25d(Path jar) throws IOException {
        try (ZipFile boot = new ZipFile(jar.toFile())) {
            boot.stream().forEach(NowJsViteJarTest::assertNotUi25d);
            ZipEntry library = boot.stream()
                    .filter(entry -> entry.getName().startsWith("BOOT-INF/lib/now-cm-webui-")
                            && entry.getName().endsWith(".jar"))
                    .findFirst()
                    .orElseThrow();
            try (ZipInputStream web = new ZipInputStream(boot.getInputStream(library))) {
                for (ZipEntry entry = web.getNextEntry(); entry != null; entry = web.getNextEntry()) {
                    assertNotUi25d(entry);
                    String name = entry.getName();
                    if (name.endsWith("/dist/app/.vite/license.md")) {
                        String text = new String(web.readAllBytes(), StandardCharsets.UTF_8);
                        assertTrue(text.contains("markdown-it - 15.1.1 (MIT)"));
                        assertTrue(text.contains("Copyright (c) 2014 Vitaly Puzrin, Alex Kocharin."));
                    }
                }
            }
        }
    }

    private static void assertNotUi25d(ZipEntry entry) {
        String name = entry.getName();
        assertTrue(
                !name.contains("/ui25d/")
                        && !name.startsWith("ui25d/")
                        && !name.contains("/Ui25d")
                        && !name.contains("/ui25d.min.")
                        && !name.endsWith("/fragments/ui25dlayout.html")
                        && !name.contains("/samples/spineboy/")
                        && !name.endsWith("/samples/vendor/spine-phaser-v4.min.js"),
                () -> "제거한 UI25D 산출물이 패키지에 포함됨: " + name);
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
