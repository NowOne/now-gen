package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.AuthInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

class AccountBoundariesTest {
    private static final String COMPANY = "corpcompany0001";
    private static final String ADMIN = "sysuseroid";

    private CmRequestContext context() {
        return new CmRequestContext("account", "session", COMPANY, CmConst.Tenant.NO_SCHEMA);
    }

    private AuthCheck.Request credentials(String id, String password) {
        return AuthCheck.Request.builder()
                .userId(id)
                .passBytes(password.getBytes(StandardCharsets.UTF_8))
                .build();
    }

    /** 한 사람의 두 프로필과 독립 시스템 계정을 실제 로그인·역할 조회로 비교하고 HR 누락 시 차단한다. */
    @Test
    void separatesRolesForProfilesOfOnePerson(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            ScopedValue.where(CmScopedHelper.CTX, context()).run(() -> {
                JdbcTemplate jdbc = data.jdbc();
                jdbc.update("""
                    insert into now_hr_user_meta
                    (oid,user_oid,meta_type,meta_name,meta_value,item_status,insert_user,insert_time,update_user,update_time)
                    values ('profile-a','sysuseroid','PERSON_OID','EMPLOYEE','person-a','ENABLED','sysuseroid',1,'sysuseroid',1),
                           ('profile-b','testoid','PERSON_OID','PARTNER','person-a','ENABLED','sysuseroid',1,'sysuseroid',1)
                    """);
                jdbc.update("""
                    insert into now_am_role_subject
                    (oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,insert_user,insert_time,update_user,update_time)
                    values ('partner','roleoid0002','USER','testoid','partner',0,4102441199000,'sysuseroid',1,'sysuseroid',1)
                    """);
                HrUserMetaService people = data.bean(HrUserMetaService.class);
                assertEquals(2, people.profiles("person-a").size());
                assertTrue(people.profiles("person-b").isEmpty());
                AuthInterService auth = data.bean(AuthInterService.class);
                AmModelInterService permissions = data.bean(AmModelInterService.class);
                AuthCheck.Response employee = auth.authenticate(credentials("bandisso", data.password(COMPANY, ADMIN)));
                AuthCheck.Response partner = auth.authenticate(credentials("test", data.password(COMPANY, "testoid")));
                assertTrue(employee.isValid() && partner.isValid());
                assertEquals(ADMIN, employee.getUserOid());
                assertEquals("testoid", partner.getUserOid());
                assertTrue(permissions.listRoles(ADMIN).contains("roleoid0001"));
                assertFalse(permissions.listRoles("testoid").contains("roleoid0001"));
                assertTrue(permissions.listRoles("testoid").contains("roleoid0002"));
                assertFalse(permissions.listRoles(ADMIN).contains("roleoid0002"));
                jdbc.update("update now_login_user_info set comp_oid=? where oid='e2eCompanyB'", COMPANY);
                String password = data.password(COMPANY, "e2eCompanyB");
                assertThrows(CmException.class, () -> auth.authenticate(credentials("companyb", password)));
                jdbc.update("update now_login_user_info set hr_linked_yn='N' where oid='e2eCompanyB'");
                assertTrue(auth.authenticate(credentials("companyb", password)).isStandalone());
                assertEquals(2, people.profiles("person-a").size());
                HrUserMeta.DTO removed = people.remove(HrUserMeta.DTO
                        .builder()
                        .oid("profile-b")
                        .updateUser(ADMIN)
                        .build());
                assertEquals(1, people.profiles("person-a").size());
                assertEquals("DISABLED", removed.getItemStatus());
                assertEquals("testoid", people.get("profile-b").getUserOid());
                assertNotEquals("person-a", people.get("profile-b").getMetaValue());
                assertNotEquals("PARTNER", people.get("profile-b").getMetaName());
                assertThrows(
                        CmException.class,
                        () -> people.edit(
                                removed.toBuilder().itemStatus("ENABLED").build()));
                assertTrue(permissions.listRoles("testoid").contains("roleoid0002"));
            });
        }
    }

    /** 잘못된 비밀번호, 미등록 방식과 미연결 외부 식별자는 로그인 성공 시각과 SID를 생성하지 않는다. */
    @Test
    void neverCreatesAuthenticationForRejectedMethods(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            ScopedValue.where(CmScopedHelper.CTX, context()).run(() -> {
                String secret = data.password(COMPANY, ADMIN);
                JdbcTemplate jdbc = data.jdbc();
                Long before = jdbc.queryForObject(
                        "select last_login_time from now_login_user_info where oid=?", Long.class, ADMIN);
                AuthInterService auth = data.bean(AuthInterService.class);
                for (AuthCheck.Request input : List.of(
                        credentials("bandisso", "wrong"),
                        credentials("bandisso", secret).toBuilder()
                                .authMethod("UNREGISTERED")
                                .build(),
                        AuthCheck.Request.builder()
                                .authMethod(CmConst.AuthMethod.ALK)
                                .alkSite("missing")
                                .alkType("external")
                                .alkId("unknown")
                                .build())) {
                    assertThrows(CmException.class, () -> auth.authenticate(input));
                    assertEquals(
                            before,
                            jdbc.queryForObject(
                                    "select last_login_time from now_login_user_info where oid=?", Long.class, ADMIN));
                    assertEquals(
                            0,
                            jdbc.queryForObject(
                                    "select count(*) from now_login_in_user where user_oid=?", Integer.class, ADMIN));
                }
            });
        }
    }

    /** 자동 조회, 임시 저장, 잠금 유지는 공통 필터에서 같은 갱신·최대 만료·유휴 만료 정책을 거친다. */
    @Test
    void appliesSessionLimitsToBackgroundRequests(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            ScopedValue.where(CmScopedHelper.CTX, context()).call(() -> {
                OncePerRequestFilter filter = data.bean(SecurityConfig.class)
                        .loginSessionFilter(data.bean(com.nowone.common.inter.LoginSessionInterService.class));
                CmUserInfo user = CmUserInfo.builder()
                        .oid(ADMIN)
                        .userId("bandisso")
                        .compOid(COMPANY)
                        .build();
                for (String path : List.of("/adm/api/session", "/adm/api/a2ui/drafts", "/adm/api/locks/heartbeat")) {
                    for (String expired : List.of("next_expired_time", "max_expired_time")) {
                        Login.Response login = data.bean(LoginInterService.class)
                                .login(Login.Request.builder()
                                        .loginDevice("WEB")
                                        .info(Login.Info.builder()
                                                .userOid(ADMIN)
                                                .userId("bandisso")
                                                .compOid(COMPANY)
                                                .clientOid("client0001")
                                                .authMethod(CmConst.AuthMethod.IDPW)
                                                .build())
                                        .build());
                        long now = System.currentTimeMillis();
                        data.jdbc()
                                .update(
                                        "update now_login_in_user set last_conn_time=?,next_expired_time=?,max_expired_time=? where oid=?",
                                        now - 61000,
                                        now + 60000,
                                        now + 120000,
                                        login.getSid());
                        SecurityUserDetails principal = new SecurityUserDetails(user, "", List.of());
                        SecurityContextHolder.getContext()
                                .setAuthentication(
                                        UsernamePasswordAuthenticationToken.authenticated(principal, "", List.of()));
                        MockHttpServletRequest request =
                                new MockHttpServletRequest(path.endsWith("session") ? "GET" : "POST", path);
                        request.getSession().setAttribute(CmParam.SID, login.getSid());
                        filter.doFilter(
                                request,
                                new MockHttpServletResponse(),
                                (req, res) -> assertNotNull(
                                        SecurityContextHolder.getContext().getAuthentication()));
                        LoginInfoInterService sessions = data.bean(LoginInfoInterService.class);
                        assertEquals(
                                now + 120000,
                                sessions.getLoginInfo(login.getSid()).getNextExpiredTime());
                        data.jdbc()
                                .update(
                                        "update now_login_in_user set " + expired + "=? where oid=?",
                                        now - 1,
                                        login.getSid());
                        filter.doFilter(
                                request,
                                new MockHttpServletResponse(),
                                (req, res) -> assertNull(
                                        SecurityContextHolder.getContext().getAuthentication()));
                        assertTrue(sessions.getLoginInfo(login.getSid()).isExpired());
                    }
                }
                return null;
            });
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
