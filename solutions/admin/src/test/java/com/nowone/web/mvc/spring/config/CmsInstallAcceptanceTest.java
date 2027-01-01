package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

/** 계정과 빈 작업 공간만 시험 코드로 준비하고 사용자 단계는 브라우저에서 수행한다. */
class CmsInstallAcceptanceTest {
    private Path evidence =
            Path.of("../../build/accept11/editor").toAbsolutePath().normalize();

    /** 동일한 공개 주소를 유지하도록 두 설치의 포트를 고정해 백업 복구 후 새 브라우저로 다시 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_ACCEPT", matches = "embedded|installed")
    void installation(@TempDir Path directory) throws Exception {
        Files.createDirectories(evidence);
        if ("embedded".equals(System.getenv("NOW_CMS_ACCEPT"))) {
            try (E2eData data = E2eData.cmsMedia(directory)) {
                browse("http://127.0.0.1:" + data.port(), accounts(data), false, "accept-editor");
            }
            return;
        }
        Path jar = Path.of(System.getenv("NOW_CMS_JAR")).toAbsolutePath();
        Path initial = Files.createDirectory(directory.resolve("first"));
        Map<String, String> accounts;
        try (E2eData data = E2eData.cmsInstall(initial, url(initial))) {
            accounts = accounts(data);
        }
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        run(initial, jar, accounts, port, false, "accept-editor");
        Path backup = Files.createDirectory(directory.resolve("backup"));
        snapshot(initial, backup);
        Path restored = Files.createDirectory(directory.resolve("restored"));
        snapshot(backup, restored);
        run(restored, jar, accounts, port, true, "accept-editor");
    }

    /** 실제 관찰에 앞서 #11과 동일한 후보의 직원·운영자 화면을 각기 새 DB에서 확인한다. */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"staff", "admin"})
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_USABILITY", matches = "staff|admin|both|working")
    void usability(String role, @TempDir Path home) throws Exception {
        String selection = System.getenv("NOW_CMS_USABILITY");
        if ("working".equals(selection)) {
            evidence = Files.createDirectories(
                    Path.of("../../build/accept12-working").toAbsolutePath().normalize());
            try (E2eData data = E2eData.cmsMedia(home)) {
                Map<String, String> users = new HashMap<>();
                if ("staff".equals(role)) CmsStaffAcceptanceTest.staffAccounts(data, users);
                else users.putAll(accounts(data));
                browse("http://127.0.0.1:" + data.port(), users, false, "usability-" + role);
            }
            return;
        }
        org.junit.jupiter.api.Assumptions.assumeTrue("both".equals(selection) || role.equals(selection));
        Path jar = Path.of(System.getenv("NOW_CMS_JAR")).toAbsolutePath();
        verifyJar(jar, "2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac");
        evidence = Files.createDirectories(
                Path.of("../../build/accept12").toAbsolutePath().normalize());
        Map<String, String> users = new HashMap<>();
        try (E2eData data = E2eData.cmsInstall(home, url(home))) {
            if ("staff".equals(role)) CmsStaffAcceptanceTest.staffAccounts(data, users);
            else users.putAll(accounts(data));
        }
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        run(home, jar, users, port, false, "usability-" + role);
    }

    private static void verifyJar(Path jar, String expected) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (java.io.InputStream input = new java.security.DigestInputStream(Files.newInputStream(jar), digest)) {
            input.transferTo(java.io.OutputStream.nullOutputStream());
        }
        assertEquals(expected, HexFormat.of().formatHex(digest.digest()), "CMS 후보 불일치");
    }

    /** 시험용 계정·게시판을 준비한다. 화면 폭과 입력 방식에 따른 손실·중복을 확인하며 기기 시험 때는 별도 DB만 남긴다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_MOBILE", matches = "browser|fixture")
    void mobile(@TempDir Path directory) throws Exception {
        boolean fixture = "fixture".equals(System.getenv("NOW_CMS_MOBILE"));
        Path root = Files.createDirectories(
                Path.of("../../build/accept20").toAbsolutePath().normalize());
        evidence = Files.createTempDirectory(root, fixture ? "device-" : "mobile-");
        Path home = fixture ? Files.createDirectory(evidence.resolve("home")) : directory;
        Map<String, String> users = new HashMap<>();
        try (E2eData data = E2eData.cmsInstall(home, url(home))) {
            users.putAll(accounts(data));
            CmsStaffAcceptanceTest.staffAccounts(data, users);
            data.jdbc().update("""
                insert into now_cms_board(oid,board_type,board_name,dept_oid,write_yn,comment_yn,sort_order,node_depth,full_path,item_status,insert_user,update_user,insert_time,update_time)
                values('free20','STAFF','자유게시판',null,'Y','Y',25,0,'/free20','ENABLED','sysuseroid','sysuseroid',1,1)
                """);
        }
        if (fixture) {
            Files.writeString(
                    evidence.resolve("accounts.json"),
                    new tools.jackson.databind.json.JsonMapper().writeValueAsString(users),
                    StandardOpenOption.CREATE_NEW);
            return;
        }
        Path jar = Path.of(System.getenv("NOW_CMS_JAR")).toAbsolutePath();
        verifyJar(jar, System.getenv("NOW_CMS_SHA256"));
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        run(home, jar, users, port, false, "mobile20");
    }

    /** A에서 승인한 문서와 파일을 B에서 같은 계약으로 열고, 소속 회수 후 차단과 다시 기동한 A의 독립성을 검증한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_ASSEMBLY", matches = "true")
    void assembly(@TempDir Path root) throws Exception {
        evidence = Files.createTempDirectory(
                Files.createDirectories(
                        Path.of("../../build/accept15").toAbsolutePath().normalize()),
                "run-");
        Path a = Files.createDirectory(root.resolve("home"));
        Path b = Files.createDirectory(root.resolve("portal"));
        Path again = Files.createDirectory(root.resolve("again"));
        Path jar = Path.of(System.getenv("NOW_CMS_JAR"));
        Map<String, String> users = new HashMap<>();
        try (E2eData data = E2eData.cmsInstall(a, url(a))) {
            users.putAll(accounts(data));
            CmsStaffAcceptanceTest.staffAccounts(data, users);
        }
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        run(a, jar, users, port, false, "accept-editor");
        snapshot(a, b);
        snapshot(a, again);
        try (java.sql.Connection connection = java.sql.DriverManager.getConnection(url(b), "sa", "");
                java.sql.Statement sql = connection.createStatement()) {
            assertEquals(1, sql.executeUpdate("""
                insert into now_cms_board(oid,board_type,board_name,dept_oid,write_yn,comment_yn,sort_order,node_depth,full_path,item_status,insert_user,update_user,insert_time,update_time)
                values('reader15','STAFF_DEPT','공식 문서 독자','deptoid0003','N','N',5,0,'/reader15','ENABLED','sysuseroid','sysuseroid',1,1)
                """));
        }
        verifyBoardCount(b, 0);
        run(b, Path.of(System.getenv("NOW_PORTAL_JAR")), users, port, false, "portal15");
        verifyBoardCount(b, 2);
        run(again, jar, users, port, true, "accept-editor");
        verifyBoardCount(again, 0);
    }

    private void verifyBoardCount(Path home, int count) throws Exception {
        try (java.sql.Connection connection = java.sql.DriverManager.getConnection(url(home), "sa", "");
                java.sql.Statement sql = connection.createStatement();
                java.sql.ResultSet rows = sql.executeQuery("""
                        select board_name from now_cms_board
                        where board_name in ('자유게시판','개발팀 게시판','권한 없는 등록')
                        """)) {
            java.util.Set<String> names = new java.util.HashSet<>();
            while (rows.next()) assertTrue(names.add(rows.getString(1)), "중복 게시판");
            assertEquals(count, names.size());
            assertFalse(names.contains("권한 없는 등록"));
        }
    }

    private String portalUrl(Path home) {
        return url(home).replace("DB_CLOSE_ON_EXIT=FALSE", "AUTO_SERVER=TRUE");
    }

    private void revoke(Path home) throws Exception {
        try (java.sql.Connection connection = java.sql.DriverManager.getConnection(portalUrl(home), "sa", "");
                java.sql.Statement sql = connection.createStatement()) {
            connection.setAutoCommit(false);
            assertEquals(1, sql.executeUpdate("""
                update now_hr_group_user set item_status='DISABLED'
                where group_oid='deptoid0003' and user_oid=(select oid from now_hr_user where user_name='개발팀 가')
                """));
            assertEquals(1, sql.executeUpdate("update now_hr_user set dept_oid='deptoid0004' where user_name='개발팀 가'"));
            connection.commit();
        }
        Files.createFile(evidence.resolve("revoked15"));
    }

    private String url(Path home) {
        return "jdbc:h2:file:" + home.resolve("cms") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
    }

    static Map<String, String> accounts(E2eData data) {
        Fixture fixture = new Fixture(data);
        Fixture.User reviewer = fixture.user().role("SYS_ADMIN").build();
        data.jdbc()
                .update(
                        "insert into now_cms_taxon(oid,taxon_type,taxon_code,taxon_name,taxon_slug,sort_order,node_depth,full_path,item_status,insert_user,update_user,insert_time,update_time) values('category11','CATEGORY','NEWS11','소식','news11',0,0,'/category11','ENABLED','sysuseroid','sysuseroid',1,1)");
        return Map.of(
                "A2UI_TEST_LOGIN",
                fixture.account(Fixture.Account.ADMIN).login(),
                "A2UI_TEST_PASSWORD",
                fixture.password(Fixture.Account.ADMIN),
                "A2UI_REVIEWER",
                reviewer.login(),
                "A2UI_REVIEWER_PASSWORD",
                data.password(reviewer.company(), reviewer.oid()));
    }

    private void snapshot(Path source, Path target) throws Exception {
        snapshot(source, target, evidence);
    }

    static void snapshot(Path source, Path target, Path evidence) throws Exception {
        List<Path> files = new ArrayList<>();
        files.add(source.resolve("cms.mv.db"));
        try (java.util.stream.Stream<Path> paths = Files.walk(source.resolve("uploads"))) {
            files.addAll(paths.filter(Files::isRegularFile).toList());
        }
        assertTrue(files.size() > 1, "업로드 원본이 없습니다");
        for (Path file : files) {
            Path destination = target.resolve(source.relativize(file));
            Files.createDirectories(destination.getParent());
            Files.copy(file, destination);
            assertEquals(-1L, Files.mismatch(file, destination));
        }
        Files.writeString(
                evidence.resolve(target.getFileName() + ".txt"), Instant.now() + " DB=1 uploads=" + (files.size() - 1));
    }

    private void run(Path home, Path jar, Map<String, String> accounts, int port, boolean restored, String scenario)
            throws Exception {
        Path app = Files.copy(jar, home.resolve("cms.jar"));
        assertEquals(-1L, Files.mismatch(jar, app));
        String origin = "http://127.0.0.1:" + port;
        boolean portal = "portal15".equals(scenario);
        String jdbc = portal ? portalUrl(home) : url(home);
        Path log = evidence.resolve(portal ? "portal-server.log" : restored ? "restored.log" : "jar-server.log");
        ProcessBuilder launch = new ProcessBuilder(
                        ProcessHandle.current().info().command().orElseThrow(),
                        "-Dh2.bindAddress=127.0.0.1",
                        "-jar",
                        app.toString(),
                        "--spring.profiles.active=test",
                        "--spring.profiles.group.test=test-db,http-upload",
                        "--server.address=127.0.0.1",
                        "--server.port=" + port,
                        "--spring.datasource.url=" + jdbc,
                        "--spring.datasource.hikari.jdbc-url=" + jdbc,
                        "--spring.datasource.username=sa",
                        "--spring.datasource.password=",
                        "--spring.sql.init.mode=never",
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--spring.jpa.properties.hibernate.hbm2ddl.auto=validate",
                        "--spring.jpa.properties.hibernate.show_sql=false",
                        "--logging.level.root=WARN",
                        "--now.a2ui.directory=" + home,
                        "--file.upload.path=" + home.resolve("uploads"),
                        "--now.cms.site.company=corpcompany0001",
                        "--now.cms.site.notices=notice",
                        "--now.cms.site.news=news",
                        "--now.cms.site.faq=faq",
                        portal ? "--now.portal.reader-board=reader15" : "--spring.main.banner-mode=off")
                .directory(home.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        if ("mobile20".equals(scenario)) {
            // Windows 프로세스 인수의 인용 부호 처리와 무관하게 JSON을 그대로 전달한다.
            launch.environment().put("SSX_WEB_DRAFTS", """
                    {"cms-content":{"model":"CmsContent","schema":"1","fields":["cntTitle","cntBody"],"autoSeconds":2}}
                    """.strip());
        }
        Process server = launch.start();
        try {
            NowJsViteJarTest.awaitServer(server, URI.create(origin + "/adm"));
            browse(origin, accounts, restored, scenario, home);
        } finally {
            server.destroy();
            if (!server.waitFor(20, TimeUnit.SECONDS)) {
                server.destroyForcibly().waitFor();
                fail("서버 종료 시간 초과");
            }
        }
    }

    private void browse(String origin, Map<String, String> accounts, boolean restored, String scenario, Path... homes)
            throws Exception {
        ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/" + scenario + ".cjs");
        runner.environment().putAll(accounts);
        runner.environment().put("A2UI_ORIGIN", origin);
        runner.environment().put("ACCEPT_RESTORED", Boolean.toString(restored));
        runner.environment().put("ACCEPT_EVIDENCE", evidence.toString());
        Path log = evidence.resolve(
                restored
                        ? "restored-browser.log"
                        : scenario.equals("accept-editor") ? "editor-browser.log" : scenario + ".log");
        Process browser =
                runner.redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            if ("portal15".equals(scenario)) {
                long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(4);
                while (System.nanoTime() < deadline && !browser.waitFor(200, TimeUnit.MILLISECONDS)) {
                    if (Files.exists(evidence.resolve("revoke15"))) {
                        revoke(homes[0]);
                        break;
                    }
                }
            }
            assertTrue(browser.waitFor(7, TimeUnit.MINUTES), "브라우저 시험 시간 초과");
            assertEquals(0, browser.exitValue(), log.toString());
        } finally {
            if (browser.isAlive()) browser.destroyForcibly();
        }
    }
}
