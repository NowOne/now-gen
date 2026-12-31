package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cms.service.CmsContentService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "NOW_CMS_PUBLICATION_BROWSER", matches = "true")
class CmsPublicationBrowserTest {

    /** 공개본이 있는 글과 본인이 쓴 공식 문서를 구분해 예약 취소와 게시 중단, 타인 승인 후 공개 대기를 확인한다. */
    @Test
    void managesPublications(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsPublication(directory)) {
            JdbcTemplate db = data.jdbc();
            db.update("update now_cms_cnt set cnt_status='DRAFT', cnt_type='PAGE' where oid='e2eReview'");
            runBrowser(data, directory, true);
            assertEquals(
                    List.of("SUBMIT", "APPROVE"),
                    db.queryForList(
                            "select review_type from now_cms_content_review where cnt_oid='e2eReview' order by insert_time",
                            String.class));
            assertEquals(
                    "e2eDraft",
                    db.queryForObject("select draft_rev_oid from now_cms_cnt where oid='e2eNotice'", String.class));
            assertEquals(
                    OffsetDateTime.parse("2099-01-01T10:30:00+09:00")
                            .toInstant()
                            .toEpochMilli(),
                    db.queryForObject(
                            "select scheduled_time from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and pub_status='CANCELED'",
                            Long.class));
            ScopedValue.where(
                            CmScopedHelper.CTX,
                            new CmRequestContext("cms", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA))
                    .run(() -> {
                        CmsContentService contents = data.bean(CmsContentService.class);
                        assertNull(contents.getLiveContent("e2eNotice"), "중단한 글");
                        assertNull(contents.getLiveContent("e2eReview"), "승인했으나 예약 시각 전인 문서");
                    });
            // 앞서 UI에서 승인한 예약의 시각만 앞당겨 실제 스케줄러 등록과 DB 반영을 확인한다.
            assertEquals(
                    1,
                    db.update(
                            "update now_cms_cnt_pub_evt set scheduled_time=? where cnt_oid='e2eReview' and pub_status='APPROVED'",
                            System.currentTimeMillis() - 1));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
            while (System.nanoTime() < deadline && !published(db)) {
                Thread.sleep(100);
            }
            assertTrue(published(db), "실제 워커가 승인된 예약 버전을 발행해야 한다");
        }
    }

    private static boolean published(JdbcTemplate db) {
        return Integer.valueOf(1).equals(db.queryForObject("""
                    select count(*) from now_cms_cnt_pub_evt e join now_cms_cnt c on e.cnt_oid=c.oid
                    where e.cnt_oid='e2eReview' and e.pub_status='PUBLISHED' and e.rev_oid=c.live_rev_oid
                    """, Integer.class));
    }

    /** 워커 기본값이 비활성인 설치에서는 예약 불가 안내를 표시하고 직접 요청으로도 이벤트를 저장하지 않는다. */
    @Test
    void schedulingDisabled(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.BROWSER)) {
            runBrowser(data, directory, false);
            assertEquals(0, data.jdbc().queryForObject("select count(*) from now_cms_cnt_pub_evt", Integer.class));
        }
    }

    private static void runBrowser(E2eData data, Path directory, boolean enabled) throws Exception {
        data.jdbc().update("update now_cms_cnt set cnt_status='DRAFT' where oid='e2eNotice'");
        Fixture fixture = new Fixture(data);
        ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/cms-publication.cjs");
        runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
        runner.environment()
                .put("A2UI_TEST_LOGIN", fixture.account(Fixture.Account.ADMIN).login());
        runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
        if (enabled) {
            Fixture.User reviewer = fixture.user().role("SYS_ADMIN").build();
            runner.environment().put("A2UI_REVIEWER", reviewer.login());
            runner.environment().put("A2UI_REVIEWER_PASSWORD", data.password(reviewer.company(), reviewer.oid()));
        }
        Path log = directory.resolve("browser.log");
        runner.redirectErrorStream(true).redirectOutput(log.toFile());
        Process browser = runner.start();
        try {
            assertTrue(browser.waitFor(75, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
            assertEquals(0, browser.exitValue(), Files.readString(log));
        } finally {
            if (browser.isAlive()) browser.destroyForcibly();
        }
    }
}
