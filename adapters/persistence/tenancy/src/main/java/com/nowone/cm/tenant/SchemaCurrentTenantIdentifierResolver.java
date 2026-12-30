package com.nowone.cm.tenant;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import java.util.Map;
import java.util.Objects;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

public class SchemaCurrentTenantIdentifierResolver implements CurrentTenantIdentifierResolver<String> {

    private final String defaultSchema;
    private final Map<String, String> schemaMap;

    public SchemaCurrentTenantIdentifierResolver(Map<String, String> schemaMap) {
        this(CmConst.Tenant.NO_SCHEMA, schemaMap);
    }

    public SchemaCurrentTenantIdentifierResolver(String defaultSchema, Map<String, String> schemaMap) {

        this.defaultSchema = Objects.requireNonNullElse(defaultSchema, CmConst.Tenant.NO_SCHEMA);

        this.schemaMap = (schemaMap == null || schemaMap.isEmpty()) ? Map.of() : Map.copyOf(schemaMap); // 불변 복사
    }

    /**
     * 추가 적인 커스텀이 필요하면 사용한다.
     * 필요없으면 schemeMap에 아무 것도 넣지 않는다.
     *
     * @param sechemId
     * @return
     */
    protected String toSchemaId(String sechemId) {
        return schemaMap.getOrDefault(sechemId, sechemId);
    }

    @Override
    public String resolveCurrentTenantIdentifier() {
        CmRequestContext ctx = CmScopedHelper.ctx();
        if (ctx == null || ctx.getSchemaId() == null) {
            return defaultSchema;
        }

        String sechemId = ctx.getSchemaId();

        return toSchemaId(sechemId);
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
