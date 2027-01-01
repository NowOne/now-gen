package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "A2UI_E2E", matches = "true")
class A2uiBrowserTest {
    /**
     * 실행마다 새 메모리 H2와 임의 포트를 사용해 관리자 인증, 실제 GraphQL 소속 변경과
     * 기존 화면 회귀를 브라우저에서 검증하고 테스트 서버를 종료한다.
     */
    @Test
    void exercisesAdminPagesInIsolatedBrowser(@TempDir Path directory) throws Exception {
        Path result = Path.of("build/a2ui-coverage.json");
        Files.deleteIfExists(result);
        runServer(directory, false, false);
        runServer(directory, true, false);
        // DB 사후 검증과 재시작 후 권한 회수까지 통과한 실행만 보고서에 사용한다.
        Files.copy(directory.resolve("coverage.json"), result);
    }

    /** 기본 서버 프로필에서 일반 파일과 임시 첨부의 저장, 재조회, 취소를 별도로 검증한다. */
    @Test
    void uploadsFilesWithDefaultServerProfile(@TempDir Path directory) throws Exception {
        runServer(directory, false, true);
    }

    /** 서버와 메모리 DB를 모두 새로 시작하고 같은 저장 디렉터리의 페이지와 변경된 메뉴 권한을 검사한다. */
    private void runServer(Path directory, boolean reopened, boolean uploadsOnly) throws Exception {
        try (E2eData data = E2eData.browserWithFiles(directory)) {
            JdbcTemplate jdbc = data.jdbc();
            if (!uploadsOnly && !reopened)
                data.bean(ApprovalBrowserTestAction.class).seed();
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from now_am_resource where res_id='sync' or res_url like '/adm/sync-%'",
                            Integer.class));
            assertEquals(
                    1,
                    jdbc.queryForObject(
                            "select count(*) from now_am_resource child join now_am_resource parent"
                                    + " on child.parent_oid=parent.oid and child.client_oid=parent.client_oid"
                                    + " where child.res_url='/adm/a2ui-test' and parent.res_id='corpadmin'"
                                    + " and child.full_path=parent.full_path || '/' || child.oid",
                            Integer.class));
            assertEquals(
                    2,
                    jdbc.update(
                            "update now_flm_file_folder set owner_oid='sysuseroid' where oid in ('f_user_test','f_root_personal')"));
            if (reopened) {
                assertTrue(
                        jdbc.update("update now_am_resource set item_status='DISABLED' where res_url='/adm/share-code'")
                                > 0);
            }
            assertEquals(
                    6,
                    jdbc.queryForObject(
                            "select count(*) from now_hr_group_user where group_oid='deptoid0002' and item_status='ENABLED'",
                            Integer.class));
            assertEquals(
                    3,
                    jdbc.queryForObject(
                            "select count(*) from now_am_resource where res_url in "
                                    + "('/adm/tree','/adm/test1','/adm/select-company')",
                            Integer.class));
            List<Map<String, Object>> accounts = jdbc.queryForList("select * from now_hr_user where oid = 'testoid'");
            List<Map<String, Object>> memberships = jdbc.queryForList("select * from now_hr_group_user order by oid");
            assertEquals(1, accounts.size());
            String port = data.port();
            String secret = data.password("corpcompany0001", "sysuseroid");
            Path script = Path.of("../../ui/runtime/test/js/a2ui-e2e.cjs")
                    .toAbsolutePath()
                    .normalize();
            ProcessBuilder builder = new ProcessBuilder("node", script.toString());
            String cmsId = "cms-" + UUID.randomUUID();
            builder.environment().put("A2UI_CMS_ID", cmsId);
            builder.environment()
                    .put("A2UI_COVERAGE", directory.resolve("coverage.json").toString());
            builder.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + port);
            builder.environment().put("A2UI_TEST_PASSWORD", secret);
            builder.environment().put("A2UI_REOPEN", Boolean.toString(reopened));
            builder.environment().put("A2UI_UPLOAD_ONLY", Boolean.toString(uploadsOnly));
            builder.redirectErrorStream(true);
            Path report = Path.of(
                    uploadsOnly
                            ? "build/a2ui-upload.log"
                            : reopened ? "build/a2ui-reopened.log" : "build/a2ui-browser.log");
            Files.createDirectories(report.getParent());
            builder.redirectOutput(report.toFile());
            Process test = builder.start();
            try {
                assertTrue(test.waitFor(5, TimeUnit.MINUTES));
                assertEquals(0, test.exitValue(), () -> "브라우저 결과 확인 " + report);
                if (reopened || uploadsOnly) return;
                assertEquals(
                        "APPROVED",
                        jdbc.queryForObject(
                                "select approval_status from now_approval_request where oid='sampleApproval'",
                                String.class));
                assertEquals(
                        1,
                        jdbc.queryForObject(
                                "select count(*) from now_approval_decision where actor_oid='sysuseroid' and decision_type='APPROVED'",
                                Integer.class));
                assertEquals(1, jdbc.queryForObject("select applied from sample_document", Integer.class));
                assertCmsChanges(jdbc, cmsId);
                assertEquals(accounts, jdbc.queryForList("select * from now_hr_user where oid = 'testoid'"));
                assertEquals(memberships, jdbc.queryForList("""
                        select * from now_hr_group_user
                        where not (user_oid = 'testoid' and group_oid = 'deptoid0002') order by oid
                        """));
                assertEquals(1, jdbc.queryForObject("""
                        select count(*) from now_hr_group_user
                        where user_oid = 'testoid' and group_oid = 'deptoid0002'
                        and item_status = 'DISABLED' and other_note = 'A2UI edited'
                        """, Integer.class));
            } finally {
                test.destroyForcibly();
            }
        }
    }

    /** 이번 브라우저 실행에서 만든 데이터만 대조해 물리 삭제, 논리 삭제, 연결 해제 및 이력 보존을 구분한다. */
    private static void assertCmsChanges(JdbcTemplate jdbc, String id) {
        String contentOid = jdbc.queryForObject(
                "select oid from now_cms_cnt where cnt_title=? and item_status='DELETED'", String.class, id);
        assertEquals(List.of("SUBMIT"), jdbc.queryForList("""
                select review_type from now_cms_content_review where cnt_oid=?
                """, String.class, contentOid));
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from now_cms_cnt_media_ref
                where cnt_oid=? and field_key=? and item_status='DISABLED'
                """, Integer.class, contentOid, "cover-" + id));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from now_cms_cnt_pub_evt where cnt_oid=?", Integer.class, contentOid));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from now_cms_preview_token where cnt_oid=?", Integer.class, contentOid));
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from now_cms_board b
                join now_cms_cnt_board m on m.board_oid=b.oid
                join now_cms_cnt c on c.oid=m.cnt_oid
                join now_cms_cnt_rev r on r.oid=c.draft_rev_oid and r.cnt_oid=c.oid
                join now_cms_cnt_pub_evt e on e.cnt_oid=c.oid and e.rev_oid=r.oid
                where b.board_name=? and b.item_status='DELETED' and m.item_status='DISABLED'
                and c.item_status='DELETED' and c.live_rev_oid is null and e.pub_status='UNPUBLISHED'
                and r.version_no=2 and r.cnt_title=?
                """, Integer.class, "boardName-" + id + "-2", "수정글-" + id));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from now_cms_taxon where taxon_name=?",
                        Integer.class,
                        "taxonName-" + id + "-2"));
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from now_cms_taxon t
                join now_cms_cnt_taxon m on m.taxon_oid=t.oid
                join now_cms_cnt c on c.oid=m.cnt_oid and c.draft_rev_oid=m.rev_oid
                where t.taxon_name=? and t.item_status='ENABLED' and m.item_status='DISABLED'
                and c.cnt_title=? and c.item_status='DELETED'
                """, Integer.class, "연결-" + id, "수정분류-" + id));
        String webhookOid = jdbc.queryForObject(
                "select oid from now_cms_webhook where webhook_name=? and item_status='DELETED'",
                String.class,
                id + "-2");
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from now_cms_webhook_event where webhook_oid=?", Integer.class, webhookOid));
    }
}
