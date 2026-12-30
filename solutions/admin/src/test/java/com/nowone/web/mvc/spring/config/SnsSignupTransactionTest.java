package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.am.persistence.jpa.entity.AmRoleEntity;
import com.nowone.am.persistence.jpa.entity.AmRoleSubjectEntity;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.cache.impl.StringCmCache;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoder;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoderFactory;
import com.nowone.cm.sns.service.SnsInterService;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.RetiredAccountRegistrationInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.common.service.impl.DefaultConfigInterService;
import com.nowone.common.service.impl.DefaultRetiredAccountRegistrationInterService;
import com.nowone.common.service.impl.DefaultSnsInterService;
import com.nowone.common.service.impl.DefaultUserInfoInterService;
import com.nowone.common.service.impl.HrLoginAccessListener;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrUserInfoInterService;
import com.nowone.hr.inter.impl.DefaultHrUserInfoInterService;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.persistence.jpa.HrUserJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.repository.HrUserJPARepository;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.hr.service.HrUserService;
import com.nowone.hr.service.event.HrUserEventListener;
import com.nowone.hr.service.impl.DefaultHrUserService;
import com.nowone.hr.service.validator.HrUserValidator;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import com.nowone.login.inter.impl.DefaultLoginInfoInterService;
import com.nowone.login.inter.impl.DefaultLoginUserInterService;
import com.nowone.login.persistence.LoginAlkRepository;
import com.nowone.login.persistence.LoginInUserRepository;
import com.nowone.login.persistence.LoginUserInfoRepository;
import com.nowone.login.persistence.jpa.LoginAlkJPAdapterRepository;
import com.nowone.login.persistence.jpa.LoginInUserJPAdapterRepository;
import com.nowone.login.persistence.jpa.LoginUserInfoJPAdapterRepository;
import com.nowone.login.persistence.jpa.repository.LoginAlkJPARepository;
import com.nowone.login.persistence.jpa.repository.LoginInUserJPARepository;
import com.nowone.login.persistence.jpa.repository.LoginUserInfoJPARepository;
import com.nowone.login.service.LoginAlkService;
import com.nowone.login.service.LoginInUserService;
import com.nowone.login.service.LoginUserInfoService;
import com.nowone.login.service.impl.DefaultLoginAlkService;
import com.nowone.login.service.impl.DefaultLoginInUserService;
import com.nowone.login.service.impl.DefaultLoginUserInfoService;
import com.nowone.share.inter.RollbackEventInterService;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.share.inter.ShareModelInterService;
import com.nowone.share.inter.impl.DefaultShareEventHistoryInterService;
import com.nowone.share.persistence.ShareHistoryRepository;
import com.nowone.share.persistence.jpa.ShareHistoryJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import com.nowone.share.service.ShareHistoryService;
import com.nowone.share.service.impl.DefaultShareHistoryService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.sql.DataSource;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 임시 H2와 실제 검증/암호화/JPA 어댑터/서비스를 명시적으로 조립한다.
 * Boot·스캔·운영 YAML·시드·멀티테넌트를 사용하지 않으며 테스트 메서드에 트랜잭션을 붙이지 않는다.
 */
class SnsSignupTransactionTest {
    private AnnotationConfigApplicationContext context;
    private JdbcTemplate jdbcTemplate;
    private SnsInterService snsInterService;
    private Coordination coordination;

    @BeforeEach
    void openIsolatedJpaContext() {
        context = new AnnotationConfigApplicationContext(IsolatedJpaConfig.class);
        jdbcTemplate = new JdbcTemplate(context.getBean(DataSource.class));
        snsInterService = context.getBean(SnsInterService.class);
        coordination = context.getBean(Coordination.class);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        // 전체 도메인 스캔이 끼어들지 않았음을 실제 JPA metamodel로 확인한다.
        EntityManagerFactory entityManagerFactory = context.getBean("entityManagerFactory", EntityManagerFactory.class);
        assertEquals(
                List.of(
                        "AmRoleEntity",
                        "AmRoleSubjectEntity",
                        "HrUserEntity",
                        "LoginAlkEntity",
                        "LoginInUserEntity",
                        "LoginUserInfoEntity",
                        "ShareHistoryEntity"),
                entityManagerFactory.getMetamodel().getEntities().stream()
                        .map(entityType -> entityType.getName())
                        .sorted()
                        .toList());
    }

    @AfterEach
    void closeIsolatedJpaContext() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void commitsActualExternalSignupWithEncryptedEmailAndOrdinaryUserRole() {
        // 공개 가입 메서드의 최외곽 commit이 끝난 뒤 별도 JDBC 연결로 세 테이블의 실제 행을 읽는다.
        SnsUserInfo profile = profile("normal-signup", "normal@example.test");
        CmUserInfo userInfo = snsInterService.newSnsUser(null, profile);
        assertRows(1, 1, 1);
        assertEquals(userInfo.getOid(), ownerOf(profile));
        assertEquals(
                "EXTERNAL",
                jdbcTemplate.queryForObject(
                        "select user_division from now_hr_user where oid=?", String.class, userInfo.getOid()));
        assertEquals(
                "ACTIVE",
                jdbcTemplate.queryForObject(
                        "select user_status from now_hr_user where oid=?", String.class, userInfo.getOid()));
        assertEquals("USER", userInfo.getUserType());
        assertEquals(List.of("USER"), userInfo.getRoleList());
        assertFalse(userInfo.isAdminYn());
        String encryptedEmail = jdbcTemplate.queryForObject(
                "select user_email_enc from now_hr_user where oid=?", String.class, userInfo.getOid());
        String emailHash = jdbcTemplate.queryForObject(
                "select user_email_hash from now_hr_user where oid=?", String.class, userInfo.getOid());
        assertNotNull(encryptedEmail);
        assertFalse(encryptedEmail.isBlank());
        assertNotNull(emailHash);
        assertFalse(emailHash.isBlank());
        assertNotEquals(profile.getEmail(), encryptedEmail);
        byte[] decryptedEmail = context.getBean(StaticKeyCryptor.class).decrypt(encryptedEmail, EncodeType.BASE64URL);
        try {
            assertEquals(profile.getEmail(), new String(decryptedEmail, StandardCharsets.UTF_8));
        } finally {
            Arrays.fill(decryptedEmail, (byte) 0);
        }
        // 일반회원의 add 경로는 시스템 부서 관계나 사용자 meta 저장을 호출하지 않는다.
        verifyNoInteractions(context.getBean(HrGroupUserService.class), context.getBean(HrUserMetaService.class));
        System.out.println(
                "JPA_EVIDENCE signup HR=1 LOGIN=1 ALK=1 division=EXTERNAL status=ACTIVE role=USER encrypted=true");
    }

