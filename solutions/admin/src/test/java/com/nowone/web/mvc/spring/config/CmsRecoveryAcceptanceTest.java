package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "NOW_CMS_ACCEPTANCE", matches = "true")
class CmsRecoveryAcceptanceTest {
    private static final Path EVIDENCE =
            Path.of("../../build/accept11/recovery").toAbsolutePath().normalize();

    /** 공개 주소가 같은 두 버전으로 중단·휴지통·복원 후 접근 회수와 명시적 재게시를 검증한다. */
    @Test
    void recovery(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            data.jdbc().update("update now_cms_board set default_yn='Y' where oid='notice'");
            browser(data, directory, "recovery");
            assertEquals(
                    List.of("기록 1", "기록 2", "기록 1"),
                    data.jdbc()
                            .queryForList(
                                    "select cnt_title from now_cms_cnt_rev where cnt_title like '기록 %' order by version_no",
                                    String.class));
        }
    }

    /** 동일 시각 취소·재예약 후 첫 게시만 시험 DB 제약으로 실패시켜 재시도 횟수와 실제 공개 시각을 비교한다. */
    @Test
    void schedule(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsPublicationSite(directory)) {
            JdbcTemplate db = data.jdbc();
            db.execute("alter table now_cms_cnt add constraint delayed_release check (live_rev_oid <> 'e2eDraft')");
            browser(data, directory, "schedule");
            long due = Long.parseLong(Files.readString(directory.resolve("due")));
            long failed = Long.parseLong(Files.readString(directory.resolve("failed")));
            long retry = Long.parseLong(Files.readString(directory.resolve("retry")));
            long canceled = db.queryForObject(
                    "select update_time from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and scheduled_time=? and pub_status='CANCELED' and published_time is null",
                    Long.class,
                    due);
            long published = db.queryForObject(
                    "select published_time from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and scheduled_time=? and pub_status='PUBLISHED' and retry_count=1 and rev_oid='e2eDraft'",
                    Long.class,
                    due);
            assertTrue(canceled < due && due <= failed && failed <= retry && retry <= published);
            assertEquals(
                    2,
                    db.queryForObject(
                            "select count(*) from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and rev_oid='e2eDraft'",
                            Integer.class));
            Files.writeString(
                    EVIDENCE.resolve("schedule.txt"),
                    "예약 " + Instant.ofEpochMilli(due) + "\n취소 " + Instant.ofEpochMilli(canceled) + "\n실패 "
                            + Instant.ofEpochMilli(failed) + "\n재시도 요청 " + Instant.ofEpochMilli(retry) + "\n발행 "
                            + Instant.ofEpochMilli(published) + "\n취소 1건, 재시도 1회, 발행 1건\n");
        }
    }

    private void browser(E2eData data, Path directory, String scenario) throws Exception {
        Files.createDirectories(EVIDENCE);
        Fixture fixture = new Fixture(data);
        ProcessBuilder runner =
                new ProcessBuilder("node", "../../tools/verification/test/accept-recovery.cjs", scenario);
        runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
        runner.environment()
                .put("A2UI_TEST_LOGIN", fixture.account(Fixture.Account.ADMIN).login());
        runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
        runner.environment().put("EVIDENCE_DIR", EVIDENCE.toString());
        runner.environment().put("FIXTURE_DIR", directory.toString());
        Path log = directory.resolve("browser.log");
        Process browser =
                runner.redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            if (scenario.equals("schedule")) {
                JdbcTemplate db = data.jdbc();
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
                while (System.nanoTime() < deadline && !browser.waitFor(250, TimeUnit.MILLISECONDS)) {
                    List<Long> failures = db.queryForList(
                            "select failed_time from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and pub_status='FAILED' and rev_oid='e2eDraft' and retry_count=0",
                            Long.class);
                    if (!failures.isEmpty()) {
                        assertEquals(1, failures.size());
                        assertEquals(
                                "e2eLive",
                                db.queryForObject(
                                        "select live_rev_oid from now_cms_cnt where oid='e2eNotice'", String.class));
                        db.execute("alter table now_cms_cnt drop constraint delayed_release");
                        Files.writeString(
                                directory.resolve("failed"), failures.getFirst().toString());
                        break;
                    }
                }
            }
            assertTrue(browser.waitFor(85, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
            assertEquals(0, browser.exitValue(), Files.readString(log));
        } finally {
            if (browser.isAlive()) browser.destroyForcibly();
        }
    }
}
