package com.nowone.cm.tenant;

import com.nowone.cm.constant.CmConst;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;

@Slf4j
public class SchemaMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String> {
    private static final long serialVersionUID = 1L;

    private final DataSource dataSource;
    private String defaultSchema;

    public SchemaMultiTenantConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
        this.defaultSchema = resolveDefaultSchema(dataSource);
    }

    private String resolveDefaultSchema(DataSource ds) {
        try (Connection probe = ds.getConnection()) {
            String schema = probe.getSchema();
            return (schema != null && !schema.isBlank()) ? schema : CmConst.Tenant.NO_SCHEMA;
        } catch (SQLException e) {
            log.warn("기본 스키마 확인 실패, NO_SCHEMA 로 동작합니다.", e);
            return CmConst.Tenant.NO_SCHEMA;
        }
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        final Connection connection = getAnyConnection();
        if (tenantIdentifier == null
                || tenantIdentifier.isBlank()
                || tenantIdentifier.equals(CmConst.Tenant.NO_SCHEMA)) {
            return connection;
        }
        try {
            connection.setSchema(tenantIdentifier);
            return connection;
        } catch (SQLException e) {
            // 실패한 연결의 닫기를 시도한다. 물리 연결의 폐기 여부는 풀 구현에 달려 있다.
            try {
                connection.close();
            } catch (SQLException ignore) {
                /* 로그만 */ log.debug("connection close 실패", ignore);
            }

            throw new SQLException("테넌트 스키마 전환 실패: " + tenantIdentifier, e);
        }
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        Throwable resetFailure = null;
        try {
            if (tenantIdentifier != null
                    && !tenantIdentifier.equals(CmConst.Tenant.NO_SCHEMA)
                    && !tenantIdentifier.isBlank()) {
                connection.setSchema(defaultSchema);
            }
        } catch (SQLException | RuntimeException | Error e) {
            resetFailure = e;
            log.warn("테넌트 스키마 원복 실패: {}", tenantIdentifier, e);
            throw e;
        } finally {
            try {
                connection.close();
            } catch (SQLException | RuntimeException | Error closeFailure) {
                if (resetFailure == null) {
                    throw closeFailure;
                }
                // 원복 실패를 주 예외로 유지하되, 같은 예외 객체를 자기 자신에게 추가하지 않는다.
                if (resetFailure != closeFailure) {
                    resetFailure.addSuppressed(closeFailure);
                }
            }
        }
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return unwrapType.isInstance(this);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T unwrap(Class<T> unwrapType) {
        if (unwrapType.isInstance(this)) {
            return (T) this;
        }
        throw new IllegalArgumentException("지원하지 않는 unwrap 타입: " + unwrapType.getName());
    }

    @Override
    public boolean supportsAggressiveRelease() {
        // 일반 DataSource는 트랜잭션 내 동일 물리 연결의 재획득을 보장하지 않는다.
        return false;
    }
}