    /** 퇴직자의 기존 ID 등록을 일반 등록과 승인 없는 예외 등록 양쪽에서 차단한다. */
    @Test
    void deniesRetiredIdWhenExceptionWasNotApproved() {
        CmUserInfo retired = retiredUser("normal-retired");
        HrUser.DTO replacement = replacementFor(retired);
        HrUserInfoInterService hrUserInfoInterService = context.getBean(HrUserInfoInterService.class);

        assertThrows(CmException.class, () -> hrUserInfoInterService.add(replacement));
        assertThrows(CmException.class, () -> reuse(retired, "not-approved"));
        assertRows(1, 1, 1);
        assertEquals(retired.getUserId(), storedUserId("now_hr_user", retired.getOid()));
        assertEquals(retired.getUserId(), storedUserId("now_login_user_info", retired.getOid()));
    }

    /** 승인된 예외에서 새 OID를 사용하고 옛 계정과 인증 연결 및 원래 ID 감사 기록을 보존한다. */
    @Test
    void approvedReusePreservesOldOidAndLinks() throws Exception {
        CmUserInfo retired = retiredUser("approved-retired");
        approveReuse(retired, "approval-276");
        jdbcTemplate.update("insert into now_am_role (oid, role_id, role_name, role_cate, item_status) "
                + "values ('previous-role', 'previous-role', '옛 계정 권한', 'ADMIN', 'ENABLED')");
        jdbcTemplate.update(
                "insert into now_am_role_subject (oid, role_oid, subject_type, subject_oid, subject_name) "
                        + "values ('previous-owner', 'previous-role', 'USER', ?, '옛 계정')",
                retired.getOid());
        jdbcTemplate.update(
                "insert into now_share_history (oid, session_id, request_id, target_type, target_oid, action_type, hist_checksum) "
                        + "values ('previous-history', 'session', 'request', 'HrUser', ?, 'ADD', 'fixture')",
                retired.getOid());

        HrUser.DTO replacement = reuse(retired, "approval-276");

        assertRows(2, 2, 1);
        assertNotEquals(retired.getOid(), replacement.getOid());
        assertEquals(retired.getUserId(), storedUserId("now_hr_user", replacement.getOid()));
        assertEquals(retired.getUserId(), storedUserId("now_login_user_info", replacement.getOid()));
        assertNotEquals(retired.getUserId(), storedUserId("now_hr_user", retired.getOid()));
        assertEquals(
                storedUserId("now_hr_user", retired.getOid()), storedUserId("now_login_user_info", retired.getOid()));
        assertEquals(
                retired.getUserId(),
                jdbcTemplate.queryForObject(
                        "select del_user_id from now_hr_user where oid=?", String.class, retired.getOid()));
        assertEquals(retired.getOid(), jdbcTemplate.queryForObject("select user_oid from now_login_alk", String.class));
        assertEquals(
                retired.getOid(),
                jdbcTemplate.queryForObject("select subject_oid from now_am_role_subject", String.class));
        assertEquals(
                retired.getOid(),
                jdbcTemplate.queryForObject(
                        "select target_oid from now_share_history where oid='previous-history'", String.class));
        Map<String, Object> audit = jdbcTemplate.queryForMap(
                "select target_oid, hist_reason from now_share_history where action_type='ID_RELEASED'");
        assertEquals(retired.getOid(), audit.get("TARGET_OID"));
        assertEquals("approval-276", audit.get("HIST_REASON"));
        assertTrue(jdbcTemplate
                .queryForObject(
                        "select hist_before from now_share_history where action_type='ID_RELEASED'", String.class)
                .contains(retired.getUserId()));
        assertTrue(jdbcTemplate
                .queryForObject(
                        "select hist_after from now_share_history where action_type='ID_RELEASED'", String.class)
                .contains(replacement.getOid()));
        assertThrows(CmException.class, () -> reuse(retired, "approval-276"));
        assertRows(2, 2, 1);
    }

