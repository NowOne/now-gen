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
            for (String name : java.util.List.of("AUTHOR", "PEER", "OTHER")) {
                String dept = "OTHER".equals(name) ? "deptoid0004" : "deptoid0003";
                Fixture.User user =
                        fixture.user().department(dept).role("SSO_USER").build();
                db.update("update now_hr_user set user_division='EMPLOYEE',user_name=? where oid=?", name, user.oid());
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
                        else throw new IllegalArgumentException("알 수 없는 시험 상태");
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
}
