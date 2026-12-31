package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.inter.impl.DefaultAmAccessChecker;
import com.nowone.am.inter.impl.GqlAmAccessChecker;
import com.nowone.am.persistence.jpa.entity.AmPermEntity;
import com.nowone.am.persistence.jpa.entity.AmPermHashEntity;
import com.nowone.am.persistence.jpa.entity.AmPermHashListEntity;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectCondEntity;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectEntity;
import com.nowone.am.persistence.jpa.entity.AmResourceEntity;
import com.nowone.am.persistence.jpa.entity.AmRoleEntity;
import com.nowone.am.persistence.jpa.entity.AmRolePermEntity;
import com.nowone.am.persistence.jpa.entity.AmRoleSubjectEntity;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.mock.env.MockEnvironment;

/** 실제 H2 메뉴 시드와 기존 공통 접근 검사기의 허용/거부 계약 검증. */
class CmsMenuAccessTest {
    /** CMS 설정으로 허용 역할, 미부여 사용자, 선행 명령 권한 회수와 이벤트 직접 변경 차단을 대조한다. */
    @Test
    void publicationCommandsRecheckOriginalPermissions() throws Exception {
        MockEnvironment environment = new MockEnvironment();
        environment
                .getPropertySources()
                .addLast(new ResourcePropertySource("classpath:config/optional/gql-access.properties"));
        AmModelInterService model = mock(AmModelInterService.class);
        when(model.listRoles("editor")).thenReturn(List.of("cms"));
        GqlAmAccessChecker checker =
                new GqlAmAccessChecker(model, List.of("cms"), (user, path) -> false, environment, List.of());
        for (String path : List.of(
                "CmsRouteQuery.list",
                "CmsRouteMutation.add",
                "CmsRouteMutation.edit",
                "CmsBoardQuery.list",
                "CmsBoardQuery.departments",
                "CmsContentQuery.posts",
                "CmsContentQuery.history",
                "CmsContentMutation.restore",
                "CmsContentMutation.trash",
                "CmsContentMutation.recover",
                "CmsContentMutation.add",
                "CmsContentMutation.edit",
                "CmsContentMutation.remove",
                "CmsContentQuery.publication",
                "CmsContentMutation.publishImmediately",
                "CmsContentMutation.stopPublication",
                "CmsContentMutation.submitReview",
                "CmsContentMutation.approveReview",
                "CmsContentMutation.rejectReview",
                "CmsContentPubEventMutation.schedule",
                "CmsContentPubEventMutation.cancel",
                "CmsContentPubEventMutation.publishNow",
                "CmsContentPubEventMutation.unpublish",
                "CmsContentPubEventMutation.requeue")) {
            assertTrue(checker.check("editor", "GQL:" + path), path);
            assertFalse(checker.check("employee", "GQL:" + path), path);
            environment.setProperty("ssx.gql.access." + path + ".denied-users", "editor");
            assertFalse(checker.check("editor", "GQL:" + path), path);
            environment.setProperty("ssx.gql.access." + path + ".denied-users", "");
        }
        environment.setProperty("ssx.gql.access.CmsContentPubEventMutation.publishNow.blocked", "true");
        environment.setProperty("ssx.gql.access.CmsContentPubEventMutation.unpublish.blocked", "true");
        environment.setProperty("ssx.gql.access.CmsContentQuery.get.blocked", "true");
        assertFalse(checker.check("editor", "GQL:CmsContentMutation.publishImmediately"));
        assertFalse(checker.check("editor", "GQL:CmsContentMutation.stopPublication"));
        assertFalse(checker.check("editor", "GQL:CmsContentQuery.publication"));
        for (String verb : List.of("add", "edit", "remove")) {
            assertFalse(checker.check("editor", "GQL:CmsContentPubEventMutation." + verb));
        }
    }

