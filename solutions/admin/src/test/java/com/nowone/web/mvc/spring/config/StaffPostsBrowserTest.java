package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class StaffPostsBrowserTest {
    /** 관리자와 다른 일반 직원 세 명으로 허용된 게시판의 편집과 읽기, 타 부서 접근 차단을 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void staffPosts(@TempDir Path directory) throws Exception {
        run(directory, "staff-posts");
    }

    /** 같은 부서 두 직원이 PC와 모바일에서 대화를 주고받고 글·댓글 권한 네 조합을 바꿔 화면과 직접 요청이 일치하는지 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void staffComments(@TempDir Path directory) throws Exception {
        run(directory, "staff-comments");
    }

    /** 로그인한 원작성자가 글과 답글을 연 상태에서 소속, 재직 또는 게시판이 바뀌면 기존 주소와 수정 권한도 바로 회수되어야 한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void revocation(@TempDir Path directory) throws Exception {
        run(directory, "staff-revocation");
    }

    static void run(Path directory, String script) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            JdbcTemplate db = data.jdbc();
            Fixture fixture = new Fixture(data);
            db.update("""
            insert into now_cms_board(oid,board_type,board_name,dept_oid,write_yn,comment_yn,sort_order,node_depth,full_path,item_status,insert_user,update_user,insert_time,update_time)
            select id,kind,title,department,w,'Y',0,0,'/'||id,'ENABLED','sysuseroid','sysuseroid',1,1
            from (values ('team','STAFF_DEPT','개발 소식','deptoid0003','Y'),('allstaff','STAFF','자유게시판',null,'Y'),('readonly','STAFF','소식지',null,'N')) b(id,kind,title,department,w)
            """);
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/" + script + ".cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            String author = null;
            for (String name : java.util.List.of("AUTHOR", "PEER", "OTHER")) {
                String dept = "OTHER".equals(name) ? "deptoid0004" : "deptoid0003";
                Fixture.User user =
                        fixture.user().department(dept).role("SSO_USER").build();
                db.update("update now_hr_user set user_division='EMPLOYEE',user_name=? where oid=?", name, user.oid());
                if ("AUTHOR".equals(name)) author = user.oid();
                runner.environment().put(name, user.login());
                runner.environment().put(name + "_PASSWORD", data.password(user.company(), user.oid()));
            }
            Path log = directory.resolve("staff.log");
            runner.environment().put("FIXTURE_DIR", directory.toString());
            Process process = runner.redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(115);
                while (!process.waitFor(150, TimeUnit.MILLISECONDS) && System.nanoTime() < limit) {
                    Path command = directory.resolve("change");
                    if (Files.isRegularFile(command)) {
                        String change = Files.readString(command);
                        if (change.equals("leave") || change.equals("return"))
                            db.update(
                                    "update now_hr_group_user set item_status=? where user_oid=(select oid from now_hr_user where user_name='AUTHOR') and group_oid='deptoid0003'",
                                    change.equals("leave") ? "DISABLED" : "ENABLED");
                        else if (change.matches("rights-[YN][YN]"))
                            assertEquals(
                                    1,
                                    db.update(
                                            "update now_cms_board set write_yn=?, comment_yn=? where oid='team'",
                                            change.substring(7, 8),
                                            change.substring(8)));
                        else simulate(db, author, change);
                        Files.delete(command);
                    }
                }
                assertFalse(process.isAlive(), "직원 시험 시간 초과");
                assertEquals(0, process.exitValue(), Files.readString(log));
            } finally {
                if (process.isAlive()) process.destroyForcibly();
            }
        }
    }

    private static void simulate(JdbcTemplate db, String author, String change) {
        switch (change) {
            case "transfer" -> {
                assertEquals(1, db.update("update now_hr_user set dept_oid='deptoid0004' where oid=?", author));
                assertEquals(1, db.update("""
                        update now_hr_group_user set org_yn='N',item_status='DISABLED'
                        where user_oid=? and group_oid='deptoid0003'
                        """, author));
                assertEquals(1, db.update("""
                        insert into now_hr_group_user
                          (oid,group_oid,user_oid,job_oid,org_yn,sort_order,join_time,start_time,end_time,
                           item_status,insert_user,insert_time,update_user,update_time)
                        select 'otherDept13','deptoid0004',user_oid,job_oid,'Y',0,join_time,start_time,end_time,
                               'ENABLED',insert_user,insert_time,update_user,update_time
                        from now_hr_group_user where user_oid=? and group_oid='deptoid0003'
                        """, author));
            }
            case "expire", "renew" ->
                assertEquals(
                        1,
                        db.update(
                                """
                    update now_hr_group_user set end_time=? where user_oid=? and group_oid='deptoid0003' and org_yn='N'
                    """,
                                change.equals("expire") ? System.currentTimeMillis() - 1000 : 4102441199000L,
                                author));
            case "retire", "reinstate" ->
                assertEquals(
                        1,
                        db.update(
                                "update now_hr_user set user_status=? where oid=?",
                                change.equals("retire") ? "OUT" : "ACTIVE",
                                author));
            case "revoke", "grant" ->
                assertEquals(
                        1,
                        db.update(
                                "update now_cms_board set item_status=? where oid='team'",
                                change.equals("revoke") ? "DISABLED" : "ENABLED"));
            case "mix" -> {
                // 정상 API로는 만들 수 없는 과거 혼합 자료를 격리된 시험 DB에서만 준비한다.
                assertEquals(1, db.queryForObject("""
                        select count(*) from now_cms_cnt_board where item_status='ENABLED'
                        and cnt_oid in (select cnt_oid from now_cms_cnt_board where board_oid='team')
                        """, Integer.class));
                assertEquals(1, db.update("""
                        insert into now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,
                            insert_user,update_user,insert_time,update_time)
                        select 'mixedLink13',cnt_oid,'notice',2,'N','ENABLED',insert_user,update_user,insert_time,update_time
                        from now_cms_cnt_board where board_oid='team' and item_status='ENABLED'
                        """));
            }
            default -> throw new IllegalArgumentException("알 수 없는 시험 상태");
        }
    }
}