    /** 가입과 퇴직 전환 이벤트가 실제 계정에 반영되고 독립 잠금은 유지되는지 확인한다. */
    @Test
    void actualHrStatusTransitionSynchronizesLoginAccess() {
        CmUserInfo user = snsInterService.newSnsUser(null, profile("hr-access", "hr-access@example.test"));
        assertEquals(
                "Y",
                jdbcTemplate.queryForObject(
                        "select hr_access_yn from now_login_user_info where oid=?", String.class, user.getOid()));
        LoginInfoInterService loginInfo = context.getBean(LoginInfoInterService.class);
        String first = addBrowserConnection(loginInfo, user);
        String second = addBrowserConnection(loginInfo, user);
        assertEquals(2, loggedCount(user));
        jdbcTemplate.update("update now_login_user_info set locked_yn='Y' where oid=?", user.getOid());

        context.getBean(HrUserService.class)
                .edit(HrUser.DTO
                        .builder()
                        .oid(user.getOid())
                        .userStatus("OUT")
                        .updateUser("hr-operator")
                        .build());

        assertEquals(
                "N",
                jdbcTemplate.queryForObject(
                        "select hr_access_yn from now_login_user_info where oid=?", String.class, user.getOid()));
        assertEquals(
                "Y",
                jdbcTemplate.queryForObject(
                        "select locked_yn from now_login_user_info where oid=?", String.class, user.getOid()));
        assertTrue(loginInfo.getLoginInfo(first).isExpired());
        assertTrue(loginInfo.getLoginInfo(second).isExpired());
        assertEquals(0, loggedCount(user));
    }

