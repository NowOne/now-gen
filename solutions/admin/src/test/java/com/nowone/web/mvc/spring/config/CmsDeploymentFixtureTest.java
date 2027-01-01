package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

/** 브라우저 시험과 같은 합성 계정만 준비한다. 실제 배포와 DB 이관은 별도 절차로 수행한다. */
class CmsDeploymentFixtureTest {
    /** 빈 PostgreSQL 설치에서 승인과 접근 차단을 확인할 수 있도록 검토자와 직원 계정이 포함된 초기 자료를 만든다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_CMS_DEPLOY_FIXTURE", matches = "true")
    void export(@TempDir Path home) throws Exception {
        Path output = Files.createDirectories(Path.of("../../build/accept24"));
        String url = "jdbc:h2:file:" + home.resolve("cms") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        try (E2eData data = E2eData.cmsInstall(home, url)) {
            Map<String, String> users = new HashMap<>(CmsInstallAcceptanceTest.accounts(data));
            CmsStaffAcceptanceTest.staffAccounts(data, users);
            users.put("A2UI_STAFF_LOGIN", users.get("AUTHOR"));
            users.put("A2UI_STAFF_PASSWORD", users.get("AUTHOR_PASSWORD"));
            // H2 표본에서 중복된 회사 메뉴 식별자와 형제 순번을 PostgreSQL의 두 유일 제약에 맞춘다.
            data.jdbc().update("""
                    update now_am_resource set res_id='corpcompany-info'
                    where oid='res_menu_0016' and res_id='corpcompany'
                    """);
            data.jdbc().update("""
                    merge into now_am_resource a using (
                        select oid, row_number() over (partition by parent_oid order by sort_order, oid) as seq
                        from now_am_resource where parent_oid is not null
                    ) r on a.oid = r.oid when matched then update set sort_order = r.seq
                    """);
            data.jdbc().execute("create unique index test_resource_order on now_am_resource(parent_oid,sort_order)");
            data.jdbc().execute("create unique index test_resource_id on now_am_resource(client_oid,res_type,res_id)");
            StringBuilder sql = new StringBuilder("""
                    DO $guard$ BEGIN
                        IF current_database() <> 'now_deploy_24' THEN
                            RAISE EXCEPTION 'Expected now_deploy_24';
                        END IF;
                    END; $guard$;
                    SET CONSTRAINTS ALL DEFERRED;
                    """);
            try (Connection connection = data.jdbc().getDataSource().getConnection();
                    Statement query = connection.createStatement();
                    ResultSet tables =
                            connection.getMetaData().getTables(null, "PUBLIC", "NOW_%", new String[] {"TABLE"})) {
                while (tables.next()) {
                    String name = tables.getString("TABLE_NAME").toLowerCase(Locale.ROOT);
                    if (name.equals("now_share_solid_cache")) continue;
                    assertTrue(name.matches("now_[a-z0-9_]+"));
                    try (ResultSet rows = query.executeQuery("SELECT * FROM " + name)) {
                        ResultSetMetaData meta = rows.getMetaData();
                        StringJoiner columns = new StringJoiner(",");
                        for (int i = 1; i <= meta.getColumnCount(); i++) {
                            columns.add("\"" + meta.getColumnName(i).toLowerCase(Locale.ROOT) + "\"");
                        }
                        while (rows.next()) {
                            StringJoiner values = new StringJoiner(",");
                            for (int i = 1; i <= meta.getColumnCount(); i++) {
                                String value = rows.getString(i);
                                values.add(value == null ? "NULL" : "'" + value.replace("'", "''") + "'");
                            }
                            sql.append("INSERT INTO ")
                                    .append(name)
                                    .append(" (")
                                    .append(columns)
                                    .append(") VALUES (")
                                    .append(values)
                                    .append(");\n");
                        }
                    }
                }
            }
            sql.append("SET CONSTRAINTS ALL IMMEDIATE;\n");
            assertTrue(sql.indexOf("INSERT INTO now_login_user_info ") >= 0);
            assertTrue(sql.indexOf("INSERT INTO now_cms_taxon ") >= 0);
            Files.writeString(output.resolve("seed.sql"), sql, StandardOpenOption.CREATE_NEW);
            Files.writeString(
                    output.resolve("accounts.json"),
                    new JsonMapper().writeValueAsString(users),
                    StandardOpenOption.CREATE_NEW);
        }
    }
}
