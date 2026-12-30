package com.nowone.web.mvc.spring.config;

import static com.nowone.web.mvc.spring.config.E2eData.Scenario.CMS;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.DRAFT;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.EXPIRED;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.HR_STATUS;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.LOCKED;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.SHARE;
import static com.nowone.web.mvc.spring.config.E2eData.Scenario.TENANT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

class E2eDataTest {
    /** 데모 사용자와 CMS 샘플이 없는 상태에서 휴직, 퇴직과 계정 잠금을 각각 재현한다. */
    @Test
    void separatesAccountStatesFromDemoData(@TempDir Path directory) throws SQLException {
        long before = System.currentTimeMillis();
        try (E2eData data = E2eData.start(directory, HR_STATUS, LOCKED, EXPIRED)) {
            JdbcTemplate jdbc = data.jdbc();
            assertEquals(0, jdbc.queryForObject("select count(*) from now_cms_cnt", Integer.class));
            assertEquals(
                    0, jdbc.queryForObject("select count(*) from now_hr_user where oid='useroid0001'", Integer.class));
            assertEquals(
                    "LEAVE",
                    jdbc.queryForObject("select user_status from now_hr_user where oid='e2eLeave'", String.class));
            assertEquals(
                    "OUT", jdbc.queryForObject("select user_status from now_hr_user where oid='e2eOut'", String.class));
            assertEquals(
                    "Y",
                    jdbc.queryForObject(
                            "select locked_yn from now_login_user_info where oid='e2eLocked'", String.class));
            assertEquals(
                    1,
                    jdbc.queryForObject(
                            "select count(*) from now_login_user_info where oid='e2eLocked' and locked_time between ? and ?",
                            Integer.class,
                            before,
                            System.currentTimeMillis()));
            assertEquals(
                    1600000000000L,
                    jdbc.queryForObject(
                            "select login_end_time from now_login_user_info where oid='e2eExpired'", Long.class));
            assertEquals(
                    "DISABLED",
                    jdbc.queryForObject("select item_status from now_ct_client where oid='e2eDisabled'", String.class));
            assertEquals(
                    List.of("DENY", "ALLOW"),
                    jdbc.queryForList(
                            "select effect_type from now_am_perm_subject order by subject_oid", String.class));
            assertEquals(
                    List.of("sysuseroid"),
                    jdbc.queryForList(
                            "select subject_oid from now_am_role_subject where role_oid='roleoid0001'", String.class));
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from information_schema.schemata where schema_name in ('E2E_A','E2E_B')",
                            Integer.class));
        }
    }

    /** 초안을 두 번 선택해도 한 번만 추가하고 데이터를 바꾼 뒤 서버를 다시 열면 원본이 복구된다. */
    @Test
    void resetsCmsOnEveryRun(@TempDir Path directory) throws SQLException {
        for (int run = 0; run < 2; run++) {
            String url;
            try (E2eData data = E2eData.start(directory, DRAFT, CMS, DRAFT, SHARE)) {
                JdbcTemplate jdbc = data.jdbc();
                url = data.url();
                assertEquals(0, jdbc.queryForObject("select count(*) from now_hr_user", Integer.class));
                assertEquals(
                        1,
                        jdbc.queryForObject("select count(*) from now_share_code where oid='e2eCode'", Integer.class));
                assertEquals(
                        List.of("e2ePrevious", "e2eLive", "e2eDraft"),
                        jdbc.queryForList(
                                "select oid from now_cms_cnt_rev where cnt_oid='e2eNotice' order by version_no",
                                String.class));
                assertEquals(
                        1,
                        jdbc.queryForObject(
                                "select count(*) from now_cms_cnt where live_rev_oid='e2eLive' and draft_rev_oid='e2eDraft'",
                                Integer.class));
                assertEquals(1, jdbc.update("update now_cms_cnt set draft_rev_oid=null where oid='e2eNotice'"));
            }
            assertDisposed(url);
        }
    }

    /** 시나리오 도중 실패해도 다음 실행이 같은 데이터를 다시 열 수 없어야 한다. */
    @Test
    void disposesDatabaseAfterFailure(@TempDir Path directory) throws SQLException {
        IllegalStateException stopped = assertThrows(IllegalStateException.class, () -> {
            try (E2eData data = E2eData.start(directory)) {
                assertEquals(0, data.jdbc().queryForObject("select count(*) from now_hr_user", Integer.class));
                throw new IllegalStateException(data.url());
            }
        });
        assertEquals(0, stopped.getSuppressed().length);
        assertTrue(stopped.getMessage().startsWith("jdbc:h2:mem:e2e_"));
        assertDisposed(stopped.getMessage());
    }

    private static void assertDisposed(String url) {
        SQLException failure = assertThrows(SQLException.class, () -> {
            try (Connection ignored = DriverManager.getConnection(url + ";IFEXISTS=TRUE", "sa", "")) {
                fail("종료한 H2가 남아 있다");
            }
        });
        assertEquals(90146, failure.getErrorCode());
    }

    /** 같은 업무 키를 담은 회사별 표본이 서로 다른 스키마에서 독립적으로 변경된다. */
    @Test
    void separatesTenantSamples(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, TENANT)) {
            JdbcTemplate jdbc = data.jdbc();
            assertEquals(
                    List.of("E2E_A", "E2E_B"),
                    jdbc.queryForList("select schema_id from now_corp_schema order by comp_oid", String.class));
            assertEquals(1, jdbc.update("update E2E_A.now_cms_cnt set cnt_title='변경' where oid='sameNotice'"));
            assertEquals(
                    "회사 B 공지",
                    jdbc.queryForObject(
                            "select cnt_title from E2E_B.now_cms_cnt where oid='sameNotice'", String.class));
            assertEquals(0, jdbc.queryForObject("select count(*) from PUBLIC.now_cms_cnt", Integer.class));
        }
    }

    /** 기존 test 프로필에는 데모 계정과 콘텐츠가 남고 E2E 전용 데이터는 유입되지 않는다. */
    @Test
    void keepsDemoProfileIntact(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.demo(directory)) {
            JdbcTemplate jdbc = data.jdbc();
            assertEquals(10, jdbc.queryForObject("select count(*) from now_cms_cnt", Integer.class));
            assertEquals(
                    1, jdbc.queryForObject("select count(*) from now_hr_user where oid='useroid0001'", Integer.class));
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from now_login_user_info where oid like 'e2e%'", Integer.class));
            assertEquals(2, jdbc.queryForObject("select count(*) from now_share_server_key", Integer.class));
        }
    }
}
