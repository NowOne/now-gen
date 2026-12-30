package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ConfigurableApplicationContext;

@EnabledIfEnvironmentVariable(named = "NOW_TEST_MODE", matches = "tenant")
class CompanyBrowserTest {
    /** 한 서버에서 두 회사의 같은 공지와 거부 응답을 비교하고 동일 DB의 다른 앱에서도 회사 A의 메뉴를 확인한다. */
    @Test
    void signsInWithoutCompanyAndReadsOwnNotice(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR, E2eData.Scenario.TENANT)) {
            Fixture fixture = new Fixture(data);
            ProcessBuilder builder = new ProcessBuilder("node", "../../tools/verification/test/company.cjs");
            Map<String, String> env = builder.environment();
            env.put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            env.put("PASSWORD_A", fixture.password(Fixture.Account.ADMIN));
            env.put("PASSWORD_B", fixture.password(Fixture.Account.OTHER_COMPANY));
            env.put("PASSWORD_UNMAPPED", fixture.password(Fixture.Account.READ_ONLY));
            assertEquals(1, data.jdbc().update("update now_login_user_info set comp_oid=' ' where oid='testoid'"));
            CompanyIsolationTest.prepareSecondClient(data.jdbc());
            CompanyIsolationTest.prepareCompanies(data.jdbc());
            // 기본 앱과 같은 인덱스 및 CMS 접근 권한을 두 번째 앱에도 등록한다.
            assertEquals(2, data.jdbc().update("""
                    insert into E2E_A.now_am_resource
                        (oid,client_oid,res_type,res_id,res_name,res_url,perm_hash_oid,sort_order,node_depth,full_path,item_status)
                    select 'extra_' || oid,'clientExtra',res_type,res_id,res_name,res_url,perm_hash_oid,
                           sort_order,0,'/extra_' || oid,item_status
                    from E2E_A.now_am_resource where client_oid='client0001' and res_url in ('/adm','/adm/cms-content')
                    """));
            try (ConfigurableApplicationContext second = data.secondClient(directory.resolve("second"))) {
                assertEquals(4, data.jdbc().queryForObject("select count(*) from now_login_user_info", Integer.class));
                env.put(
                        "SECOND_ORIGIN",
                        "http://127.0.0.1:" + second.getEnvironment().getRequiredProperty("local.server.port"));
                builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                builder.redirectError(ProcessBuilder.Redirect.DISCARD);
                Process test = builder.start();
                try {
                    assertTrue(test.waitFor(3, TimeUnit.MINUTES), "브라우저 실행 시간 초과");
                    assertEquals(0, test.exitValue(), "tenant/trace.json 확인");
                } finally {
                    test.destroyForcibly();
                }
            }
            assertEquals("PUBLIC", data.jdbc().queryForObject("select current_schema", String.class));
        }
    }
}
