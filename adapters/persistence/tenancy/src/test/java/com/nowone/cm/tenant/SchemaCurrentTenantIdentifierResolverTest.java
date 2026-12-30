package com.nowone.cm.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SchemaCurrentTenantIdentifierResolverTest {

    @Test
    void usesSentinelForUnboundContextWithoutConfiguredDefault() {
        // 기본 생성 경로와 명시적 null 기본값이 모두 같은 sentinel을 반환한다.
        assertFalse(CmScopedHelper.CTX.isBound());
        assertEquals(
                CmConst.Tenant.NO_SCHEMA,
                new SchemaCurrentTenantIdentifierResolver(null).resolveCurrentTenantIdentifier());
        assertEquals(
                CmConst.Tenant.NO_SCHEMA,
                new SchemaCurrentTenantIdentifierResolver(null, null).resolveCurrentTenantIdentifier());
    }

    @Test
    void usesConfiguredDefaultWhenContextIsUnbound() {
        SchemaCurrentTenantIdentifierResolver resolver =
                new SchemaCurrentTenantIdentifierResolver("default_schema", Map.of());

        assertFalse(CmScopedHelper.CTX.isBound());
        assertEquals("default_schema", resolver.resolveCurrentTenantIdentifier());
    }

    @Test
    void resolvesMappedAndUnmappedIdentifiersOnlyInsideRequestScope() {
        SchemaCurrentTenantIdentifierResolver resolver =
                new SchemaCurrentTenantIdentifierResolver("default_schema", Map.of("tenant_alias", "mapped_schema"));
        CmRequestContext context = new CmRequestContext("request", "session", null, "tenant_alias");

        assertEquals("default_schema", resolver.resolveCurrentTenantIdentifier());
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            assertEquals("mapped_schema", resolver.resolveCurrentTenantIdentifier());
            // 매핑되지 않은 식별자는 바인딩된 요청 안에서 원래 값으로 전달한다.
            CmScopedHelper.setSchemaId("unmapped_schema");
            assertEquals("unmapped_schema", resolver.resolveCurrentTenantIdentifier());
        });
        // 실제 ScopedValue 바인딩이 끝나면 요청의 식별자가 다음 호출에 남지 않는다.
        assertFalse(CmScopedHelper.CTX.isBound());
        assertEquals("default_schema", resolver.resolveCurrentTenantIdentifier());
    }

    @Test
    void keepsEmptyIdentifierInBoundContextWithoutSchema() {
        SchemaCurrentTenantIdentifierResolver resolver =
                new SchemaCurrentTenantIdentifierResolver("default_schema", Map.of());
        CmRequestContext context = new CmRequestContext("request", "session", null);

        // 스키마가 지정되지 않은 바인딩은 미바인드와 다르며 초기 식별자(빈 문자열)를 유지한다.
        ScopedValue.where(CmScopedHelper.CTX, context)
                .run(() -> assertEquals("", resolver.resolveCurrentTenantIdentifier()));
    }

    @Test
    void requestsValidationOfExistingSessions() {
        // Hibernate가 기존 세션의 테넌트 식별자 일치 여부를 검증하도록 요청한다.
        assertTrue(new SchemaCurrentTenantIdentifierResolver(Map.of()).validateExistingCurrentSessions());
    }
}
