package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

/** 실제 관리자 앱 서비스가 커밋한 결과를 별도 JDBC 조회로 확인한다. */
class CmsEditorialIntegrationTest {
    private static final String COMPANY = "corpcompany0001";
    private static final String AUTHOR = "sysuseroid";
    private static final String TAXON = "editorTaxon";

    /** 개별 저장을 구분하도록 상세 제약에서만 실패시킨다. 완료한 단계와 다른 게시물은 보존되어야 한다. */
    @Test
    void rollsBackOnlyInsideTheChosenBoundary(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.DRAFT)) {
            JdbcTemplate db = data.jdbc();
            db.update(
                    "insert into now_cms_taxon (oid,taxon_type,taxon_name,item_status) values (?, 'CATEGORY','분류','ENABLED')",
                    TAXON);
            db.update(
                    "insert into now_cms_board (oid,board_name,item_status,default_yn) values ('editorBoard','게시판','ENABLED','N')");
            // 업무 검증을 모두 통과한 뒤 상세 INSERT 또는 UPDATE에서만 실패한다.
            db.execute("alter table now_cms_cnt_taxon add constraint TEST_TAXON_REJECT check (sort_order <> 13)");
            db.execute(
                    "alter table now_cms_cnt_board add constraint TEST_BOARD_REJECT check (board_oid <> 'editorBoard')");
            ScopedValue.where(
                            CmScopedHelper.CTX,
                            new CmRequestContext("cms", "session", COMPANY, CmConst.Tenant.NO_SCHEMA))
                    .run(() -> verifyBoundaries(data, db));
        }
    }

    private static void verifyBoundaries(E2eData data, JdbcTemplate db) {
        CmsContentTaxonService links = data.bean(CmsContentTaxonService.class);
        CmsContentBoardService boards = data.bean(CmsContentBoardService.class);
        EditorialState original = snapshot(db);
        rejected("TEST_TAXON_REJECT", () -> links.addWithContent(post("전체"), TAXON, 13L));
        assertEquals(original, snapshot(db), "분류 연결 실패 시 원본과 리비전도 취소");
        rejected("TEST_BOARD_REJECT", () -> boards.createPost(post("맞춤"), "editorBoard", "Y", AUTHOR));
        assertEquals(original, snapshot(db), "게시판 연결 실패 시 작성과 즉시 발행도 취소");

        CmsContent.DTO saved = data.bean(CmsContentService.class).add(post("단계"));
        String oid = saved.getOid();
        String rev = saved.getDraftRevOid();
        assertEquals(
                1,
                db.queryForObject(
                        "select count(*) from now_cms_cnt_rev where cnt_oid=? and oid=?", Integer.class, oid, rev));
        EditorialState firstStep = snapshot(db);
        rejected("TEST_TAXON_REJECT", () -> links.connect(oid, rev, TAXON, 13L));
        assertEquals(firstStep, snapshot(db), "단계 저장의 확정된 원본 보존");

        links.connect(oid, rev, TAXON, 2L);
        assertEquals(1, db.queryForObject("select count(*) from now_cms_cnt where cnt_title='단계'", Integer.class));
        assertEquals(1, db.queryForObject("select count(*) from now_cms_cnt_rev where cnt_oid=?", Integer.class, oid));
        assertEquals(
                2L, db.queryForObject("select sort_order from now_cms_cnt_taxon where cnt_oid=?", Long.class, oid));
        EditorialState connected = snapshot(db);
        rejected("TEST_TAXON_REJECT", () -> links.reorder(oid, rev, TAXON, 13L));
        assertEquals(connected, snapshot(db), "독립 수정의 이전 정렬과 다른 데이터 보존");
    }

    private static CmsContent.DTO post(String title) {
        return CmsContent.Input.builder()
                .compOid(COMPANY)
                .ownerUserOid(AUTHOR)
                .cntTitle(title)
                .cntType("POST")
                .cntBody("본문")
                .build()
                .toDTO();
    }

    private static void rejected(String constraint, Executable work) {
        Throwable failure = assertThrows(RuntimeException.class, work);
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException && cause.getMessage().contains(constraint)) return;
        }
        fail("지정한 상세 제약에 도달하지 못함 " + constraint, failure);
    }

    private record EditorialState(
            List<Map<String, Object>> contents,
            List<Map<String, Object>> revisions,
            List<Map<String, Object>> taxons,
            List<Map<String, Object>> boards,
            List<Map<String, Object>> reviews,
            List<Map<String, Object>> publications) {}

    private static EditorialState snapshot(JdbcTemplate db) {
        return new EditorialState(
                db.queryForList(
                        "select oid,cnt_title,cnt_status,draft_rev_oid,live_rev_oid from now_cms_cnt order by oid"),
                db.queryForList(
                        "select oid,cnt_oid,version_no,cnt_title,cast(cnt_body as varchar) as body from now_cms_cnt_rev order by oid"),
                db.queryForList(
                        "select oid,cnt_oid,rev_oid,taxon_oid,sort_order,item_status from now_cms_cnt_taxon order by oid"),
                db.queryForList("select oid,cnt_oid,board_oid,item_status from now_cms_cnt_board order by oid"),
                db.queryForList("select oid from now_cms_content_review order by oid"),
                db.queryForList("select oid from now_cms_cnt_pub_evt order by oid"));
    }

    /** 편집자의 수동 저장 후 자동 저장을 복원해도 기존 초안과 공개 리비전은 그대로여야 한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_DRAFT_BROWSER", matches = "true")
    void restoresManualAndAutomaticDraft(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsDrafts(directory)) {
            EditorialState original = snapshot(data.jdbc());
            Fixture fixture = new Fixture(data);
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/cms-editor-drafts.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            Path log = directory.resolve("browser.log");
            runner.redirectErrorStream(true).redirectOutput(log.toFile());
            Process browser = runner.start();
            try {
                assertTrue(browser.waitFor(55, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
                assertEquals(0, browser.exitValue(), Files.readString(log));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
            assertEquals(original, snapshot(data.jdbc()), "임시 저장과 복원은 업무 초안과 공개본을 변경하지 않는다");
        }
    }
}