    /** 기본 메뉴와 데모 권한 배정을 함께 읽어 관리자와 일반 사용자의 접근 결과를 비교한다. */
    @Test
    void seededCmsMenus_shouldRequireGrantedScreenPermission() throws Exception {
        String jdbcUrl = "jdbc:h2:mem:cms_access_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        var configuration = new Configuration()
                .setProperty("hibernate.connection.url", jdbcUrl)
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        for (Class<?> entity : List.of(
                AmRoleEntity.class,
                AmRoleSubjectEntity.class,
                AmPermEntity.class,
                AmRolePermEntity.class,
                AmPermSubjectEntity.class,
                AmPermSubjectCondEntity.class,
                AmResourceEntity.class,
                AmPermHashEntity.class,
                AmPermHashListEntity.class)) configuration.addAnnotatedClass(entity);
        try (var factory = configuration.buildSessionFactory();
                Connection db = DriverManager.getConnection(jdbcUrl, "sa", "")) {
            ScriptUtils.executeSqlScript(db, new ClassPathResource("sql/h2/base/am.sql"));
            ScriptUtils.executeSqlScript(db, new ClassPathResource("sql/h2/optional/admin-menu.sql"));
            ScriptUtils.executeSqlScript(db, new ClassPathResource("sql/h2/init-am-data.sql"));
            ScriptUtils.executeSqlScript(db, new ClassPathResource("sql/h2/optional/cms-demo-access.sql"));
            var resources = mock(AmResourceService.class);
            var model = mock(AmModelInterService.class);
            var hashes = mock(AmPermHashService.class);

            when(resources.getByResUrl(anyString(), anyString())).thenAnswer(call -> {
                try (var sql = db.prepareStatement(
                        "SELECT oid, item_status, perm_hash_oid FROM now_am_resource WHERE client_oid=? AND res_url=?")) {
                    sql.setString(1, call.getArgument(0));
                    sql.setString(2, call.getArgument(1));
                    try (var rows = sql.executeQuery()) {
                        if (!rows.next()) return null;
                        return AmResource.DTO
                                .builder()
                                .oid(rows.getString(1))
                                .itemStatus(rows.getString(2))
                                .permHashOid(rows.getString(3))
                                .build();
                    }
                }
            });
            when(hashes.listPerms(anyString())).thenAnswer(call -> {
                List<String> codes = new ArrayList<>();
                try (var sql = db.prepareStatement(
                        "SELECT p.perm_code FROM now_am_perm_hash_list h JOIN now_am_perm p ON p.oid=h.perm_oid WHERE h.hash_oid=?")) {
                    sql.setString(1, call.getArgument(0));
                    try (var rows = sql.executeQuery()) {
                        while (rows.next()) codes.add(rows.getString(1));
                    }
                }
                return codes;
            });
            when(model.listPerms(anyString())).thenAnswer(call -> {
                List<String> codes = new ArrayList<>();
                // 롤 기반 권한
                try (var sql = db.prepareStatement(
                        "SELECT p.perm_code FROM now_am_role_subject s JOIN now_am_role_perm r ON r.role_oid=s.role_oid JOIN now_am_perm p ON p.oid=r.perm_oid WHERE s.subject_type='USER' AND s.subject_oid=?")) {
                    sql.setString(1, call.getArgument(0));
                    try (var rows = sql.executeQuery()) {
                        while (rows.next()) codes.add(rows.getString(1));
                    }
                }
                // 사용자 직접 권한 (now_am_perm_subject 의 USER ALLOW)
                try (var sql = db.prepareStatement(
                        "SELECT p.perm_code FROM now_am_perm_subject ps JOIN now_am_perm p ON p.oid=ps.perm_oid WHERE ps.subject_type='USER' AND ps.effect_type='ALLOW' AND ps.subject_oid=?")) {
                    sql.setString(1, call.getArgument(0));
                    try (var rows = sql.executeQuery()) {
                        while (rows.next()) codes.add(rows.getString(1));
                    }
                }
                return codes;
            });
            var checker = new DefaultAmAccessChecker(model, resources, hashes, (user, explicit) -> "client0001");
            List<String> urls = new ArrayList<>();
            try (var sql = db.createStatement();
                    var rows = sql.executeQuery(
                            "SELECT res_url, client_oid, perm_hash_oid FROM now_am_resource WHERE res_url LIKE '/adm/cms-%'")) {
                while (rows.next()) {
                    assertEquals("client0001", rows.getString(2));
                    assertEquals("perm_hash_cms_screen", rows.getString(3));
                    urls.add(rows.getString(1));
                }
            }
            assertTrue(checker.check("useroid0001", "/staff/boards"));
            assertFalse(checker.check("", "/staff/boards"));
            assertFalse(checker.check("sysuseroid", "/staff/boards"));
            assertEquals(13, urls.size());
            for (String url : urls) {
                assertTrue(checker.check("sysuseroid", url), url);
                // 테스트 사용자는 CMS 화면 접근 권한을 직접 부여받았다.
                assertTrue(checker.check("testoid", url), url);
                assertFalse(checker.check("useroid0001", url), url);
                assertFalse(checker.check("", url), url);
            }
        }
    }
}
