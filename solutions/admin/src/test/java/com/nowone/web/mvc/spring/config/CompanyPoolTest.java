package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.junit.jupiter.api.Test;

class CompanyPoolTest {
    /** 물리 연결 한 개를 재사용할 때 초기 탐색과 정상·실패 반환 모두 다음 요청에 기본 스키마를 돌려준다. */
    @Test
    void reusesOneConnectionAfterSuccessAndFailure() throws SQLException {
        try (HikariDataSource pool = new HikariDataSource()) {
            pool.setJdbcUrl("jdbc:h2:mem:" + UUID.randomUUID());
            pool.setMaximumPoolSize(1);
            pool.setConnectionTimeout(1000);
            JpaConfig config = new JpaConfig();
            config.tenantIdentifierResolver(pool);
            assertEquals(0, pool.getHikariPoolMXBean().getActiveConnections());
            MultiTenantConnectionProvider<String> provider = config.multiTenantConnectionProvider(pool);
            try (Connection connection = pool.getConnection();
                    java.sql.Statement statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA E2E_A");
                statement.execute("CREATE SCHEMA E2E_B");
            }
            for (String schema : new String[] {"E2E_A", "E2E_B", "E2E_A"}) {
                Connection connection = provider.getConnection(schema);
                try {
                    assertEquals(schema, connection.getSchema());
                } finally {
                    provider.releaseConnection(schema, connection);
                }
                try (Connection next = pool.getConnection()) {
                    assertEquals("PUBLIC", next.getSchema());
                }
                assertThrows(SQLException.class, () -> provider.getConnection("MISSING"));
                try (Connection next = pool.getConnection()) {
                    assertEquals("PUBLIC", next.getSchema());
                }
            }
        }
    }
}
