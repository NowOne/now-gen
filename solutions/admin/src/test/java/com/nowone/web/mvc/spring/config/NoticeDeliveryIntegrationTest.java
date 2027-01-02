package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

class NoticeDeliveryIntegrationTest {
    private static final String COMPANY = "corpcompany0001";

    private static void inCompany(Runnable work) {
        ScopedValue.where(
                        CmScopedHelper.CTX,
                        new CmRequestContext("notice", "session", COMPANY, CmConst.Tenant.NO_SCHEMA))
                .run(work);
    }

    /** 실제 회사 스키마의 HR 행은 회사 OID 필드가 비어 있어도 현재 문맥에서만 조회할 수 있다. */
    @Test
    void usesTenantScopedHrAndRechecksStatus(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.notices(directory)) {
            NoticeAudience audience = data.bean(NoticeAudience.class);
            NoticeCenter center = data.bean(NoticeCenter.class);
            inCompany(() -> {
                assertTrue(audience.eligible(COMPANY, "sysuseroid", "event"));
                assertFalse(audience.eligible("corpcompany0002", "sysuseroid", "event"));
                assertTrue(audience.resolve(COMPANY, List.of(), List.of(), true).contains("sysuseroid"));
                Set<String> users = audience.resolve(COMPANY, List.of("e2eMember4"), List.of("e2eTeam"), false);
                assertEquals(Set.of("e2eMember4"), users);
                assertEquals(users, audience.resolve(COMPANY, List.of(), List.of("e2eTeam"), false));
                long due = System.currentTimeMillis() + 60000;
                center.enqueue(
                        new NoticeCenter.Message(COMPANY, "event", NoticeCenter.Level.NORMAL, "예약", "", due), users);
                data.jdbc().update("update now_hr_user set user_status='OUT' where oid='e2eMember4'");
                assertEquals(0, center.deliverDue(COMPANY, due, 10));
                assertEquals(
                        "INELIGIBLE",
                        data.jdbc()
                                .queryForObject(
                                        "select state from now_notice_outbox where event_id='event'", String.class));
                assertTrue(center.inbox(COMPANY, "e2eMember4", 10).isEmpty());
            });
        }
    }

    /** 실제 브라우저에서 스트림 연결 뒤 커밋하고 새 연결로 같은 알림이 한 번만 표시되는지 검증한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_NOTICE_BROWSER", matches = "true")
    void receivesAndReconnects(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.notices(directory)) {
            Fixture fixture = new Fixture(data);
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/notices.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            runner.redirectError(ProcessBuilder.Redirect.INHERIT);
            Process browser = runner.start();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                var ready = executor.submit(() -> browser.inputReader().readLine());
                browser.onExit().orTimeout(90, TimeUnit.SECONDS).exceptionally(failure -> browser.destroyForcibly());
                assertEquals("READY", ready.get(45, TimeUnit.SECONDS));
                inCompany(() -> data.bean(NoticeCenter.class)
                        .enqueue(
                                new NoticeCenter.Message(
                                                COMPANY, "live", NoticeCenter.Level.NORMAL, "실시간 알림 시험", "본문", 0)
                                        .requiringConfirmation(System.currentTimeMillis() + 120000),
                                List.of("sysuseroid")));
                assertTrue(browser.waitFor(60, TimeUnit.SECONDS));
                assertEquals(0, browser.exitValue());
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
        }
    }

    /** 관리자 앱의 넓은 엔티티 스캔에도 알림을 선택하지 않은 설치는 알림 테이블을 요구하지 않는다. */
    @Test
    void disabledProfileDoesNotMapNoticeTables(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory)) {
            assertEquals(
                    0,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from information_schema.tables where table_name like 'NOW_NOTICE_%'",
                                    Integer.class));
        }
    }
}
