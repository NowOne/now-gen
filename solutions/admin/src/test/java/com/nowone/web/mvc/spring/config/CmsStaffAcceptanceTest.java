package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class CmsStaffAcceptanceTest {
    /** 사내 두 부서와 기존 공개 공지만 준비하고 관리자와 일반 직원이 서로 다른 브라우저 세션에서 화면으로만 게시판을 설정하고 대화하는지 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void boardsAndConversations(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            Fixture fixture = new Fixture(data);
            JdbcTemplate db = data.jdbc();
            db.update("update now_hr_group set group_name='개발팀' where oid='deptoid0003'");
            db.update("update now_hr_group set group_name='영업팀' where oid='deptoid0004'");
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/accept-staff.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            for (String account : List.of("AUTHOR", "PEER", "SALES")) {
                String dept = account.equals("SALES") ? "deptoid0004" : "deptoid0003";
                String name = switch (account) {
                    case "AUTHOR" -> "개발팀 가";
                    case "PEER" -> "개발팀 나";
                    default -> "영업팀 다";
                };
                Fixture.User user =
                        fixture.user().department(dept).role("SSO_USER").build();
                db.update("update now_hr_user set user_division='EMPLOYEE',user_name=? where oid=?", name, user.oid());
                runner.environment().put(account, user.login());
                runner.environment().put(account + "_PASSWORD", data.password(user.company(), user.oid()));
            }
            Path log = directory.resolve("staff-acceptance.log");
            Process browser = runner.redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                assertTrue(browser.waitFor(180, TimeUnit.SECONDS), "직원 게시판 인수 시험 시간 초과");
                assertEquals(0, browser.exitValue(), Files.readString(log));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
        }
    }
}
