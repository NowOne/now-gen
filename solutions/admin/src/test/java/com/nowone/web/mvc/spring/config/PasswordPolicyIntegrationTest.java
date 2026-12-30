package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.inter.PasswordInterService;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class PasswordPolicyIntegrationTest {

    /** 두 회사의 직접 입력 정책과 거부 시 기존 해시 보존을 확인하고 회사 최소 길이보다 짧은 난수도 자동 초기화로 저장한다. */
    @Test
    void appliesPlatformAndTargetCompanyPoliciesBeforeDatabaseWrite(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.TENANT)) {
            CompanyIsolationTest.prepareCompanies(data.jdbc());
            data.password("corpcompany0001", "sysuseroid");
            JdbcTemplate jdbc = data.jdbc();
            jdbc.update("update E2E_A.now_share_config set config_value='6' where config_id='password.min.length'");
            jdbc.update("update E2E_B.now_share_config set config_value='21' where config_id='password.min.length'");
            jdbc.update("""
                    insert into E2E_B.now_share_config
                    (oid, group_oid, config_id, config_value, config_info, item_status, config_title,
                     insert_time, insert_user, update_time, update_user)
                    select 'passwordHrLinkedLength', group_oid, 'password.min.length.hr-linked', '23',
                           config_info, item_status, config_title, insert_time, insert_user, update_time, update_user
                    from E2E_B.now_share_config where oid='config0016'
                    """);
            jdbc.update("update now_login_user_info set hr_linked_yn='N' where oid='sysuseroid'");
            jdbc.update("update now_login_user_info set hr_linked_yn='Y' where oid='e2eCompanyB'");

            PasswordInterService passwords = data.bean(PasswordInterService.class);
            PasswordGenCmAction generator = data.bean(PasswordGenCmAction.class);
            TransactionTemplate transaction = new TransactionTemplate(data.bean(PlatformTransactionManager.class));

            ScopedValue.where(
                            CmScopedHelper.CTX, new CmRequestContext("policy-a", "session", "corpcompany0001", "E2E_A"))
                    .run(() -> checkPolicy(passwords, transaction, "sysuseroid", 10));
            ScopedValue.where(
                            CmScopedHelper.CTX, new CmRequestContext("policy-b", "session", "corpcompany0002", "E2E_B"))
                    .run(() -> {
                        checkPolicy(passwords, transaction, "e2eCompanyB", 23);
                        char[] generated = generator.perform(CmDataMap.builder()
                                .attr("type", "random")
                                .attr("oid", "e2eCompanyB")
                                .build());
                        try {
                            assertEquals(20, generated.length);
                            assertThrows(
                                    CmException.class,
                                    () -> transaction.executeWithoutResult(status -> passwords.initPassword(
                                            "e2eCompanyB", generated.clone(), "sysuseroid", true)));
                            transaction.executeWithoutResult(
                                    status -> passwords.initPassword("e2eCompanyB", generated, "sysuseroid", false));
                            assertTrue(passwords.checkPassword("e2eCompanyB", generated));
                        } finally {
                            ClrUtil.clear(generated);
                        }
                    });
        }
    }

    private void checkPolicy(
            PasswordInterService passwords, TransactionTemplate transaction, String account, int minimum) {
        char[] accepted = candidate(minimum);
        char[] rejected = candidate(minimum - 1);
        char[] next = candidate(minimum + 1);
        try {
            transaction.executeWithoutResult(status -> passwords.initPassword(account, accepted, "sysuseroid", true));
            assertTrue(passwords.checkPassword(account, accepted.clone()));

            assertThrows(
                    CmException.class,
                    () -> transaction.executeWithoutResult(
                            status -> passwords.initPassword(account, rejected, "sysuseroid", true)));
            assertTrue(passwords.checkPassword(account, accepted.clone()));
            assertFalse(passwords.checkPassword(account, rejected.clone()));

            assertThrows(
                    CmException.class,
                    () -> transaction.executeWithoutResult(
                            status -> passwords.changePassword(account, accepted.clone(), rejected.clone())));
            assertTrue(passwords.checkPassword(account, accepted.clone()));
            transaction.executeWithoutResult(
                    status -> passwords.changePassword(account, accepted.clone(), next.clone()));
            assertTrue(passwords.checkPassword(account, next.clone()));
            assertFalse(passwords.checkPassword(account, accepted.clone()));
        } finally {
            ClrUtil.clear(accepted);
            ClrUtil.clear(rejected);
            ClrUtil.clear(next);
        }
    }

    private char[] candidate(int length) {
        char[] value = new char[length];
        for (int i = 0; i < length; i++) {
            value[i] = (char) ('a' + i % 26);
        }
        value[1] = 'B';
        value[2] = '2';
        value[3] = '!';
        return value;
    }
}
