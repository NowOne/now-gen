package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareSetting;
import com.nowone.share.inter.ShareModelInterService;
import com.nowone.share.service.ShareConfigService;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import graphql.ExecutionResult;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class ShareSettingsIntegrationTest {
    /** 실제 조립된 GraphQL 조회와 Java 조회의 값과 출처를 변경 전후에 비교한다. */
    @Test
    void readsModuleAndCompanyValues(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            CmRequestContext context =
                    new CmRequestContext("settings", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                ShareConfigService service = data.bean(ShareConfigService.class);
                String key = "ssx.default.grid.page-size";
                SecurityContextHolder.clearContext();
                ExecutionResult anonymous = query(data);
                assertTrue(!anonymous.getErrors().isEmpty());
                CmUserInfo user = CmUserInfo.builder()
                        .oid("sysuseroid")
                        .userId("bandisso")
                        .compOid("corpcompany0001")
                        .build();
                SecurityUserDetails principal = new SecurityUserDetails(user, "", List.of());
                SecurityContextHolder.getContext()
                        .setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, "", List.of()));
                verify(data, key, "20", "MODULE");
                service.add(ShareConfig.DTO
                        .builder()
                        .configId(key)
                        .groupOid("grid")
                        .configValue("30")
                        .configTitle("grid")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
                verify(data, key, "30", "COMPANY");
                ShareSetting selected = service.currentSettings(Map.of(key, "40"), Map.of(key, "50")).stream()
                        .filter(setting -> key.equals(setting.key()))
                        .findFirst()
                        .orElseThrow();
                assertEquals("50", selected.value());
                assertEquals("AUDIENCE", selected.source());
                verify(data, key, "30", "COMPANY");
            });
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private ExecutionResult query(E2eData data) {
        return data.bean(GraphQlSource.class).graphQl().execute("""
                query listShareSettings {
                    shareConfig { list: definitions { key owner type defaultValue policy group min max source value } }
                }
                """);
    }

    private void verify(E2eData data, String key, String value, String source) {
        ExecutionResult result = query(data);
        assertTrue(result.getErrors().isEmpty(), () -> result.getErrors().toString());
        Map<String, Map<String, List<Map<String, Object>>>> values = result.getData();
        Map<String, Object> setting = values.get("shareConfig").get("list").stream()
                .filter(row -> key.equals(row.get("key")))
                .findFirst()
                .orElseThrow();
        assertEquals("ShareConfig", setting.get("owner"));
        assertEquals("INTEGER", setting.get("type"));
        assertEquals("20", setting.get("defaultValue"));
        assertEquals(1, setting.get("min"));
        assertEquals(source, setting.get("source"));
        assertEquals(value, setting.get("value"));
        assertEquals(value, data.bean(ShareModelInterService.class).getConfig().get(key));
    }
}
