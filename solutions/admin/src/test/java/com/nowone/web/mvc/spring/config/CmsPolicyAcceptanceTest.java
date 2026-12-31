package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "NOW_CMS_ACCEPTANCE", matches = "true")
class CmsPolicyAcceptanceTest {
    /** 같은 주소에 서로 다른 사진과 PDF를 게시해 세 세션의 화면·검색·파일이 모두 실제 공개본만 따르는지 비교한다. */
    @Test
    void comparePublicChannels(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            JdbcTemplate db = data.jdbc();
            db.update("update now_cms_board set default_yn='Y' where oid='notice'");
            db.update("""
                    insert into now_hr_user (oid,user_id,user_status,user_division,dept_oid,email_vf_yn,user_name,phone_vf_yn,user_locale,item_status,insert_user,insert_time,update_user,update_time)
                    select 'e2eCompanyB','companyb','ACTIVE','STAFF',dept_oid,'N','회사 B 관리자','N','ko','ENABLED',insert_user,insert_time,update_user,update_time
                    from now_hr_user where oid='testoid'
                    """);
            db.update("""
                    insert into now_am_role_subject (oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,insert_user,insert_time,update_user,update_time)
                    select 'policyB',role_oid,subject_type,'e2eCompanyB','회사 B',start_time,end_time,insert_user,insert_time,update_user,update_time
                    from now_am_role_subject where oid='e2eAdmin'
                    """);
            Fixture fixture = new Fixture(data);
            Path evidence = Files.createDirectories(
                    Path.of("../../build/accept13/policy").toAbsolutePath().normalize());
            ProcessBuilder runner =
                    new ProcessBuilder("node", "../../tools/verification/test/accept-recovery.cjs", "policy");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            runner.environment()
                    .put(
                            "OTHER_LOGIN",
                            fixture.account(Fixture.Account.OTHER_COMPANY).login());
            runner.environment().put("OTHER_PASSWORD", fixture.password(Fixture.Account.OTHER_COMPANY));
            runner.environment().put("EVIDENCE_DIR", evidence.toString());
            runner.environment().put("FIXTURE_DIR", directory.toString());
            Path log = evidence.resolve("policy.log");
            Process browser = runner.redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(3);
                for (String step : List.of("private", "edit", "review", "reserve", "withdraw", "restore")) {
                    while (!Files.exists(directory.resolve(step)) && browser.isAlive() && System.nanoTime() < deadline)
                        Thread.sleep(50);
                    assertTrue(Files.exists(directory.resolve(step)), step + Files.readString(log));
                    prepare(db, step);
                    Files.createFile(directory.resolve(step + ".ready"));
                }
                assertTrue(browser.waitFor(90, TimeUnit.SECONDS));
                assertEquals(0, browser.exitValue(), Files.readString(log));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
        }
    }

    // 실제 게시한 두 버전의 저장 상태만 재배치한다. 전이 자체는 워커 통합 시험에서 서비스로 검증한다.
    private void prepare(JdbcTemplate db, String step) {
        String id = db.queryForObject("select cnt_oid from now_cms_cnt_rev where cnt_title='기록 2'", String.class);
        String first =
                db.queryForObject("select oid from now_cms_cnt_rev where cnt_oid=? and version_no=1", String.class, id);
        String second =
                db.queryForObject("select oid from now_cms_cnt_rev where cnt_oid=? and version_no=2", String.class, id);
        switch (step) {
            case "private" -> db.update("update now_cms_cnt set cnt_status='DRAFT',live_rev_oid=null where oid=?", id);
            case "edit" -> db.update("update now_cms_cnt set live_rev_oid=? where oid=?", first, id);
            case "review" -> db.update("update now_cms_cnt set cnt_status='REVIEW' where oid=?", id);
            case "reserve" -> db.update("""
                    insert into now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,scheduled_time,sched_key,item_status,insert_user,update_user,insert_time,update_time)
                    values ('policyFuture',?,?,'SCHEDULED',?,'future13','ENABLED','sysuseroid','sysuseroid',1,1)
                    """, id, second, System.currentTimeMillis() + 600000);
            case "withdraw" -> {
                db.update("delete from now_cms_cnt_pub_evt where oid='policyFuture'");
                db.update("update now_cms_cnt set cnt_status='PUBLISHED',live_rev_oid=? where oid=?", second, id);
                db.update("update now_cms_board set item_status='DISABLED' where oid='notice'");
            }
            case "restore" -> db.update("update now_cms_board set item_status='ENABLED' where oid='notice'");
            default -> throw new IllegalArgumentException(step);
        }
    }
}
