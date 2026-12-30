package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.common.dto.ClientCheck;
import com.nowone.common.inter.ClientCheckInterService;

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
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import javax.sql.DataSource;

@EnabledIfEnvironmentVariable(named = "NOWJS_TEST_JAR", matches = ".+")
class NowJsM7JarTest {
    /** 격리 HR 데이터에서 재인증·복제 탭·로그아웃과 화면 전환을 확인한다. */
    @Test
    void packagedSessionPreservesAuthorizationAndTabLifecycle(@TempDir Path directory) throws Exception {
        Path evidence = Path.of(System.getenv("NOWJS_TEST_EVIDENCE")).toAbsolutePath();
        Files.createDirectories(evidence);
        Path jar = Path.of(System.getenv("NOWJS_TEST_JAR")).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), "실행 JAR 경로 확인");
        String url = "jdbc:h2:file:" + directory.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        String login;
        String password;
        String deniedLogin;
        String deniedPassword;
        String otherLogin = null;
        String otherPassword = null;
        boolean companyStage = "2".equals(System.getenv("M7_STAGE"));
        try (E2eData data = E2eData.openJarFixture(directory, url)) {
            if (companyStage) {
                // 기존 격리 회사 fixture를 파일 H2에도 동일하게 적용한다.
                data.jdbc().update("update now_login_user_info set comp_oid='corpcompany0002' where oid='e2eDenied'");
            }
            Fixture fixture = new Fixture(data);
            login = fixture.account(Fixture.Account.ADMIN).login();
            password = fixture.password(Fixture.Account.ADMIN);
            deniedLogin = fixture.account(Fixture.Account.DENIED).login();
            deniedPassword = fixture.password(Fixture.Account.DENIED);
            if (companyStage) {
                otherLogin = fixture.account(Fixture.Account.OTHER_COMPANY).login();
                otherPassword = fixture.password(Fixture.Account.OTHER_COMPANY);
                new ResourceDatabasePopulator(new ClassPathResource("e2e/tenant/companies.sql"))
                        .execute(data.bean(DataSource.class));
                CompanyIsolationTest.prepareCompanies(data.jdbc());
                data.jdbc().update("delete from E2E_B.now_hr_group_user where oid<>'e2eLink1'");
                data.jdbc().update("update E2E_B.now_hr_group_user set user_oid='e2eCompanyB' where oid='e2eLink1'");
                data.jdbc().update("update E2E_B.now_hr_group set group_name='회사 B 연구소' where oid='deptoid0002'");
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
                        "--html.admin.login.form=" + System.getenv().getOrDefault("NOWJS_LOGIN_VIEW", "admin/loginForm"),
                        "--logging.level.root=WARN")
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(evidence.resolve("jar-server.log").toFile())
                .start();
        try {
            awaitServer(server, origin.resolve(contextPath + "/adm"));
            ProcessBuilder command = new ProcessBuilder(
                    "node", "../../aiworks/working/2026_12/task_m7_330/probe.cjs", "jar", origin.toString(), evidence.toString());
            command.environment().put("A2UI_TEST_LOGIN", login);
            command.environment().put("A2UI_TEST_PASSWORD", password);
            command.environment().put("A2UI_TEST_DENIED_LOGIN", deniedLogin);
            command.environment().put("A2UI_TEST_DENIED_PASSWORD", deniedPassword);
            if (companyStage) {
                command.environment().put("M7_OTHER_LOGIN", otherLogin);
                command.environment().put("M7_OTHER_PASSWORD", otherPassword);
            }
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

    @Test
    void clientAllowlistUsesExistingAccount(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory)) {
            String a = "corpcompany0001";
            String b = "corpcompany0002";
            ClientCheckInterService check = data.bean(ClientCheckInterService.class);
            data.jdbc().update("update now_ct_client set check_user_yn='Y' where oid in ('client0001','client0002')");
            data.jdbc().update("""
                    insert into now_ct_client_user (oid,comp_oid,client_oid,user_oid,item_status,
                        insert_time,insert_user,update_time,update_user)
                    values ('m7ClientA',?, 'client0001','sysuseroid','ENABLED',1,'sysuseroid',1,'sysuseroid')
                    """, a);
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("m7-a", "fixture", a, CmConst.Tenant.NO_SCHEMA))
                    .run(() -> assertTrue(check.checkAndInfo(ClientCheck.Request.builder()
                            .clientOid("client0001").userOid("sysuseroid").checkUser(true).build()).isValid()));
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("m7-b", "fixture", b, CmConst.Tenant.NO_SCHEMA))
                    .run(() -> {
                        ClientCheck.Request request = ClientCheck.Request.builder()
                                .clientOid("client0002").userOid("e2eCompanyB").checkUser(true).build();
                        CmException denied = assertThrows(CmException.class, () -> check.checkAndInfo(request));
                        assertEquals(CmErrorCode.CLIENT_USER_NOT_ALLOWED.getErrorId(), denied.getErrorId());
                        data.jdbc().update("""
                                insert into now_ct_client_user (oid,comp_oid,client_oid,user_oid,item_status,
                                    insert_time,insert_user,update_time,update_user)
                                values ('m7ClientB',?, 'client0002','e2eCompanyB','ENABLED',1,'sysuseroid',1,'sysuseroid')
                                """, b);
                        assertTrue(check.checkAndInfo(request).isValid());
                    });
            assertEquals(1, data.jdbc().queryForObject(
                    "select count(*) from now_login_user_info where oid='e2eCompanyB' and comp_oid=?", Integer.class, b));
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
