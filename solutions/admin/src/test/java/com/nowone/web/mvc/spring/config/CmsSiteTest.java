package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class CmsSiteTest {
    private final HttpClient client = HttpClient.newHttpClient();

    /** 공개·수정 리비전과 발행일을 다르게 준비해 익명 조회가 공개 시점만 따르고 중단 직후 차단되는지 확인한다. */
    @Test
    void onlyLiveRoutes(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            String root = "http://127.0.0.1:" + data.port() + "/site";
            String list = root + "/notices";
            String detail = list + "/e2e/notice";
            JdbcTemplate db = data.jdbc();
            assertTrue(get(root, 200).contains("공개 공지"));
            assertTrue(get(list, 200).contains("2025. 01. 01."));
            assertTrue(get(list, 200).contains("공지 요약"));
            assertTrue(get(list + "?page=2&size=20", 200).contains("?size=20&amp;page=1"));
            get(list + "?size=20000", 404);
            assertTrue(get(detail + "?size=20&page=2", 200).contains("?size=20&amp;page=2#entry-e2eNotice"));
            assertTrue(get(detail, 200).contains("공개 본문"));
            assertTrue(get(root + "/news", 200).contains("없습니다"));
            get(root + "/news/e2e/notice", 404);
            get(root + "/pages/e2e/notice", 404);
            get(root + "/unknown", 404);
            db.update("update now_cms_cnt_board set board_oid='other'");
            get(detail, 404);
            db.update("update now_cms_cnt_board set board_oid='notice'");
            db.update("update now_cms_board set item_status='DISABLED' where oid='notice'");
            get(detail, 404);
            get(list, 404);
            assertFalse(get(root, 200).contains("href=\"/site/notices\""));
            db.update("update now_cms_board set item_status='ENABLED'");
            db.update(
                    "insert into now_cms_route(oid,cnt_locale,cnt_path,cnt_oid,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values ('old','ko','/old','e2eNotice','N','ENABLED','sysuseroid','sysuseroid',1,1)");
            assertTrue(get(list + "/old", 200).contains("rel=\"canonical\" href=\"" + detail + "\""));
            assertFalse(get(list, 200).contains("/old"));
            db.update("update now_cms_route set item_status='DISABLED' where primary_yn='Y'");
            get(list + "/old", 404);
            get(detail, 404);
            db.update("update now_cms_route set item_status='ENABLED'");
            db.update("update now_cms_cnt set item_status='DELETED' where oid='e2eNotice'");
            get(detail, 404);
            db.update("update now_cms_cnt set item_status='ENABLED' where oid='e2eNotice'");
            get(detail, 200);
            db.update("update now_cms_cnt_pub_evt set pub_status='UNPUBLISHED'");
            get(detail, 404);
            get(list + "/old", 404);
            assertFalse(get(list, 200).contains("공개 공지"));
            db.update("update now_cms_cnt set live_rev_oid=null");
            get(detail, 404);
        }
    }

    /** 공개 설정에 사내 게시판이 있거나 글이 혼합 연결되어도 목록·상세·검색을 차단한다. */
    @Test
    void staffBoards(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            String root = "http://127.0.0.1:" + data.port() + "/site";
            String search = root + "/search?q=%EC%9A%94%EC%95%BD";
            String detail = root + "/notices/e2e/notice";
            JdbcTemplate db = data.jdbc();
            assertTrue(get(search, 200).contains("공개 공지"));
            get(detail, 200);
            db.update("update now_cms_board set board_type='STAFF_DEPT' where oid='news'");
            db.update(
                    "insert into now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values ('extra','e2eNotice','news',2,'N','ENABLED','sysuseroid','sysuseroid',1,1)");
            assertFalse(get(root, 200).contains("공개 공지"));
            assertFalse(get(root + "/notices", 200).contains("공개 공지"));
            assertTrue(get(search, 200).contains("검색 결과 0건"));
            get(root + "/news", 404);
            get(root + "/news/e2e/notice", 404);
            get(detail, 404);
            db.update("update now_cms_cnt_board set item_status='DISABLED' where board_oid='notice'");
            db.update("update now_cms_board set board_type='STAFF' where oid='news'");
            assertTrue(get(search, 200).contains("검색 결과 0건"));
            get(root + "/news/e2e/notice", 404);
        }
    }

    /** 검색과 공유 정보가 공개 버전만 따르며 중단 즉시 사라지는지 확인한다. */
    @Test
    void searchAndShare(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            String root = "http://127.0.0.1:" + data.port() + "/site";
            String search = root + "/search?q=";
            String detail = root + "/notices/e2e/notice";
            JdbcTemplate db = data.jdbc();
            assertTrue(get(root + "/search", 200).contains("검색어를 입력하세요"));
            assertTrue(get(search + "%25", 200).contains("검색 결과가 없습니다"));
            assertTrue(get(search + "%EC%9A%94%EC%95%BD", 200).contains("공개 공지"));
            assertTrue(get(detail, 200).contains("property=\"og:title\" content=\"공개 공지\""));
            assertTrue(get(detail, 200).contains("content=\"공지 요약\""));
            assertTrue(get(detail, 200).contains("href=\"" + detail + "\""));
            assertFalse(get(detail, 200).contains("og:image"));
            db.update("update now_cms_cnt set cnt_title='internal',cnt_summary='internal' where oid='e2eNotice'");
            db.update("update now_cms_cnt_rev set cnt_title='internal',seo_title='internal' where oid<>'e2eLive'");
            assertTrue(get(search + "internal", 200).contains("검색 결과 0건"));
            assertFalse(get(detail, 200).contains("internal"));
            db.update(
                    "update now_cms_cnt_rev set cnt_title='Public A',cnt_summary='A+B',seo_title='Share',seo_description='Overview',canonical_url='https://example.org/story',robots='noindex,follow' where oid='e2eLive'");
            assertTrue(get(search + "%EC%9A%94%EC%95%BD", 200).contains("검색 결과 0건"));
            assertTrue(get(search + "a%2Bb", 200).contains("검색 결과 1건"));
            assertTrue(get(search + "public", 200).contains("Public A"));
            String changed = get(detail, 200);
            for (String expected : List.of(
                    "<title>Share</title>",
                    "<h1>Public A</h1>",
                    "name=\"description\" content=\"Overview\"",
                    "property=\"og:description\" content=\"Overview\"",
                    "property=\"og:url\" content=\"https://example.org/story\"",
                    "name=\"robots\" content=\"noindex,follow\"")) assertTrue(changed.contains(expected), expected);
            db.update("update now_cms_cnt_rev set canonical_url='javascript:alert(1)' where oid='e2eLive'");
            assertFalse(get(detail, 200).contains("javascript:"));
            db.update(
                    "insert into now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values ('extra','e2eNotice','news',2,'N','ENABLED','sysuseroid','sysuseroid',1,1)");
            assertTrue(get(search + "public", 200).contains("검색 결과 1건"));
            assertTrue(get(search + "public", 200).contains("href=\"/site/notices/e2e/notice\""));
            db.update("update now_cms_cnt_rev set canonical_url=null where oid='e2eLive'");
            assertTrue(get(root + "/news/e2e/notice", 200).contains("rel=\"canonical\" href=\"" + detail + "\""));
            db.update("update now_cms_cnt_board set board_oid='other' where oid='extra'");
            assertTrue(get(search + "public", 200).contains("검색 결과 0건"));
            get(detail, 404);
            db.update("update now_cms_cnt_board set item_status='DISABLED' where oid='extra'");
            db.update("update now_cms_cnt set item_status='DELETED' where oid='e2eNotice'");
            assertTrue(get(search + "public", 200).contains("검색 결과 0건"));
            db.update("update now_cms_cnt set item_status='ENABLED' where oid='e2eNotice'");
            assertTrue(get(search + "public", 200).contains("검색 결과 1건"));
            get(detail, 200);
            db.update("update now_cms_cnt_pub_evt set pub_status='UNPUBLISHED'");
            assertTrue(get(search + "public", 200).contains("검색 결과 0건"));
            assertFalse(get(detail, 404).contains("Share"));
        }
    }

    /** 같은 경로와 식별자를 두 스키마에 둬도 외부 입력이 공개 사이트의 회사를 바꾸지 못한다. */
    @Test
    void fixedTenant(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            JdbcTemplate db = data.jdbc();
            for (String schema : new String[] {"SITE_A", "SITE_B"}) {
                db.execute("create schema " + schema);
                for (String table :
                        new String[] {"cnt", "cnt_rev", "cnt_board", "board", "route", "cnt_pub_evt", "cnt_media_ref"
                        }) {
                    db.execute("create table " + schema + ".now_cms_" + table + " as select * from public.now_cms_"
                            + table);
                }
                db.update("update " + schema + ".now_cms_cnt_rev set cnt_title=? where oid='e2eLive'", schema);
                db.update(
                        "insert into now_corp_schema(oid,comp_oid,schema_id,schema_title,sort_order,item_status,insert_user,update_user,insert_time,update_time) values (?,?,?,?,1,'ENABLED','sysuseroid','sysuseroid',1,1)",
                        schema,
                        schema.equals("SITE_A") ? "corpcompany0001" : "corpcompany0002",
                        schema,
                        schema);
            }
            String list = "http://127.0.0.1:" + data.port() + "/site/notices";
            String search = "http://127.0.0.1:" + data.port() + "/site/search?compOid=corpcompany0002&schema=SITE_B&q=";
            assertTrue(get(search + "SITE_B", 200).contains("검색 결과 0건"));
            assertTrue(get(search + "SITE_A", 200).contains("검색 결과 1건"));
            get(list + "/e2e/notice?compOid=corpcompany0002&schema=SITE_B&revision=e2eLive&media=other", 404);
            for (String path : new String[] {"", "/e2e/notice"}) {
                String body = get(list + path + "?compOid=corpcompany0002&schema=SITE_B", 200);
                assertTrue(body.contains("SITE_A"));
                assertFalse(body.contains("SITE_B"));
            }
        }
    }

    /** 공지 13건과 각 서식의 긴 글을 준비해 실제 Chrome에서 페이지 복귀와 키보드 탐색을 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void siteBrowser(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            JdbcTemplate db = data.jdbc();
            for (int i = 1; i <= 15; i++) {
                String oid = "story" + i;
                String board = i <= 12 ? "notice" : i == 13 ? "news" : i == 14 ? "faq" : null;
                db.update(
                        "insert into now_cms_cnt(oid,cnt_type,cnt_status,cnt_title,owner_user_oid,item_status,insert_user,update_user,insert_time,update_time) values (?,?,'PUBLISHED','원문','sysuseroid','ENABLED','sysuseroid','sysuseroid',1,1)",
                        oid,
                        board == null ? "PAGE" : "POST");
                db.update(
                        "insert into now_cms_cnt_rev(oid,cnt_oid,version_no,cnt_title,body_format,cnt_body,item_status,insert_user,update_user,insert_time,update_time) values (?,?,1,?,'HTML',?,'ENABLED','sysuseroid','sysuseroid',1,1)",
                        oid,
                        oid,
                        oid + "한글".repeat(80),
                        """
                    <script>window.ran=1</script><a href="javascript:alert(1)">금지</a>
                    <a href="https://example.org">참조</a><img onerror="alert(1)" width="4000" src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a2ssAAAAASUVORK5CYII=">
                    <table><tr>""" + "<td>긴셀</td>".repeat(30) + "</tr></table>");
                db.update("update now_cms_cnt set live_rev_oid=? where oid=?", oid, oid);
                db.update(
                        "insert into now_cms_route(oid,cnt_locale,cnt_path,cnt_oid,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values (?,'ko',?,?,'Y','ENABLED','sysuseroid','sysuseroid',1,1)",
                        oid,
                        "/" + oid,
                        oid);
                if (board != null)
                    db.update(
                            "insert into now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values (?,?,?,1,'Y','ENABLED','sysuseroid','sysuseroid',1,1)",
                            oid,
                            oid,
                            board);
            }
            browser(data, directory, "cms-site");
        }
    }

    /** 편집 중인 긴 한글 제목과 표를 공개본과 비교하고 신규 페이지도 발행·저장 없이 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void previewEditor(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            JdbcTemplate db = data.jdbc();
            String title = "한글 제목".repeat(30);
            String body = "<p>비교 본문</p><table><tr><td>표 내용</td></tr></table>";
            db.update("update now_cms_cnt_rev set cnt_title=?,cnt_body=? where oid='e2eLive'", title, body);
            browser(data, directory, "cms-preview");
            assertEquals(2, db.queryForObject("select count(*) from now_cms_cnt", Integer.class));
            assertEquals(4, db.queryForObject("select count(*) from now_cms_cnt_rev", Integer.class));
            assertEquals(
                    "e2eLive",
                    db.queryForObject("select live_rev_oid from now_cms_cnt where oid='e2eNotice'", String.class));
            assertEquals(1, db.queryForObject("select count(*) from now_cms_cnt_pub_evt", Integer.class));
        }
    }

    /** 기본 게시판에 키보드로 글을 작성하고 실제 공개 경로와 편집 복귀를 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void writePost(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            data.jdbc().update("update now_cms_board set default_yn='Y' where oid='notice'");
            browser(data, directory, "cms-writing");
            assertEquals(3, data.jdbc().queryForObject("select count(*) from now_cms_cnt", Integer.class));
        }
    }

    /** 큰 이미지와 PDF의 자동 저장·복원, 미리보기, 새 리비전 발행과 중단을 실제 파일로 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void mediaPost(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            data.jdbc().update("update now_cms_board set default_yn='Y' where oid='notice'");
            browser(data, directory, "cms-media");
            assertEquals(
                    4,
                    data.jdbc()
                            .queryForObject("select count(*) from now_flm_attach where biz_type='CMS'", Integer.class));
        }
    }

    /** 두 발행본의 이미지와 파일을 비교하고 버전 복원, 휴지통과 접근 회수를 검증한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void recovery(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            data.jdbc().update("update now_cms_board set default_yn='Y' where oid='notice'");
            JdbcTemplate db = data.jdbc();
            db.update(
                    "update now_cms_cnt set item_status='DELETED',live_rev_oid=null where oid in ('e2eNotice','e2eReview')");
            db.update("update now_cms_route set item_status='DISABLED' where cnt_oid='e2eNotice'");
            db.update("update now_cms_cnt_rev set og_image_media_oid='missing' where oid='e2ePending'");
            browser(data, directory, "cms-recovery");
            // 다른 글에서 실제로 공유 중인 대표 이미지도 사내 게시판에 혼합 연결되면 즉시 회수한다.
            String file = "http://127.0.0.1:" + data.port() + "/site/notices/" + db.queryForObject("""
                    select c.oid || '?revision=' || v.oid || '&media=' || v.og_image_media_oid
                    from now_cms_cnt c join now_cms_cnt_rev v on v.oid=c.live_rev_oid
                    where v.cnt_title='공유 자료'
                    """, String.class);
            get(file, 200);
            db.update("update now_cms_board set board_type='STAFF' where oid='news'");
            db.update("""
                    insert into now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,
                        insert_user,update_user,insert_time,update_time)
                    select 'extra',c.oid,'news',2,'N','ENABLED','sysuseroid','sysuseroid',1,1
                    from now_cms_cnt c join now_cms_cnt_rev v on v.oid=c.live_rev_oid
                    where v.cnt_title='공유 자료'
                    """);
            get(file, 404);
            get(file + "&variant=thumb", 404);
            assertEquals(
                    2,
                    db.queryForObject(
                            "select count(*) from now_cms_cnt where oid in ('e2eNotice','e2eReview') and item_status='DELETED'",
                            Integer.class));
        }
    }

    /** 방문 메뉴를 공개하고 숨긴 뒤 게시 중단과 메뉴 숨김의 접근 차이를 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void navigation(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            JdbcTemplate db = data.jdbc();
            db.update(
                    "update now_cms_cnt set cnt_type='PAGE',cnt_status='PUBLISHED',live_rev_oid='e2ePending' where oid='e2eReview'");
            db.update("update now_cms_cnt_rev set cnt_title='회사 소개' where oid='e2ePending'");
            db.update(
                    "insert into now_cms_route(oid,cnt_locale,cnt_path,cnt_oid,primary_yn,item_status,insert_user,update_user,insert_time,update_time) values ('intro','ko','/intro','e2eReview','Y','ENABLED','sysuseroid','sysuseroid',1,1)");
            db.update(
                    "insert into now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,published_time,sched_key,item_status,insert_user,update_user,insert_time,update_time) values ('intro','e2eReview','e2ePending','PUBLISHED',1735689600000,'intro','ENABLED','sysuseroid','sysuseroid',1,1)");
            browser(data, directory, "cms-navigation");
        }
    }

    static void browser(E2eData data, Path directory, String name) throws Exception {
        ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/" + name + ".cjs");
        runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
        if (name.equals("cms-staff-board")
                || name.equals("cms-recovery")
                || name.equals("cms-navigation")
                || name.equals("cms-preview")
                || name.equals("cms-writing")
                || name.equals("cms-media")) {
            Fixture fixture = new Fixture(data);
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
        }
        Path log = directory.resolve("browser.log");
        Process browser =
                runner.redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(browser.waitFor(65, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
            assertEquals(0, browser.exitValue(), Files.readString(log));
        } finally {
            if (browser.isAlive()) browser.destroyForcibly();
        }
    }

    private String get(String url, int status) throws Exception {
        HttpResponse<String> result = client.send(
                HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, result.statusCode(), url);
        assertFalse(result.body().contains("초안"));
        assertFalse(result.body().contains("작업 중 공지"));
        if (status == 404)
            assertFalse(result.body().contains("공개 공지") || result.body().contains("공개 본문"));
        return result.body();
    }
}
