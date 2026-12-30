package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FixtureTest {
    /** 관리자의 전체 권한을 공유하지 않고 업무 관리자를 별도 생성한다. */
    @Test
    void createsManager(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(
                directory, E2eData.Scenario.HR_STATUS, E2eData.Scenario.LOCKED, E2eData.Scenario.EXPIRED)) {
            Fixture fixture = new Fixture(data);
            for (Fixture.Account account : Fixture.Account.values()) {
                assertEquals(fixture.account(account), fixture.account(account));
            }
            assertThrows(IllegalArgumentException.class, () -> fixture.password(Fixture.Account.LOCKED));
            assertEquals(
                    "corpcompany0002",
                    fixture.account(Fixture.Account.OTHER_COMPANY).company());
            assertEquals(
                    0,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from now_am_role_subject where subject_oid='e2eManager'",
                                    Integer.class));
            assertEquals(
                    1,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from now_am_perm_subject where subject_oid='e2eManager' and perm_oid='permoid_cms_screen'",
                                    Integer.class));
        }
    }

    /** 유효한 소속은 연결하고 잘못된 역할은 앞서 저장한 사용자와 소속까지 취소한다. */
    @Test
    void buildsOnlyConsistentMemberships(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            Fixture fixture = new Fixture(data);
            Fixture.User user =
                    fixture.user().department("deptoid0003").role("SSO_USER").build();
            assertEquals(1, data.jdbc().queryForObject("""
                    select count(*) from now_hr_group_user g join now_am_role_subject r on r.subject_oid=g.user_oid
                    where g.user_oid=? and g.group_oid='deptoid0003' and r.role_oid='roleoid0002'
                    """, Integer.class, user.oid()));
            Integer before = data.jdbc().queryForObject("select count(*) from now_login_user_info", Integer.class);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> fixture.user()
                            .department("deptoid0002")
                            .role("MISSING")
                            .build());
            assertThrows(
                    IllegalArgumentException.class,
                    () -> fixture.user().department("MISSING").build());
            assertEquals(before, data.jdbc().queryForObject("select count(*) from now_login_user_info", Integer.class));
            assertEquals(
                    6,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from now_hr_group_user where group_oid='deptoid0002'",
                                    Integer.class));
        }
    }
}
