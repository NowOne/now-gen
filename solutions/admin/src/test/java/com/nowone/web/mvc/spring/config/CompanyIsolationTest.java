package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.inter.impl.DefaultAmAccessChecker;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.tree.CmPathNode;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNode;
import com.nowone.cms.service.CmsContentService;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.share.service.ShareGroupService;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

class CompanyIsolationTest {
    /** 서로 다른 기본 Client로 같은 DB를 열면 등록 앱만 허용하며 미등록 앱으로의 요청은 거부한다. */
    @Test
    void validatesConfiguredClientAgainstRealRegistry(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR, E2eData.Scenario.TENANT)) {
            CmClientResolver first = data.bean(CmClientResolver.class);
            assertEquals("client0001", first.require("sysuseroid", null));
            assertNull(first.resolve("sysuseroid", "missing"));
            assertNull(first.resolve("sysuseroid", "e2eDisabled"));
            assertNull(first.resolve("sysuseroid", "clientExtra"));
            prepareSecondClient(data.jdbc());
            try (ConfigurableApplicationContext second = data.secondClient(directory.resolve("second"))) {
                CmClientResolver other = second.getBean(CmClientResolver.class);
                assertEquals("clientExtra", other.require("sysuseroid", null));
                assertEquals("client0001", first.require("sysuseroid", null));
                assertNull(other.resolve("sysuseroid", "missing"));
            }
        }
    }

    /** 같은 회사 계정에서 두 Client를 번갈아 사용해도 현재 앱의 메뉴와 회사별 콘텐츠만 조회한다. */
    @Test
    void separatesMenusAndContentOnRepeatedLogins(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR, E2eData.Scenario.TENANT)) {
            prepareSecondClient(data.jdbc());
            prepareCompanies(data.jdbc());
            checkCompany(data, "bandisso", "corpcompany0001", "E2E_A", "회사 A 공지", "onlyB");
            // 원본만 바꾼 뒤 B를 거쳐 A의 같은 앱을 다시 읽어 실제 캐시 적중과 무효화를 구분한다.
            assertEquals(
                    1,
                    data.jdbc().update("update E2E_A.now_am_resource set res_name='변경' where oid='E2E_Aclient0001'"));
            checkCompany(data, "companyb", "corpcompany0002", "E2E_B", "회사 B 공지", "onlyA");
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("cached", "admin", "corpcompany0001", "E2E_A"))
                    .run(() -> {
                        MenuNodeService menus = data.bean(MenuNodeService.class);
                        Map<String, Object> params = Map.of("userOid", "sysuseroid", "clientOid", "client0001");
                        assertTrue(menus.getList(params).stream()
                                .anyMatch(node -> "E2E_Aclient0001".equals(node.getTitle())));
                        data.bean(AmCacheInvalidationService.class)
                                .invalidateMenuListCacheByUserOids(List.of("sysuseroid"));
                        assertTrue(menus.getList(params).stream().anyMatch(node -> "변경".equals(node.getTitle())));
                    });
            data.jdbc()
                    .update("update E2E_A.now_am_resource set res_name='E2E_Aclient0001' where oid='E2E_Aclient0001'");
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("clear", "admin", "corpcompany0001", "E2E_A"))
                    .run(() -> data.bean(AmCacheInvalidationService.class).invalidateMenuListCache());
            checkCompany(data, "bandisso", "corpcompany0001", "E2E_A", "회사 A 공지", "onlyB");
        }
    }

    static void prepareSecondClient(JdbcTemplate jdbc) {
        jdbc.update("""
                    insert into now_ct_client (oid,comp_oid,group_oid,client_id,client_name,client_app,client_secret,
                        grant_types,check_uri_yn,check_user_yn,check_ip_yn,two_factor_yn,item_status,start_time,end_time,
                        client_valid_time,insert_user,insert_time,update_user,update_time)
                    select 'clientExtra',comp_oid,group_oid,'extra','두 번째 앱',client_app,random_uuid(),
                        grant_types,check_uri_yn,check_user_yn,check_ip_yn,two_factor_yn,item_status,start_time,end_time,
                        client_valid_time,insert_user,insert_time,update_user,update_time
                    from now_ct_client where oid='client0001'
                    """);
    }

    private void checkCompany(E2eData data, String loginId, String company, String schema, String title, String other) {
        Login.Info account = data.bean(LoginInterService.class)
                .validateUser(Login.Request.builder()
                        .info(Login.Info.builder().userId(loginId).build())
                        .build())
                .getInfo();
        assertEquals(company, account.getCompOid());
        String resolved = data.bean(SchemaInterService.class).get(account.getCompOid(), null);
        assertEquals(schema, resolved);
        CmRequestContext request = new CmRequestContext("company", loginId, account.getCompOid(), resolved);
        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
            CmsContentService cmsContentService = data.bean(CmsContentService.class);
            assertEquals(title, cmsContentService.get("sameNotice").getCntTitle());
            assertNull(cmsContentService.get(other));
            MenuNodeService menuNodeService = data.bean(MenuNodeService.class);
            for (String client : List.of("client0001", "clientExtra", "client0001")) {
                List<String> menus =
                        menuNodeService.getList(Map.of("userOid", account.getUserOid(), "clientOid", client)).stream()
                                .map(PathNode::getTitle)
                                .toList();
                assertTrue(menus.contains(schema + client));
                assertFalse(menus.contains(schema + (client.equals("client0001") ? "clientExtra" : "client0001")));
            }
        });
        assertNull(CmScopedHelper.ctx());
        assertEquals("PUBLIC", data.jdbc().queryForObject("select current_schema", String.class));
    }

    static void prepareCompanies(JdbcTemplate jdbc) {
        // 전역 로그인과 회사 원장은 중앙 테이블을 가리키고 업무 테이블은 회사마다 독립적으로 만든다.
        List<String> tables = jdbc.queryForList("""
                select table_name from information_schema.tables
                where table_schema='PUBLIC' and table_type='BASE TABLE'
                and table_name like 'NOW_%' and table_name <> 'NOW_CMS_CNT'
                """, String.class);
        for (String schema : List.of("E2E_A", "E2E_B")) {
            for (String table : tables) {
                if (table.startsWith("NOW_LOGIN_") || table.startsWith("NOW_CORP_") || table.startsWith("NOW_CT_")) {
                    jdbc.execute("create synonym " + schema + "." + table + " for PUBLIC." + table);
                } else {
                    jdbc.execute("create table " + schema + "." + table + " as select * from PUBLIC." + table);
                }
            }
            String prefix = schema + ".";
            jdbc.update(
                    "insert into " + prefix
                            + "now_cms_cnt (oid,cnt_title,cnt_status,cnt_type,owner_user_oid,item_status) "
                            + "select ?, ?, cnt_status,cnt_type,owner_user_oid,item_status from " + prefix
                            + "now_cms_cnt where oid='sameNotice'",
                    schema.equals("E2E_A") ? "onlyA" : "onlyB",
                    schema + " 전용");
            for (String client : List.of("client0001", "clientExtra")) {
                jdbc.update(
                        "insert into " + prefix + "now_am_resource "
                                + "(oid,client_oid,res_type,res_id,res_name,res_url,sort_order,node_depth,full_path,item_status)"
                                + " values (?,?,'MENU',?,?,?,1,0,?,'ENABLED')",
                        schema + client,
                        client,
                        client,
                        schema + client,
                        "/adm/" + client,
                        "/" + client);
            }
        }
        jdbc.update("delete from E2E_B.now_hr_user");
        jdbc.update("""
                insert into E2E_B.now_hr_user (oid,user_id,user_status,user_division,user_name,user_locale,item_status)
                values ('e2eCompanyB','companyb','ACTIVE','STAFF','회사 B 관리자','ko','ENABLED')
                """);
        jdbc.update("update E2E_B.now_am_role_subject set subject_oid='e2eCompanyB' where oid='e2eAdmin'");
    }

    /** 기존 공개 메뉴의 명시 이관과 같은 주소의 두 앱에서 메뉴 회수와 직접 호출 차단을 구별한다. */
    @Test
    void migratesVisibilityWithoutGrantingApi(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            JdbcTemplate jdbc = data.jdbc();
            prepareSecondClient(jdbc);
            String user = "sysuseroid";
            String path = "/adm/reused";
            String main = "client0001";
            String extra = "clientExtra";
            for (String oid :
                    List.of("migrated", "hidden", "inherited", "undeclared", "east", "west", "apiA", "apiB")) {
                String client = List.of("west", "apiB").contains(oid) ? extra : main;
                String type = oid.startsWith("api") ? "SCREEN" : "MENU";
                String hash = List.of("east", "west", "apiA", "apiB").contains(oid) ? "perm_hash_0001" : null;
                jdbc.update(
                        """
                    insert into now_am_resource(oid,parent_oid,client_oid,res_type,res_id,res_name,res_url,perm_hash_oid,
                    sort_order,node_depth,full_path,item_status,insert_user,insert_time,update_user,update_time)
                    values (?,?,?,?,?,?,?,?,1,?,?,'ENABLED','sysuseroid',1,'sysuseroid',1)
                    """,
                        oid,
                        "inherited".equals(oid) ? "migrated" : null,
                        client,
                        type,
                        oid,
                        oid,
                        path,
                        hash,
                        "inherited".equals(oid) ? 1 : 0,
                        "inherited".equals(oid) ? "/migrated/inherited" : "/" + oid);
            }
            AmModelInterService model = data.bean(AmModelInterService.class);
            AmResourceService resources = data.bean(AmResourceService.class);
            AmPermHashService hashes = data.bean(AmPermHashService.class);
            DefaultAmAccessChecker east = new DefaultAmAccessChecker(model, resources, hashes, (id, oid) -> main);
            DefaultAmAccessChecker west = new DefaultAmAccessChecker(model, resources, hashes, (id, oid) -> extra);
            org.assertj.core.api.Assertions.assertThat(model.listMenus(null, main))
                    .extracting(CmPathNode::getId)
                    .contains("migrated", "inherited")
                    .doesNotContain("east", "hidden", "undeclared", "west");
            resources.changeUseYn("migrated", "N");
            assertEquals(
                    "ENABLED",
                    jdbc.queryForObject("select item_status from now_am_resource where oid='inherited'", String.class));
            org.assertj.core.api.Assertions.assertThat(model.listMenus(null, main))
                    .extracting(CmPathNode::getId)
                    .doesNotContain("migrated", "inherited");
            org.assertj.core.api.Assertions.assertThat(model.listMenus(user, main))
                    .extracting(CmPathNode::getId)
                    .doesNotContain("migrated", "inherited");
            assertEquals("ENABLED", resources.changeUseYn("migrated", "Y").getItemStatus());
            org.assertj.core.api.Assertions.assertThat(model.listMenus(null, main))
                    .extracting(CmPathNode::getId)
                    .contains("migrated", "inherited");
            org.assertj.core.api.Assertions.assertThat(model.listMenus(user, main))
                    .extracting(CmPathNode::getId)
                    .contains("east", "migrated", "inherited")
                    .doesNotContain("hidden", "undeclared", "west");
            assertTrue(east.check(user, path));
            assertTrue(west.check(user, path));
            assertEquals(2, jdbc.update("update now_am_resource set perm_hash_oid=null where oid in ('east','apiA')"));
            data.bean(AmCacheInvalidationService.class).invalidateMenuListCacheByUserOids(List.of(user));
            org.assertj.core.api.Assertions.assertThat(model.listMenus(user, main))
                    .extracting(CmPathNode::getId)
                    .contains("migrated")
                    .doesNotContain("east");
            org.assertj.core.api.Assertions.assertThat(model.listMenus(user, extra))
                    .extracting(CmPathNode::getId)
                    .contains("west")
                    .doesNotContain("migrated", "east");
            assertFalse(east.check(user, path));
            assertTrue(west.check(user, path));
        }
    }

    /** 다른 스키마에만 존재하는 부모로 이동할 수 없고 기존 루트 경로가 유지된다. */
    @Test
    void rejectsCrossCompanyParent(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR, E2eData.Scenario.TENANT)) {
            prepareCompanies(data.jdbc());
            for (String schema : List.of("E2E_A", "E2E_B")) {
                data.jdbc()
                        .update(
                                "insert into " + schema
                                        + ".now_share_group (oid,group_type,group_name,full_path,item_status,sort_order,node_depth) values(?, 'ORG', ?, ?, 'ENABLED',0,0)",
                                schema,
                                schema,
                                "/" + schema);
            }
            ShareGroupService service = data.bean(ShareGroupService.class);
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "corpcompany0001", "E2E_A"))
                    .run(() -> {
                        assertNull(service.get("E2E_B"));
                        org.junit.jupiter.api.Assertions.assertThrows(
                                CmException.class, () -> service.changeParentOrder("E2E_A", "E2E_B", null));
                        assertNull(service.get("E2E_A").getParentOid());
                        assertEquals("/E2E_A", service.get("E2E_A").getFullPath());
                    });
        }
    }
}
