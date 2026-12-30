package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.service.ShareConfigService;
import com.nowone.web.http.action.impl.DefaultLoginHttpAction;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationException;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationFailureHandler;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityWebAuthenticationDetails;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

class CompanyLoginTest {
    /** 회사와 OID가 달라도 같은 로그인 ID를 새로 등록하면 거부하고 최초 소유자만 남겨야 한다. */
    @Test
    void rejectsDuplicateLoginIdAcrossCompanies(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory)) {
            JdbcTemplate jdbc = data.jdbc();
            assertThrows(DuplicateKeyException.class, () -> jdbc.update("""
                    insert into now_login_user_info
                    (oid, comp_oid, user_id, pass_word, login_status, locked_yn, two_factor_yn, item_status,
                     insert_user, insert_time, update_user, update_time)
                    select 'secondOwner', 'corpcompany0002', user_id, pass_word, login_status, locked_yn, two_factor_yn, item_status,
                           insert_user, insert_time, update_user, update_time
                    from now_login_user_info where oid='sysuseroid'
                    """));
            assertEquals(
                    "corpcompany0001",
                    jdbc.queryForObject(
                            "select comp_oid from now_login_user_info where user_id='bandisso'", String.class));
        }
    }

    /** 전역 ID만으로 회사를 찾되 회사가 공백인 활성 계정과 미등록 ID는 같은 사유로 거부한다. */
    @Test
    void rejectsMissingCompanyBeforeAuthentication(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory)) {
            LoginInterService loginInterService = data.bean(LoginInterService.class);
            assertEquals(
                    "corpcompany0001",
                    loginInterService.validateUser(login("bandisso")).getInfo().getCompOid());
            assertEquals(
                    "corpcompany0002",
                    loginInterService.validateUser(login("companyb")).getInfo().getCompOid());
            assertEquals(1, data.jdbc().update("update now_login_user_info set comp_oid=' ' where oid='testoid'"));
            for (String id : new String[] {"test", "unknown"}) {
                CmException failure = assertThrows(CmException.class, () -> loginInterService.validateUser(login(id)));
                assertEquals(CmErrorCode.USER_NOT_FOUND.getErrorId(), failure.getErrorId());
            }
        }
    }

    /** 공통 로그인 등록, 요청 시 유휴 만료 갱신, 최대 만료 시각 제한과 두 종류의 만료 거부를 검증한다. */
    @Test
    void commonLoginRegistersBrowserConnection(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            CmRequestContext context =
                    new CmRequestContext("login", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                data.jdbc().update("update now_ct_client set max_age=7200, next_age=600 where oid='client0001'");
                LoginInterService loginInterService = data.bean(LoginInterService.class);
                Login.Request loginRequest = Login.Request.builder()
                        .loginDevice("WEB")
                        .info(Login.Info.builder()
                                .userOid("sysuseroid")
                                .userId("bandisso")
                                .compOid("corpcompany0001")
                                .clientOid("client0001")
                                .authMethod(CmConst.AuthMethod.IDPW)
                                .build())
                        .build();
                Login.Response response = loginInterService.login(loginRequest);
                LoginInUser.DTO connection =
                        data.bean(LoginInfoInterService.class).getLoginInfo(response.getSid());
                assertTrue(response.isValid());
                assertEquals(response.getSid(), connection.getOid());
                assertEquals("WEB", connection.getLoginDevice());
                assertEquals(CmConst.NO, connection.getExpiredYn());
                assertTrue(connection.isUse());
                assertTrue(connection.getStartTime() > 0);
                assertEquals(connection.getStartTime(), connection.getLastConnTime());
                assertEquals(600, connection.getNextAge());
                assertEquals(connection.getStartTime() + 600_000L, connection.getNextExpiredTime());
                assertEquals(connection.getStartTime() + 7_200_000L, connection.getMaxExpiredTime());

                CmUserInfo user = CmUserInfo.builder()
                        .oid("sysuseroid")
                        .userId("bandisso")
                        .compOid("corpcompany0001")
                        .build();
                LoginSessionInterService sessions = data.bean(LoginSessionInterService.class);
                sessions.verify(user, response.getSid());
                assertEquals(
                        connection.getLastConnTime(),
                        data.bean(LoginInfoInterService.class)
                                .getLoginInfo(response.getSid())
                                .getLastConnTime());
                long now = System.currentTimeMillis();
                data.jdbc()
                        .update(
                                "update now_login_in_user set last_conn_time=?, next_expired_time=? where oid=?",
                                now - 61_000L,
                                now + 10_000L,
                                response.getSid());
                sessions.verify(user, response.getSid());
                LoginInUser.DTO renewed = data.bean(LoginInfoInterService.class).getLoginInfo(response.getSid());
                assertTrue(renewed.getLastConnTime() >= now);
                assertTrue(renewed.getNextExpiredTime() >= now + 600_000L);
                assertEquals(connection.getMaxExpiredTime(), renewed.getMaxExpiredTime());
                data.jdbc()
                        .update(
                                "update now_login_in_user set next_expired_time=? where oid=?",
                                now - 1,
                                response.getSid());
                CmException expired = assertThrows(CmException.class, () -> sessions.verify(user, response.getSid()));
                assertEquals(CmErrorCode.SID_NEXT_TIME_EXPIRED.getErrorId(), expired.getErrorId());
                assertTrue(data.bean(LoginInfoInterService.class)
                        .getLoginInfo(response.getSid())
                        .isExpired());

                Login.Response bounded = loginInterService.login(loginRequest);
                long renewalTime = System.currentTimeMillis();
                long maxDeadline = renewalTime + 120_000L;
                data.jdbc().update("""
                        update now_login_in_user set last_conn_time=?, next_expired_time=?, max_expired_time=?
                        where oid=?
                        """, renewalTime - 61_000L, renewalTime + 60_000L, maxDeadline, bounded.getSid());
                sessions.verify(user, bounded.getSid());
                LoginInUser.DTO capped = data.bean(LoginInfoInterService.class).getLoginInfo(bounded.getSid());
                assertEquals(maxDeadline, capped.getNextExpiredTime());
                assertEquals(maxDeadline, capped.getMaxExpiredTime());
                assertTrue(capped.getLastConnTime() >= renewalTime);

                // 유휴 만료 시각이 미래여도 최대 만료 시각이 지나면 갱신하지 않고 접속을 종료한다.
                data.jdbc()
                        .update(
                                "update now_login_in_user set max_expired_time=? where oid=?",
                                renewalTime - 1,
                                bounded.getSid());
                CmException maxExpired = assertThrows(CmException.class, () -> sessions.verify(user, bounded.getSid()));
                assertEquals(CmErrorCode.SID_MAX_TIME_EXPIRED.getErrorId(), maxExpired.getErrorId());
                assertTrue(data.bean(LoginInfoInterService.class)
                        .getLoginInfo(bounded.getSid())
                        .isExpired());
            });
        }
    }

    /** HTTP 로그인 액션은 같은 HTTP 세션의 이전 접속을 종료한 뒤 새로운 SID를 연결한다. */
    @Test
    void httpLoginReplacesPreviousSid(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            CmRequestContext context =
                    new CmRequestContext("login", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                DefaultLoginHttpAction action = data.bean(DefaultLoginHttpAction.class);
                AuthCheck.Response authenticated = AuthCheck.Response.builder()
                        .valid(true)
                        .userOid("sysuseroid")
                        .userId("bandisso")
                        .compOid("corpcompany0001")
                        .build();
                MockHttpServletRequest request = new MockHttpServletRequest();
                MockHttpServletResponse response = new MockHttpServletResponse();
                Login.Response first =
                        ReflectionTestUtils.invokeMethod(action, "afterAuth", authenticated, request, response);
                CmUserInfo user = data.bean(UserInfoInterService.class).get(authenticated.getUserOid());
                HttpLoginSuccessService success = data.bean(HttpLoginSuccessService.class);
                assertNull(request.getSession().getAttribute(CmParam.SID));
                success.handle(user, request, response, first.getSid());
                assertEquals(first.getSid(), request.getSession().getAttribute(CmParam.SID));

                Login.Response second =
                        ReflectionTestUtils.invokeMethod(action, "afterAuth", authenticated, request, response);
                LoginInfoInterService loginInfo = data.bean(LoginInfoInterService.class);
                assertTrue(loginInfo.getLoginInfo(first.getSid()).isExpired());
                assertNull(request.getSession().getAttribute(CmParam.SID));
                success.handle(user, request, response, second.getSid());
                assertEquals(second.getSid(), request.getSession().getAttribute(CmParam.SID));
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(second.getSid()).getExpiredYn());
            });
        }
    }

    /** 웹 재로그인에서 최종 SID 저장을 거부하면 기존 접속과 새 접속은 만료되고 성공 이력은 비어 있어야 한다. */
    @Test
    void closesIssuedWebConnectionWhenSidWriteFails(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            CmRequestContext context =
                    new CmRequestContext("login", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, context).call(() -> {
                String password = setLoginPassword(data);
                LoginInterService login = data.bean(LoginInterService.class);
                String oldSid = login.login(Login.Request.builder()
                                .loginDevice("WEB")
                                .info(Login.Info.builder()
                                        .userOid("sysuseroid")
                                        .userId("bandisso")
                                        .compOid("corpcompany0001")
                                        .clientOid("client0001")
                                        .authMethod(CmConst.AuthMethod.IDPW)
                                        .build())
                                .build())
                        .getSid();
                MockHttpServletRequest request = new MockHttpServletRequest();
                AtomicReference<String> issuedSid = new AtomicReference<>();
                IllegalStateException rejected = new IllegalStateException("SID write");
                MockHttpSession session = new MockHttpSession() {
                    @Override
                    public void setAttribute(String name, Object value) {
                        if (CmParam.SID.equals(name) && !oldSid.equals(value)) {
                            issuedSid.set((String) value);
                            throw rejected;
                        }
                        super.setAttribute(name, value);
                    }
                };
                session.setAttribute(CmParam.SID, oldSid);
                request.setSession(session);
                String initialSessionId = session.getId();
                UsernamePasswordAuthenticationToken credentials =
                        UsernamePasswordAuthenticationToken.unauthenticated("bandisso", password);
                credentials.setDetails(new SecurityWebAuthenticationDetails(request));

                SecurityAuthenticationException thrown = assertThrows(
                        SecurityAuthenticationException.class,
                        () -> data.bean(AuthenticationProvider.class).authenticate(credentials));

                assertSame(rejected, thrown.getCause());
                assertNotNull(issuedSid.get());
                assertNotEquals(initialSessionId, session.getId());
                assertNull(session.getAttribute(CmParam.SID));
                LoginInfoInterService connections = data.bean(LoginInfoInterService.class);
                assertTrue(connections.getLoginInfo(oldSid).isExpired());
                assertTrue(connections.getLoginInfo(issuedSid.get()).isExpired());
                assertEquals(
                        "SESSION_CLOSED",
                        data.jdbc()
                                .queryForObject(
                                        "select expired_cause from now_login_in_user where oid=?",
                                        String.class,
                                        issuedSid.get()));
                assertEquals(
                        0,
                        data.jdbc()
                                .queryForObject(
                                        "select count(*) from now_login_history where user_oid='sysuseroid' and success_yn='Y'",
                                        Integer.class));
                return null;
            });
        }
    }

    private String setLoginPassword(E2eData data) throws NoSuchAlgorithmException {
        String salt = "login-verify-test-salt";
        String password = "test-password";
        String encoded = HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-512")
                        .digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        data.jdbc()
                .update(
                        "update now_login_user_info set password_salt=?, pass_word=?, pass_changed_time=4102441199000 where oid='sysuseroid'",
                        salt,
                        encoded);
        return password;
    }

    /** 브라우저 접속 등록은 공통 기기별 한도를 적용한다. */
    @Test
    void browserRegistrationUsesCommonDeviceLimit(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            CmRequestContext context =
                    new CmRequestContext("login", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, context).call(() -> {
                LoginInfoInterService loginInfo = data.bean(LoginInfoInterService.class);
                data.jdbc().update("update now_share_config set config_value='3' where oid='config0040'");
                data.jdbc().update("""
                        insert into now_share_config
                        (oid, group_oid, config_id, config_value, config_info, item_status, config_title,
                         insert_time, insert_user, update_time, update_user)
                        select 'webLimit', group_oid, 'login.duplicate.count.web', '2', config_info, item_status,
                               config_title, insert_time, insert_user, update_time, update_user
                        from now_share_config where oid='config0040'
                        """);
                data.jdbc().update("""
                        insert into now_share_config
                        (oid, group_oid, config_id, config_value, config_info, item_status, config_title,
                         insert_time, insert_user, update_time, update_user)
                        select cfg.oid, group_oid, cfg.config_id, cfg.config_value, config_info, item_status,
                               config_title, insert_time, insert_user, update_time, update_user
                        from now_share_config cross join (values
                            ('maxAge', 'login.max.age', '3600'), ('nextAge', 'login.next.age', '900'))
                            as cfg(oid, config_id, config_value)
                        where now_share_config.oid='config0040'
                        """);
                long deadline = System.currentTimeMillis() + 600_000L;
                loginInfo.add(LoginInUser.DTO
                        .builder()
                        .userOid("sysuseroid")
                        .compOid("corpcompany0001")
                        .clientOid("client0001")
                        .loginDevice("MOBILE")
                        .maxExpiredTime(deadline)
                        .nextExpiredTime(deadline)
                        .expiredYn(CmConst.NO)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
                for (int index = 0; index < 5; index++) {
                    loginInfo.add(LoginInUser.DTO
                            .builder()
                            .userOid("sysuseroid")
                            .compOid("corpcompany0001")
                            .clientOid("client0001")
                            .loginDevice("WEB")
                            .maxExpiredTime(deadline)
                            .nextExpiredTime(deadline)
                            .expiredYn(CmConst.NO)
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .build());
                }

                String password = setLoginPassword(data);
                MockHttpServletRequest request = new MockHttpServletRequest();
                MockHttpServletResponse response = new MockHttpServletResponse();
                UsernamePasswordAuthenticationToken credentials =
                        UsernamePasswordAuthenticationToken.unauthenticated("bandisso", password);
                credentials.setDetails(new SecurityWebAuthenticationDetails(request));
                Authentication authentication =
                        data.bean(AuthenticationProvider.class).authenticate(credentials);
                assertTrue(authentication.isAuthenticated());
                assertEquals(
                        2,
                        data.jdbc()
                                .queryForObject(
                                        "select count(*) from now_login_in_user where user_oid='sysuseroid' and login_device='WEB' and expired_yn='N'",
                                        Integer.class));
                String sid = (String) request.getSession().getAttribute(CmParam.SID);
                String successfulLogins =
                        "select count(*) from now_login_history where user_oid='sysuseroid' and success_yn='Y' and auth_type=?";
                assertEquals(
                        1,
                        data.jdbc()
                                .queryForObject(
                                        successfulLogins + " and session_id=?",
                                        Integer.class,
                                        CmConst.AuthMethod.IDPW,
                                        request.getSession().getId()));
                LoginSessionInterService sessions = data.bean(LoginSessionInterService.class);
                new SecurityAuthenticationSuccessHandler("/adm", "/adm/change/pw", "/mng/login")
                        .onAuthenticationSuccess(request, response, authentication);
                assertEquals(sid, request.getSession().getAttribute(CmParam.SID));
                LoginInUser.DTO connection = loginInfo.getLoginInfo(sid);
                assertEquals(sid, connection.getOid());
                assertEquals(900, connection.getNextAge());
                assertEquals(connection.getStartTime() + 900_000L, connection.getNextExpiredTime());
                assertEquals(connection.getStartTime() + 3_600_000L, connection.getMaxExpiredTime());
                assertEquals(
                        2,
                        data.jdbc()
                                .queryForObject(
                                        "select count(*) from now_login_in_user where user_oid='sysuseroid' and login_device='WEB' and expired_yn='N'",
                                        Integer.class));
                assertNull(request.getAttribute(CmParam.SID));

                // 같은 HTTP 세션에서 재인증하면 이전 접속을 종료한다.
                MockHttpServletRequest reloginRequest = new MockHttpServletRequest();
                reloginRequest.setSession((MockHttpSession) request.getSession());
                UsernamePasswordAuthenticationToken reloginCredentials =
                        UsernamePasswordAuthenticationToken.unauthenticated("bandisso", password);
                reloginCredentials.setDetails(new SecurityWebAuthenticationDetails(reloginRequest));
                data.bean(AuthenticationProvider.class).authenticate(reloginCredentials);
                String reloginSid = (String) reloginRequest.getSession().getAttribute(CmParam.SID);
                assertTrue(loginInfo.getLoginInfo(sid).isExpired());
                assertNull(reloginRequest.getAttribute(CmParam.SID));

                // 인증 실패 시 해당 HTTP 세션과 연결된 접속만 정리한다.
                MockHttpServletRequest failedRequest = new MockHttpServletRequest();
                UsernamePasswordAuthenticationToken failedCredentials =
                        UsernamePasswordAuthenticationToken.unauthenticated("bandisso", password);
                failedCredentials.setDetails(new SecurityWebAuthenticationDetails(failedRequest));
                data.bean(AuthenticationProvider.class).authenticate(failedCredentials);
                String failedSid = (String) failedRequest.getSession().getAttribute(CmParam.SID);
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(failedSid).getExpiredYn());
                ShareConfigService configs = data.bean(ShareConfigService.class);
                configs.edit(ShareConfig.DTO
                        .builder()
                        .oid("config0041")
                        .configValue("exception")
                        .build());
                // 웹 접속 한도가 가득 찼을 때 등록 거부로 끝난 시도는 성공 이력을 늘리지 않는다.
                Integer before = data.jdbc().queryForObject(successfulLogins, Integer.class, CmConst.AuthMethod.IDPW);
                MockHttpServletRequest denied = new MockHttpServletRequest();
                UsernamePasswordAuthenticationToken deniedCredentials =
                        UsernamePasswordAuthenticationToken.unauthenticated("bandisso", password);
                deniedCredentials.setDetails(new SecurityWebAuthenticationDetails(denied));
                SecurityAuthenticationException rejected = assertThrows(
                        SecurityAuthenticationException.class,
                        () -> data.bean(AuthenticationProvider.class).authenticate(deniedCredentials));
                assertEquals(CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED.getErrorId(), rejected.getErrorId());
                assertNull(denied.getSession().getAttribute(CmParam.SID));
                assertEquals(
                        before, data.jdbc().queryForObject(successfulLogins, Integer.class, CmConst.AuthMethod.IDPW));

                MockHttpSession failedSession = (MockHttpSession) failedRequest.getSession();
                SecurityAuthenticationFailureHandler.closeSession(
                        failedRequest, new MockHttpServletResponse(), sessions);
                assertTrue(failedSession.isInvalid());
                assertTrue(loginInfo.getLoginInfo(failedSid).isExpired());
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(reloginSid).getExpiredYn());
                assertNull(failedRequest.getAttribute(CmParam.SID));
                assertEquals(1, loginInfo.listValid("sysuseroid", "MOBILE").size());

                LoginInterService login = data.bean(LoginInterService.class);
                Login.Request mobile = Login.Request.builder()
                        .loginDevice("MOBILE")
                        .info(Login.Info.builder()
                                .userOid("sysuseroid")
                                .userId("bandisso")
                                .compOid("corpcompany0001")
                                .clientOid("client0001")
                                .authMethod(CmConst.AuthMethod.IDPW)
                                .build())
                        .build();
                assertTrue(login.login(mobile).isValid());
                assertTrue(login.login(mobile).isValid());
                assertEquals(3, loginInfo.listValid("sysuseroid", "MOBILE").size());
                CmException exceeded = assertThrows(CmException.class, () -> login.login(mobile));
                assertEquals(CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED.getErrorId(), exceeded.getErrorId());
                configs.edit(ShareConfig.DTO
                        .builder()
                        .oid("config0040")
                        .configValue("0")
                        .build());
                Login.Request newDevice = Login.Request.builder()
                        .info(mobile.getInfo())
                        .loginDevice("OTHER")
                        .build();
                assertThrows(CmException.class, () -> login.login(newDevice));
                configs.edit(ShareConfig.DTO
                        .builder()
                        .oid("config0041")
                        .configValue("logout")
                        .build());
                assertThrows(CmException.class, () -> login.login(newDevice));

                // MOBILE 전용 한도는 공통 한도보다 우선하고 WEB 접속에는 영향을 주지 않는다.
                configs.add(configs.get("config0040").toBuilder()
                        .oid("mobileLimit")
                        .configId("login.duplicate.count.mobile")
                        .configValue("1")
                        .build());
                Login.Response mobileFirst = login.login(mobile);
                assertTrue(mobileFirst.isValid());
                assertEquals(1, loginInfo.listValid("sysuseroid", "MOBILE").size());
                Login.Response mobileSecond = login.login(mobile);
                assertTrue(mobileSecond.isValid());
                assertTrue(loginInfo.getLoginInfo(mobileFirst.getSid()).isExpired());
                assertEquals(1, loginInfo.listValid("sysuseroid", "MOBILE").size());
                configs.edit(ShareConfig.DTO
                        .builder()
                        .oid("config0041")
                        .configValue("exception")
                        .build());
                CmException mobileExceeded = assertThrows(CmException.class, () -> login.login(mobile));
                assertEquals(CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED.getErrorId(), mobileExceeded.getErrorId());
                assertEquals(
                        CmConst.NO,
                        loginInfo.getLoginInfo(mobileSecond.getSid()).getExpiredYn());
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(reloginSid).getExpiredYn());

                // 특정 기기 SID를 종료하면 해당 접속만 거부되고 다른 기기와 회사의 접속은 유지된다.
                CmUserInfo currentUser = CmUserInfo.builder()
                        .oid("sysuseroid")
                        .userId("bandisso")
                        .compOid("corpcompany0001")
                        .build();
                data.jdbc().update("update now_login_user_info set hr_linked_yn='N' where oid='e2eCompanyB'");
                CmRequestContext otherContext =
                        new CmRequestContext("login", "other-session", "corpcompany0002", CmConst.Tenant.NO_SCHEMA);
                String otherSid = ScopedValue.where(CmScopedHelper.CTX, otherContext)
                        .call(() -> login.login(Login.Request.builder()
                                        .loginDevice("WEB")
                                        .info(Login.Info.builder()
                                                .userOid("e2eCompanyB")
                                                .userId("companyb")
                                                .compOid("corpcompany0002")
                                                .clientOid("client0002")
                                                .build())
                                        .build())
                                .getSid());
                sessions.verify(currentUser, mobileSecond.getSid());
                sessions.close(mobileSecond.getSid());
                assertTrue(loginInfo.getLoginInfo(mobileSecond.getSid()).isExpired());
                assertThrows(CmException.class, () -> sessions.verify(currentUser, mobileSecond.getSid()));
                assertEquals(0, loginInfo.listValid("sysuseroid", "MOBILE").size());
                sessions.verify(currentUser, reloginSid);
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(reloginSid).getExpiredYn());
                assertEquals(1, loginInfo.listValid("sysuseroid", "WEB").size());
                assertEquals(CmConst.NO, loginInfo.getLoginInfo(otherSid).getExpiredYn());
                assertEquals(1, loginInfo.listValid("e2eCompanyB", "WEB").size());
                return null;
            });
        }
    }

    /** 서로 다른 회사 스키마에서 동일한 설정 키를 읽어 회사별 로그인 한도를 독립적으로 적용한다. */
    @Test
    void commonLoginUsesCompanySpecificLimits(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.TENANT)) {
            CompanyIsolationTest.prepareCompanies(data.jdbc());
            data.jdbc()
                    .update(
                            "update E2E_A.now_share_config set config_value='1' where config_id='login.duplicate.count'");
            data.jdbc()
                    .update(
                            "update E2E_B.now_share_config set config_value='2' where config_id='login.duplicate.count'");
            data.jdbc()
                    .update(
                            "update now_login_user_info set hr_linked_yn='N' where oid in ('sysuseroid','e2eCompanyB')");

            LoginInterService login = data.bean(LoginInterService.class);
            LoginInfoInterService loginInfo = data.bean(LoginInfoInterService.class);
            Login.Request companyA = Login.Request.builder()
                    .loginDevice("WEB")
                    .info(Login.Info.builder()
                            .userOid("sysuseroid")
                            .userId("bandisso")
                            .compOid("corpcompany0001")
                            .clientOid("client0001")
                            .build())
                    .build();
            Login.Request companyB = Login.Request.builder()
                    .loginDevice("WEB")
                    .info(Login.Info.builder()
                            .userOid("e2eCompanyB")
                            .userId("companyb")
                            .compOid("corpcompany0002")
                            .clientOid("client0002")
                            .build())
                    .build();
            CmRequestContext contextA = new CmRequestContext("login-a", "session-a", "corpcompany0001", "E2E_A");
            CmRequestContext contextB = new CmRequestContext("login-b", "session-b", "corpcompany0002", "E2E_B");
            String firstA = ScopedValue.where(CmScopedHelper.CTX, contextA)
                    .call(() -> login.login(companyA).getSid());
            String firstB = ScopedValue.where(CmScopedHelper.CTX, contextB)
                    .call(() -> login.login(companyB).getSid());
            String secondA = ScopedValue.where(CmScopedHelper.CTX, contextA)
                    .call(() -> login.login(companyA).getSid());
            String secondB = ScopedValue.where(CmScopedHelper.CTX, contextB)
                    .call(() -> login.login(companyB).getSid());

            assertTrue(loginInfo.getLoginInfo(firstA).isExpired());
            assertEquals(CmConst.NO, loginInfo.getLoginInfo(secondA).getExpiredYn());
            assertEquals(CmConst.NO, loginInfo.getLoginInfo(firstB).getExpiredYn());
            assertEquals(CmConst.NO, loginInfo.getLoginInfo(secondB).getExpiredYn());
            assertEquals(1, loginInfo.listValid("sysuseroid", "WEB").size());
            assertEquals(2, loginInfo.listValid("e2eCompanyB", "WEB").size());
        }
    }

    private static Login.Request login(String id) {
        return Login.Request.builder()
                .info(Login.Info.builder().userId(id).build())
                .build();
    }

    /** 단일 회사에는 기본값을 허용하지만 다른 회사가 이미 스키마를 사용하면 미매핑 회사를 차단한다. */
    @Test
    void refusesDefaultSchemaForUnmappedCompany(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory)) {
            assertEquals("PUBLIC", data.bean(SchemaInterService.class).get("corpcompany0001", "PUBLIC"));
        }
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.TENANT)) {
            SchemaInterService schemaInterService = data.bean(SchemaInterService.class);
            assertEquals(1, data.jdbc().update("delete from now_corp_schema where comp_oid='corpcompany0002'"));
            assertEquals("E2E_A", schemaInterService.get("corpcompany0001", null));
            assertThrows(CmException.class, () -> schemaInterService.get("corpcompany0002", "PUBLIC"));
            assertEquals("E2E_A", schemaInterService.get("corpcompany0001", null));
        }
    }

    /** 활성 매핑의 예약값은 기본 연결을 뜻하므로 정상 회사 스키마로 받아들이지 않는다. */
    @Test
    void rejectsReservedSchema(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.TENANT)) {
            assertEquals(
                    1,
                    data.jdbc()
                            .update(
                                    "update now_corp_schema set schema_id='__NO_SCHEMA__' where comp_oid='corpcompany0002'"));
            SchemaInterService schemas = data.bean(SchemaInterService.class);
            assertThrows(CmException.class, () -> schemas.get("corpcompany0002", "PUBLIC"));
        }
    }

    /** NULL로 저장된 활성 스키마도 잘못된 매핑이므로 기술 예외 대신 계정 오류로 거부한다. */
    @Test
    void refusesNullSchema(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.TENANT)) {
            assertEquals(
                    1,
                    data.jdbc().update("update now_corp_schema set schema_id=null where comp_oid='corpcompany0002'"));
            SchemaInterService schemas = data.bean(SchemaInterService.class);
            assertThrows(CmException.class, () -> schemas.get("corpcompany0002", "PUBLIC"));
        }
    }

    /** 단일 구성에서 빈 목록이 캐시된 직후 A에 스키마를 등록해도 B는 기본 연결을 사용할 수 없다. */
    @Test
    void deniesFallbackAfterFirstMappingIsAdded(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory)) {
            SchemaInterService schemas = data.bean(SchemaInterService.class);
            assertEquals("PUBLIC", schemas.get("corpcompany0002", "PUBLIC"));
            data.jdbc().execute("create schema E2E_A");
            assertEquals(1, data.jdbc().update("""
                    insert into now_corp_schema (oid,comp_oid,schema_id,schema_title,sort_order,item_status,
                        insert_user,insert_time,update_user,update_time)
                    values ('schemaA','corpcompany0001','E2E_A','회사 A',1,'ENABLED','sysuseroid',1,'sysuseroid',1)
                    """));
            assertEquals("E2E_A", schemas.get("corpcompany0001", null));
            assertThrows(CmException.class, () -> schemas.get("corpcompany0002", "PUBLIC"));
        }
    }
}