    /** 접속 한 건의 반복 만료와 전체 만료가 저장된 활성 행 및 계정 집계에 같은 결과를 남긴다. */
    @Test
    void repeatedExpirationAndWholeAccountExpirationUpdateOnlyActiveConnections() throws Exception {
        CmUserInfo user = snsInterService.newSnsUser(null, profile("sessions", "sessions@example.test"));
        LoginInfoInterService loginInfo = context.getBean(LoginInfoInterService.class);
        String first = addBrowserConnection(loginInfo, user);
        String second = addBrowserConnection(loginInfo, user);
        assertEquals(2, loggedCount(user));
        jdbcTemplate.update("update now_login_in_user set expired_yn=null where oid=?", first);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Void> expireFirst = () -> {
            start.await(5, TimeUnit.SECONDS);
            loginInfo.expire(first, "LOGOUT", user.getOid());
            return null;
        };
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Void> firstAttempt = executor.submit(expireFirst);
            Future<Void> secondAttempt = executor.submit(expireFirst);
            firstAttempt.get(10, TimeUnit.SECONDS);
            secondAttempt.get(10, TimeUnit.SECONDS);
        }
        assertEquals(1, loggedCount(user));
        assertFalse(loginInfo.getLoginInfo(second).isExpired());
        loginInfo.expireAll("other-company", user.getOid(), "LOGOUT_ALL", user.getOid());
        assertEquals(1, loggedCount(user));
        loginInfo.expireAll("corpcompany0001", user.getOid(), "LOGOUT_ALL", user.getOid());
        loginInfo.expireAll("corpcompany0001", user.getOid(), "LOGOUT_ALL", user.getOid());
        assertEquals(0, loggedCount(user));
        assertTrue(loginInfo.getLoginInfo(second).isExpired());
        assertEquals("LOGOUT", loginInfo.getLoginInfo(first).getExpiredCause());
    }

    /** 휴직 이력 복원이 커밋된 경우에만 두 접속을 끝내고 계정 집계를 차감한다. */
    @Test
    void restoredHrStatusDoesNotLeaveSessionsActiveAndRollbackPreservesThem() {
        CmUserInfo user = snsInterService.newSnsUser(null, profile("restored-hr", "restored-hr@example.test"));
        LoginInfoInterService loginInfo = context.getBean(LoginInfoInterService.class);
        String first = addBrowserConnection(loginInfo, user);
        String second = addBrowserConnection(loginInfo, user);
        HrUser.Event restore = new HrUser.Event(
                HrUser.Event.ROLLBACK,
                HrUser.DTO
                        .builder()
                        .oid(user.getOid())
                        .userId("before-reinstatement")
                        .userStatus("LEAVE")
                        .itemStatus("DISABLED")
                        .build());
        HrUserEventListener listener = new HrUserEventListener(
                mock(EventHistoryService.class),
                context.getBean(SpringEventPublisher.class),
                context.getBean(HrUserRepository.class),
                mock(),
                mock());
        TransactionTemplate tx = new TransactionTemplate(context.getBean(JpaTransactionManager.class));

        tx.executeWithoutResult(status -> {
            listener.onRollback(restore);
            status.setRollbackOnly();
        });
        assertFalse(loginInfo.getLoginInfo(first).isExpired());
        assertFalse(loginInfo.getLoginInfo(second).isExpired());
        assertEquals(2, loggedCount(user));
        assertEquals(
                "ACTIVE",
                context.getBean(HrUserService.class).get(user.getOid()).getUserStatus());

        tx.executeWithoutResult(status -> listener.onRollback(restore));
        assertEquals(
                "LEAVE", context.getBean(HrUserService.class).get(user.getOid()).getUserStatus());

        HrUser.Event reactivate = new HrUser.Event(
                HrUser.Event.ROLLBACK,
                restore.getDto().toBuilder()
                        .userId(user.getUserId())
                        .userStatus("ACTIVE")
                        .itemStatus("ENABLED")
                        .build());
        tx.executeWithoutResult(status -> listener.onRollback(reactivate));
        assertEquals(
                "ACTIVE",
                context.getBean(HrUserService.class).get(user.getOid()).getUserStatus());
        assertTrue(loginInfo.getLoginInfo(first).isExpired());
        assertTrue(loginInfo.getLoginInfo(second).isExpired());
        assertEquals(0, loggedCount(user));
    }

    /** 직접 계정을 비활성화하면 보호 요청이 없더라도 기존 두 접속을 모두 만료시킨다. */
    @Test
    void accountDisableImmediatelyExpiresBothConnections() {
        CmUserInfo user = snsInterService.newSnsUser(null, profile("disable", "disable@example.test"));
        LoginInfoInterService loginInfo = context.getBean(LoginInfoInterService.class);
        String first = addBrowserConnection(loginInfo, user);
        String second = addBrowserConnection(loginInfo, user);
        context.getBean(LoginUserInfoService.class)
                .edit(LoginUserInfo.DTO
                        .builder()
                        .oid(user.getOid())
                        .itemStatus("DISABLED")
                        .build());
        assertTrue(loginInfo.getLoginInfo(first).isExpired());
        assertTrue(loginInfo.getLoginInfo(second).isExpired());
        assertEquals(0, loggedCount(user));
    }

    /** 회사 이동과 함께 비활성화하면 이전 회사의 접속도 만료시킨다. */
    @Test
    void accountDisableWithCompanyChangeExpiresPreviousConnections() {
        CmUserInfo user = snsInterService.newSnsUser(null, profile("transfer", "transfer@example.test"));
        LoginInfoInterService loginInfo = context.getBean(LoginInfoInterService.class);
        String first = addBrowserConnection(loginInfo, user);
        String second = addBrowserConnection(loginInfo, user);

        LoginUserInfo.DTO account = context.getBean(LoginUserInfoService.class)
                .edit(LoginUserInfo.DTO
                        .builder()
                        .oid(user.getOid())
                        .compOid("corpcompany0002")
                        .itemStatus("DISABLED")
                        .build());

        assertEquals("corpcompany0002", account.getCompOid());
        assertTrue(loginInfo.getLoginInfo(first).isExpired());
        assertTrue(loginInfo.getLoginInfo(second).isExpired());
        assertEquals(0, loggedCount(user));
    }

    private String addBrowserConnection(LoginInfoInterService loginInfo, CmUserInfo user) {
        return loginInfo
                .add(LoginInUser.DTO
                        .builder()
                        .userOid(user.getOid())
                        .compOid("corpcompany0001")
                        .clientOid("client0001")
                        .expiredYn("N")
                        .itemStatus("ENABLED")
                        .build())
                .getOid();
    }

    private int loggedCount(CmUserInfo user) {
        return jdbcTemplate.queryForObject(
                "select logged_count from now_login_user_info where oid=?", Integer.class, user.getOid());
    }

    /** 다른 회사 설정에서 같은 승인 번호를 제시해도 원래 계정의 ID를 이전할 수 없다. */
    @Test
    void approvalDoesNotCrossCompany() {
        CmUserInfo retired = retiredUser("other-company");
        approveReuse(retired, "company-only");

        assertThrows(
                CmException.class,
                () -> ScopedValue.where(
                                CmScopedHelper.CTX,
                                new CmRequestContext("reuse-request", "reuse-session", "another-company"))
                        .call(() -> context.getBean(RetiredAccountRegistrationInterService.class)
                                .register(retired.getOid(), "company-only", replacementFor(retired))));

        assertRows(1, 1, 1);
        assertEquals(retired.getUserId(), storedUserId("now_hr_user", retired.getOid()));
        assertEquals(retired.getUserId(), storedUserId("now_login_user_info", retired.getOid()));
    }

    /** 마지막 감사 저장이 DB에서 실패하면 먼저 저장한 ID 변경과 신규 계정을 모두 되돌린다. */
    @Test
    void auditFailureRollsBackIdReleaseAndNewAccount() {
        CmUserInfo retired = retiredUser("audit-failure");
        approveReuse(retired, "rollback-approval");
        jdbcTemplate.execute("alter table now_share_history add constraint ck_reuse_audit "
                + "check (action_type <> 'ID_RELEASED')");

        assertThrows(RuntimeException.class, () -> reuse(retired, "rollback-approval"));

        assertRows(1, 1, 1);
        assertEquals(retired.getUserId(), storedUserId("now_hr_user", retired.getOid()));
        assertEquals(retired.getUserId(), storedUserId("now_login_user_info", retired.getOid()));
        assertEquals(0, jdbcTemplate.queryForObject("select count(*) from now_share_history", Integer.class));
    }

    private CmUserInfo retiredUser(String subject) {
        CmUserInfo retired = snsInterService.newSnsUser(null, profile(subject, subject + "@example.test"));
        jdbcTemplate.update(
                "update now_hr_user set user_status='OUT', item_status='DISABLED' where oid=?", retired.getOid());
        return retired;
    }

    private HrUser.DTO replacementFor(CmUserInfo retired) {
        return HrUser.DTO
                .builder()
                .userId(retired.getUserId())
                .division("EXTERNAL")
                .userStatus("ACTIVE")
                .userName("새 사용자")
                .userEmail("new-owner@example.test")
                .build();
    }

    private void approveReuse(CmUserInfo retired, String approval) {
        when(context.getBean(ShareModelInterService.class).getConfig())
                .thenReturn(Map.of(
                        "account.retired-id-reuse.approvals",
                        JsonUtil.objectToString(Map.of(retired.getOid(), approval))));
    }

    private HrUser.DTO reuse(CmUserInfo retired, String approval) throws Exception {
        return ScopedValue.where(
                        CmScopedHelper.CTX, new CmRequestContext("reuse-request", "reuse-session", "corpcompany0001"))
                .call(() -> context.getBean(RetiredAccountRegistrationInterService.class)
                        .register(retired.getOid(), approval, replacementFor(retired)));
    }

    private String storedUserId(String table, String oid) {
        String query = "now_hr_user".equals(table)
                ? "select user_id from now_hr_user where oid=?"
                : "select user_id from now_login_user_info where oid=?";
        return jdbcTemplate.queryForObject(query, String.class, oid);
    }

    @Test
    void rejectsPreexistingOtherOwnerWithoutClaimingRollbackEvidence() {
        // 두 소유자의 정상 가입을 먼저 commit한다. 이 시나리오는 쓰기 전 사전 거부이며 롤백 입증이 아니다.
        SnsUserInfo firstProfile = profile("first-owner", "first@example.test");
        CmUserInfo first = snsInterService.newSnsUser(null, firstProfile);
        CmUserInfo second = snsInterService.newSnsUser(null, profile("second-owner", "second@example.test"));
        assertThrows(CmException.class, () -> snsInterService.newSnsUser(second.getOid(), firstProfile));
        assertRows(2, 2, 2);
        assertEquals(first.getOid(), ownerOf(firstProfile));
        System.out.println("JPA_EVIDENCE preflight-rejection HR=2 LOGIN=2 ALK=2 original-owner-preserved=true");
    }

    @Test
    void rollsBackAlreadyFlushedHrAndLoginWhenLateOwnerConflictIsCommitted() {
        // 메인 가입의 HR/Login을 실제 flush한 다음 독립 스레드/트랜잭션이 새 연결을 기존 소유자에게 commit한다.
        CmUserInfo seed = snsInterService.newSnsUser(null, profile("seed-owner", "seed@example.test"));
        SnsUserInfo incoming = profile("late-signup", "late@example.test");
        AtomicReference<String> rolledBackOid = new AtomicReference<>();
        AtomicInteger flushedRows = new AtomicInteger();
        EntityManager entityManager = context.getBean("entityManager", EntityManager.class);
        LoginUserInterService actualInterService =
                context.getBean("actualLoginUserInterService", LoginUserInterService.class);
        coordination.beforeRegistration.set(connection -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            rolledBackOid.set(connection.getUserOid());
            entityManager.flush();
            long hrRows = entityManager
                    .createQuery("select count(u) from HrUserEntity u where u.oid=:oid", Long.class)
                    .setParameter("oid", connection.getUserOid())
                    .getSingleResult();
            long loginRows = entityManager
                    .createQuery("select count(u) from LoginUserInfoEntity u where u.oid=:oid", Long.class)
                    .setParameter("oid", connection.getUserOid())
                    .getSingleResult();
            assertEquals(1L, hrRows);
            assertEquals(1L, loginRows);
            flushedRows.set((int) (hrRows + loginRows));
            LoginAlk.DTO competingConnection =
                    connection.toBuilder().userOid(seed.getOid()).build();
            coordination.await(coordination.executorService.submit(
                    () -> actualInterService.registerAlkIfAbsent(competingConnection)));
        });
        assertThrows(CmException.class, () -> snsInterService.newSnsUser(null, incoming));
        assertEquals(2, flushedRows.get());
        assertNotNull(rolledBackOid.get());
        assertRows(1, 1, 2);
        assertEquals(
                0L,
                jdbcTemplate.queryForObject(
                        "select count(*) from now_hr_user where oid=?", Long.class, rolledBackOid.get()));
        assertEquals(
                0L,
                jdbcTemplate.queryForObject(
                        "select count(*) from now_login_user_info where oid=?", Long.class, rolledBackOid.get()));
        assertEquals(seed.getOid(), ownerOf(incoming));
        System.out.println(
                "JPA_EVIDENCE late-conflict flushed-main-HR=1 flushed-main-LOGIN=1 final-HR=1 final-LOGIN=1 final-ALK=2 main-HR=0 main-LOGIN=0");
    }

    @Test
    void uniqueRaceHasOneCommittedWinnerAndOneActualSqlConstraintFailure() {
        // 사전 조회 진입이 아니라 실제 repository.getFirst()가 양쪽 모두 null을 반환한 직후 barrier를 건다.
        CmUserInfo first = snsInterService.newSnsUser(null, profile("race-owner-one", "race-one@example.test"));
        CmUserInfo second = snsInterService.newSnsUser(null, profile("race-owner-two", "race-two@example.test"));
        SnsUserInfo racingProfile = profile("racing-link", "racing@example.test");
        String key = snsInterService.hashCode(racingProfile.getSubject());
        LoginUserInterService loginUserInterService = context.getBean(LoginUserInterService.class);
        coordination.raceBarrier = new CyclicBarrier(2);
        List<Future<Outcome>> futures = List.of(
                coordination.executorService.submit(attempt(loginUserInterService, connection(first.getOid(), key))),
                coordination.executorService.submit(attempt(loginUserInterService, connection(second.getOid(), key))));
        Outcome firstOutcome = coordination.await(futures.get(0));
        Outcome secondOutcome = coordination.await(futures.get(1));
        coordination.raceBarrier = null;
        assertEquals(2, coordination.actualNullReads.get());
        assertEquals(1, (firstOutcome.failure() == null ? 1 : 0) + (secondOutcome.failure() == null ? 1 : 0));
        Outcome loser = firstOutcome.failure() == null ? secondOutcome : firstOutcome;
        Outcome winner = firstOutcome.failure() == null ? firstOutcome : secondOutcome;
        assertTrue(hasSqlState(loser.failure(), "23505"), "논리 owner 충돌이 아니라 실제 DB unique 오류여야 합니다.");
        assertRows(2, 2, 3);
        assertEquals(
                1L,
                jdbcTemplate.queryForObject(
                        "select count(*) from now_login_alk where alk_type='SNS' and alk_site='fixture' and alk_id=?",
                        Long.class,
                        key));
        assertEquals(winner.owner(), ownerOf(racingProfile));
        System.out.println(
                "JPA_EVIDENCE unique-race actual-null-reads=2 winners=1 unique-losers=1 SQLState=23505 HR=2 LOGIN=2 ALK=3 loser="
                        + loser.failure().getClass().getSimpleName());
    }

    @Test
    void sequentialSameOwnerRegistrationKeepsOriginalConnectionUnchanged() {
        // 동일 소유자의 순차 중복만 멱등 성공을 보장한다. 기존 OID/설명을 입력 값으로 덮어쓰지 않는다.
        SnsUserInfo profile = profile("idempotent-owner", "idempotent@example.test");
        CmUserInfo userInfo = snsInterService.newSnsUser(null, profile);
        String key = snsInterService.hashCode(profile.getSubject());
        String originalOid =
                jdbcTemplate.queryForObject("select oid from now_login_alk where alk_id=?", String.class, key);
        LoginAlkService loginAlkService = context.getBean(LoginAlkService.class);
        LoginAlk.DTO existing = loginAlkService.addIfAbsent(connection(userInfo.getOid(), key).toBuilder()
                .oid("ignored-caller-oid")
                .alkNote("must-not-overwrite")
                .build());
        assertEquals(originalOid, existing.getOid());
        assertRows(1, 1, 1);
        assertEquals(
                originalOid,
                jdbcTemplate.queryForObject("select oid from now_login_alk where alk_id=?", String.class, key));
        assertEquals(
                0L,
                jdbcTemplate.queryForObject(
                        "select count(*) from now_login_alk where alk_note='must-not-overwrite'", Long.class));
        System.out.println("JPA_EVIDENCE sequential-idempotence HR=1 LOGIN=1 ALK=1 original-oid-preserved=true");
    }

    private Callable<Outcome> attempt(LoginUserInterService loginUserInterService, LoginAlk.DTO connection) {
        return () -> {
            try {
                loginUserInterService.registerAlkIfAbsent(connection);
                return new Outcome(connection.getUserOid(), null);
            } catch (RuntimeException failure) {
                return new Outcome(connection.getUserOid(), failure);
            }
        };
    }

    private boolean hasSqlState(Throwable failure, String expected) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && expected.equals(sqlException.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    private void assertRows(long hr, long login, long alk) {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(hr, jdbcTemplate.queryForObject("select count(*) from now_hr_user", Long.class));
        assertEquals(login, jdbcTemplate.queryForObject("select count(*) from now_login_user_info", Long.class));
        assertEquals(alk, jdbcTemplate.queryForObject("select count(*) from now_login_alk", Long.class));
    }

    private String ownerOf(SnsUserInfo profile) {
        return jdbcTemplate.queryForObject(
                "select user_oid from now_login_alk where alk_type='SNS' and alk_site='fixture' and alk_id=?",
                String.class,
                snsInterService.hashCode(profile.getSubject()));
    }

    private SnsUserInfo profile(String subject, String email) {
        return new SnsUserInfo("fixture", Map.of(), subject, email, "일반 회원");
    }

    private LoginAlk.DTO connection(String owner, String key) {
        return LoginAlk.DTO
                .builder()
                .compOid("corpcompany0001")
                .alkType("SNS")
                .alkSite("fixture")
                .alkId(key)
                .userOid(owner)
                .build();
    }

    private record Outcome(String owner, RuntimeException failure) {}

    /** 메서드 반환/쿼리 결과는 바꾸지 않고 실제 호출의 실행 순서만 제어하는 테스트 전용 관찰 장치. */
    static final class Coordination implements AutoCloseable {
        private final ThreadLocal<Boolean> registrationPhase = ThreadLocal.withInitial(() -> false);
        private final AtomicReference<Consumer<LoginAlk.DTO>> beforeRegistration = new AtomicReference<>();
        private final AtomicInteger actualNullReads = new AtomicInteger();
        private final ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor();
        private volatile CyclicBarrier raceBarrier;

        private Object register(MethodInvocation invocation) throws Throwable {
            if (!"registerAlkIfAbsent".equals(invocation.getMethod().getName())) {
                return invocation.proceed();
            }
            Consumer<LoginAlk.DTO> before = beforeRegistration.getAndSet(null);
            if (before != null) {
                before.accept((LoginAlk.DTO) invocation.getArguments()[0]);
            }
            boolean previous = registrationPhase.get();
            registrationPhase.set(true);
            try {
                return invocation.proceed();
            } finally {
                if (previous) {
                    registrationPhase.set(true);
                } else {
                    registrationPhase.remove();
                }
            }
        }

        private Object repository(MethodInvocation invocation) throws Throwable {
            Object actualResult = invocation.proceed();
            CyclicBarrier barrier = raceBarrier;
            if ("getFirst".equals(invocation.getMethod().getName())
                    && actualResult == null
                    && registrationPhase.get()
                    && barrier != null) {
                actualNullReads.incrementAndGet();
                barrier.await(15, TimeUnit.SECONDS);
            }
            return actualResult;
        }

        private <T> T await(Future<T> future) {
            try {
                return future.get(30, TimeUnit.SECONDS);
            } catch (Exception e) {
                future.cancel(true);
                throw new AssertionError("격리 JPA 실행 순서 제어 실패", e);
            }
        }

        @Override
        public void close() throws InterruptedException {
            executorService.shutdownNow();
            assertTrue(executorService.awaitTermination(15, TimeUnit.SECONDS));
            registrationPhase.remove();
        }
    }

    /** 실제 데이터 경로를 캐시로 가리지 않기 위한 명시적 no-op 캐시. 저장/매핑/암호화 대역이 아니다. */
    static final class NoCache<T> implements CmSolidCache<T> {
        @Override
        public void put(String key, T value) {}

        @Override
        public Optional<T> get(String key) {
            return Optional.empty();
        }

        @Override
        public void remove(String key) {}

        @Override
        public void clear() {}

        @Override
        public void cleanUp() {}

        @Override
        public void put(String key, T value, long seconds) {}

        @Override
        public void put(String key, T value, String group) {}

        @Override
        public void put(String key, T value, long seconds, String group) {}
    }

    /** 운영 자동구성 없이 검증 대상 엔티티와 필요한 실제 경계를 명시적으로 조립한다. */
    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement(proxyTargetClass = true)
    static class IsolatedJpaConfig {
        @Bean(destroyMethod = "shutdown")
        EmbeddedDatabase dataSource() {
            return new EmbeddedDatabaseBuilder()
                    .generateUniqueName(true)
                    .setType(EmbeddedDatabaseType.H2)
                    .build();
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            // Login 엔티티는 기존 implementation 의존성으로 runtime에만 공개되므로 공식 FQCN 문자열 API를 쓴다.
            factory.setManagedTypes(PersistenceManagedTypes.of(
                    AmRoleEntity.class.getName(),
                    AmRoleSubjectEntity.class.getName(),
                    HrUserEntity.class.getName(),
                    ShareHistoryEntity.class.getName(),
                    "com.nowone.login.persistence.jpa.entity.LoginUserInfoEntity",
                    "com.nowone.login.persistence.jpa.entity.LoginInUserEntity",
                    "com.nowone.login.persistence.jpa.entity.LoginAlkEntity"));
            factory.setJpaPropertyMap(Map.of(
                    "hibernate.hbm2ddl.auto",
                    "create-drop",
                    "hibernate.hbm2ddl.halt_on_error",
                    "true",
                    "hibernate.show_sql",
                    "false"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }

        @Bean
        EntityManager entityManager(EntityManagerFactory entityManagerFactory) {
            return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        }

        @Bean
        ModelMapper modelMapper() {
            return new ModelMapper();
        }

        @Bean
        IdGenerator idGenerator() {
            return new DefaultIdGenerator();
        }

        @Bean
        CryptoService cryptoService() {
            return new BouncyCastleCryptoService();
        }

        @Bean
        Coordination coordination() {
            return new Coordination();
        }

        @Bean
        StaticKeyCryptor staticKeyCryptor(CryptoService cryptoService) {
            // 테스트 런타임에만 생성한 AES-256 키다. 운영 CryptoConfig/설정 복호화는 사용하지 않는다.
            return new DefaultStaticKeyCryptor(
                    cryptoService,
                    new PropertyStaticKey(CryptoEnum.BLOCK_AES_GCM_NOPAD, cryptoService.getRandomByte(32)));
        }

        @Bean
        PasswordEncoderFactory passwordEncoderFactory(CryptoService cryptoService) {
            return new DefaultPasswordEncoderFactory(new DefaultPasswordEncoder(cryptoService));
        }

        @Bean
        SpringEventPublisher springEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
            // 실제 발행기는 사용하되 이 컨텍스트에는 업무 이벤트 리스너를 등록하지 않는다.
            return new SpringEventPublisher(applicationEventPublisher);
        }

        @Bean
        HrUserValidator hrUserValidator() {
            return new HrUserValidator();
        }

        @Bean
        HrUserJPARepository hrUserJPARepository(EntityManager entityManager) {
            return new JpaRepositoryFactory(entityManager).getRepository(HrUserJPARepository.class);
        }

        @Bean
        LoginUserInfoJPARepository loginUserInfoJPARepository(EntityManager entityManager) {
            return new JpaRepositoryFactory(entityManager).getRepository(LoginUserInfoJPARepository.class);
        }

        @Bean
        LoginAlkJPARepository loginAlkJPARepository(EntityManager entityManager) {
            return new JpaRepositoryFactory(entityManager).getRepository(LoginAlkJPARepository.class);
        }

        @Bean
        HrUserJPAdapterRepository hrUserJPAdapterRepository(
                HrUserJPARepository hrUserJPARepository,
                EntityManager entityManager,
                ModelMapper modelMapper,
                IdGenerator idGenerator,
                StaticKeyCryptor staticKeyCryptor,
                CryptoService cryptoService) {
            return new HrUserJPAdapterRepository(
                    hrUserJPARepository, entityManager, modelMapper, idGenerator, staticKeyCryptor, cryptoService);
        }

        @Bean
        LoginUserInfoJPAdapterRepository loginUserInfoJPAdapterRepository(
                LoginUserInfoJPARepository loginUserInfoJPARepository,
                EntityManager entityManager,
                ModelMapper modelMapper,
                IdGenerator idGenerator) {
            return new LoginUserInfoJPAdapterRepository(
                    loginUserInfoJPARepository, entityManager, modelMapper, idGenerator);
        }

        @Bean
        LoginAlkJPAdapterRepository loginAlkJPAdapterRepository(
                LoginAlkJPARepository loginAlkJPARepository,
                EntityManager entityManager,
                ModelMapper modelMapper,
                IdGenerator idGenerator) {
            return new LoginAlkJPAdapterRepository(loginAlkJPARepository, entityManager, modelMapper, idGenerator);
        }

        @Bean
        @Primary
        LoginAlkRepository coordinatedLoginAlkRepository(
                @Qualifier("loginAlkJPAdapterRepository") LoginAlkRepository loginAlkRepository,
                Coordination coordination) {
            ProxyFactory proxyFactory = new ProxyFactory(loginAlkRepository);
            proxyFactory.setInterfaces(LoginAlkRepository.class);
            proxyFactory.addAdvice((MethodInterceptor) coordination::repository);
            return (LoginAlkRepository) proxyFactory.getProxy();
        }

        @Bean
        DefaultLoginAlkService loginAlkService(IdGenerator idGenerator, LoginAlkRepository loginAlkRepository) {
            return new DefaultLoginAlkService(idGenerator, loginAlkRepository);
        }

        @Bean
        LoginInUserRepository loginInUserRepository(
                IdGenerator idGenerator, EntityManager entityManager, ModelMapper modelMapper) {
            LoginInUserJPARepository jpa =
                    new JpaRepositoryFactory(entityManager).getRepository(LoginInUserJPARepository.class);
            return new LoginInUserJPAdapterRepository(jpa, entityManager, modelMapper, idGenerator);
        }

        @Bean
        LoginInUserService loginInUserService(IdGenerator idGenerator, LoginInUserRepository repository) {
            return new DefaultLoginInUserService(idGenerator, repository);
        }

        @Bean
        LoginInfoInterService loginInfoInterService(
                LoginInUserService loginInUserService, LoginUserInfoService loginUserInfoService) {
            return new DefaultLoginInfoInterService(loginInUserService, loginUserInfoService);
        }

        @Bean
        DefaultLoginUserInfoService loginUserInfoService(
                IdGenerator idGenerator,
                LoginUserInfoRepository loginUserInfoRepository,
                PasswordEncoderFactory passwordEncoderFactory,
                LoginInUserRepository loginInUserRepository) {
            return new DefaultLoginUserInfoService(
                    idGenerator, loginUserInfoRepository, passwordEncoderFactory, loginInUserRepository);
        }

        @Bean
        DefaultLoginUserInterService actualLoginUserInterService(
                LoginUserInfoService loginUserInfoService, LoginAlkService loginAlkService) {
            return new DefaultLoginUserInterService(loginUserInfoService, loginAlkService);
        }

        @Bean
        @Primary
        LoginUserInterService coordinatedLoginUserInterService(
                @Qualifier("actualLoginUserInterService") LoginUserInterService loginUserInterService,
                Coordination coordination) {
            ProxyFactory proxyFactory = new ProxyFactory(loginUserInterService);
            proxyFactory.setInterfaces(LoginUserInterService.class);
            proxyFactory.addAdvice((MethodInterceptor) coordination::register);
            return (LoginUserInterService) proxyFactory.getProxy();
        }

        @Bean
        HrGroupUserService hrGroupUserService() {
            // EXTERNAL add에서 사용되지 않는 시스템 부서 협력자만 대역을 허용한다.
            return mock(HrGroupUserService.class);
        }

        @Bean
        HrUserMetaService hrUserMetaService() {
            // 이 테스트는 meta 엔티티를 매핑하지 않는다. 부수 조회용 빈 목록만 제공한다.
            HrUserMetaService hrUserMetaService = mock(HrUserMetaService.class);
            when(hrUserMetaService.listUser(anyString())).thenReturn(List.of());
            return hrUserMetaService;
        }

        @Bean
        DefaultHrUserService hrUserService(
                IdGenerator idGenerator,
                HrUserRepository hrUserRepository,
                SpringEventPublisher springEventPublisher,
                HrUserValidator hrUserValidator,
                HrGroupUserService hrGroupUserService) {
            return new DefaultHrUserService(
                    idGenerator, hrUserRepository, springEventPublisher, hrUserValidator, hrGroupUserService);
        }

        @Bean
        DefaultHrUserInfoInterService hrUserInfoInterService(
                HrUserService hrUserService, HrUserMetaService hrUserMetaService, StaticKeyCryptor staticKeyCryptor) {
            return new DefaultHrUserInfoInterService(
                    hrUserService, hrUserMetaService, new NoCache<HrUser.DTO>(), new StringCmCache(), staticKeyCryptor);
        }

        @Bean
        DefaultUserInfoInterService userInfoInterService(HrUserInfoInterService hrUserInfoInterService) {
            return new DefaultUserInfoInterService(hrUserInfoInterService);
        }

        @Bean
        ShareModelInterService shareModelInterService() {
            return mock(ShareModelInterService.class);
        }

        @Bean
        ConfigInterService configInterService(ShareModelInterService shareModelInterService) {
            return new DefaultConfigInterService(shareModelInterService);
        }

        @Bean
        ShareHistoryRepository shareHistoryRepository(
                EntityManager entityManager, ModelMapper modelMapper, IdGenerator idGenerator) {
            ShareHistoryJPARepository jpaRepository =
                    new JpaRepositoryFactory(entityManager).getRepository(ShareHistoryJPARepository.class);
            return new ShareHistoryJPAdapterRepository(jpaRepository, entityManager, modelMapper, idGenerator);
        }

        @Bean
        ShareHistoryService shareHistoryService(IdGenerator idGenerator, ShareHistoryRepository repository) {
            return new DefaultShareHistoryService(idGenerator, repository, mock(RollbackEventInterService.class));
        }

        @Bean
        ShareEventHistoryInterService shareEventHistoryInterService(ShareHistoryService shareHistoryService) {
            return new DefaultShareEventHistoryInterService(shareHistoryService);
        }

        @Bean
        DefaultRetiredAccountRegistrationInterService retiredAccountRegistrationInterService(
                ConfigInterService configInterService,
                HrUserInfoInterService hrUserInfoInterService,
                LoginUserInterService loginUserInterService,
                ShareEventHistoryInterService shareEventHistoryInterService) {
            return new DefaultRetiredAccountRegistrationInterService(
                    configInterService, hrUserInfoInterService, loginUserInterService, shareEventHistoryInterService);
        }

        @Bean
        HrLoginAccessListener hrLoginAccessListener(
                LoginUserInterService loginUserInterService, LoginInfoInterService loginInfoInterService) {
            return new HrLoginAccessListener(loginUserInterService, loginInfoInterService);
        }

        @Bean
        DefaultSnsInterService snsInterService(
                UserInfoInterService userInfoInterService,
                LoginUserInterService loginUserInterService,
                CryptoService cryptoService) {
            return new DefaultSnsInterService(userInfoInterService, loginUserInterService, cryptoService);
        }
    }
}
