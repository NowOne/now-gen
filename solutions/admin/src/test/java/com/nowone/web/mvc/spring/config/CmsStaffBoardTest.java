package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class CmsStaffBoardTest {
    /** 실제 부서 선택과 두 종류의 독자 설정을 저장하고 다시 열어 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_SITE_BROWSER", matches = "true")
    void staffSettings(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            JdbcTemplate db = data.jdbc();
            db.update("update now_hr_user set user_division='EMPLOYEE' where oid='e2eMember1'");
            db.update(
                    "insert into now_am_role_subject(oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,insert_user,insert_time,update_user,update_time) values ('staffRole','roleoid0002','USER','e2eMember1','연구원 1',0,4102441199000,'sysuseroid',1,'sysuseroid',1)");
            CmsSiteTest.browser(data, directory, "cms-staff-board");
            String oid =
                    db.queryForObject("select oid from now_cms_board where board_name like '사내 시험 %'", String.class);
            CmsStaffAccess access = data.bean(CmsStaffAccess.class);
            String company = "corpcompany0001";
            String userId = db.queryForObject("select user_id from now_hr_user where oid='e2eMember1'", String.class);
            CmUserInfo employee = CmUserInfo.builder()
                    .oid("e2eMember1")
                    .userId(userId)
                    .compOid(company)
                    .build();
            SecurityUserDetails details = new SecurityUserDetails(employee, "", List.of());
            try {
                SecurityContextHolder.getContext()
                        .setAuthentication(new UsernamePasswordAuthenticationToken(details, "", List.of()));
                CmRequestContext request =
                        new CmRequestContext("cms-staff", "fixture", company, CmConst.Tenant.NO_SCHEMA);
                ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
                    assertEquals(new CmsStaffAccess.Rights(true, false, true), access.rights(oid));
                    assertEquals("e2eMember1", access.requireCreate(oid, CmsStaffAccess.Item.REPLY));
                    db.update(
                            "update now_cms_board set board_type='STAFF_DEPT',dept_oid='deptoid0002' where oid=?", oid);
                    assertTrue(access.rights(oid).read());
                    assertEquals(
                            1,
                            db.update(
                                    "update now_hr_group_user set group_oid='deptoid0004' where user_oid='e2eMember1' and group_oid='deptoid0002' and org_yn='Y'"));
                    db.update("update now_hr_user set dept_oid='deptoid0004' where oid='e2eMember1'");
                    assertFalse(access.rights(oid).read());
                    db.update("update now_cms_board set dept_oid='deptoid0003' where oid=?", oid);
                    assertTrue(access.rights(oid).read());
                    assertEquals(
                            1,
                            db.update(
                                    "update now_hr_group_user set end_time=start_time+1 where user_oid='e2eMember1' and group_oid='deptoid0003' and org_yn='N'"));
                    assertFalse(access.rights(oid).read());
                    db.update("update now_cms_board set board_type='STAFF',dept_oid=null where oid=?", oid);
                    assertTrue(access.rights(oid).read());
                    db.update("update now_hr_user set user_status='INACTIVE' where oid='e2eMember1'");
                    assertFalse(access.rights(oid).read());
                });
            } finally {
                SecurityContextHolder.clearContext();
            }
        }
    }
}
