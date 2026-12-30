package com.nowone.cm.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.constant.CmConst;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.cfg.MultiTenancySettings;
import org.hibernate.resource.jdbc.spi.PhysicalConnectionHandlingMode;
import org.junit.jupiter.api.Test;

class SingleSchemaHibernateIntegrationTest {

    private static final int POOL_SIZE = 2;
    private static final int ITERATIONS = 6;
    private static final String H2_DEFAULT_SCHEMA = "PUBLIC";

    @Test
    void commitsAndRollsBackInDefaultSchemaAndReturnsConnections() {
        // 테스트마다 독립된 인메모리 DB를 사용하고 풀이 닫힐 때 DB도 정리한다.
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl("jdbc:h2:mem:single_schema_" + UUID.randomUUID());
        hikariConfig.setMinimumIdle(POOL_SIZE);
        hikariConfig.setMaximumPoolSize(POOL_SIZE);
        hikariConfig.setMaxLifetime(0);
        hikariConfig.setConnectionTimeout(2_000);

        try (HikariDataSource hikariDataSource = new HikariDataSource(hikariConfig);
                StandardServiceRegistry registry = createRegistry(hikariDataSource);
                SessionFactory sessionFactory =
                        new MetadataSources(registry).buildMetadata().buildSessionFactory()) {
            // 스키마를 지정하거나 전환하지 않고 Hibernate 세션으로 테스트 테이블만 준비한다.
            sessionFactory.inTransaction((Session session) -> session.doWork((Connection connection) -> {
                assertThat(connection.getSchema()).isEqualTo(H2_DEFAULT_SCHEMA);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("create table tenant_tx_test (id integer primary key)");
                }
            }));

            HikariPoolMXBean pool = hikariDataSource.getHikariPoolMXBean();
            int baseline = pool.getActiveConnections();
            assertThat(baseline).as("준비 완료 직후 활성 연결 수").isZero();

            List<Integer> committedIds = new ArrayList<>();
            for (int iteration = 0; iteration < ITERATIONS; iteration++) {
                int firstId = iteration * 4 + 1;

                // 트랜잭션마다 두 JDBC 문을 실행하고, 쓰기 세션과 별개의 세션에서 결과를 읽는다.
                writeTwoRows(sessionFactory, pool, firstId, true);
                assertReturned(pool, baseline, iteration, "커밋");
                committedIds.add(firstId);
                committedIds.add(firstId + 1);
                assertThat(readIds(sessionFactory)).containsExactlyElementsOf(committedIds);
                assertReturned(pool, baseline, iteration, "커밋 후 조회");

                writeTwoRows(sessionFactory, pool, firstId + 2, false);
                assertReturned(pool, baseline, iteration, "롤백");
                // 롤백한 두 행은 보이지 않고 앞서 커밋한 행은 모두 남아 있어야 한다.
                assertThat(readIds(sessionFactory)).containsExactlyElementsOf(committedIds);
                assertReturned(pool, baseline, iteration, "롤백 후 조회");
            }
        }
    }

    private static StandardServiceRegistry createRegistry(HikariDataSource hikariDataSource) {
        return new StandardServiceRegistryBuilder()
                .disableAutoClose()
                .applySetting(
                        MultiTenancySettings.MULTI_TENANT_CONNECTION_PROVIDER,
                        new SchemaMultiTenantConnectionProvider(hikariDataSource))
                .applySetting(
                        MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
                        new SchemaCurrentTenantIdentifierResolver(Map.of()))
                .applySetting(
                        JdbcSettings.CONNECTION_HANDLING,
                        PhysicalConnectionHandlingMode.DELAYED_ACQUISITION_AND_RELEASE_AFTER_TRANSACTION)
                .build();
    }

    private static void writeTwoRows(
            SessionFactory sessionFactory, HikariPoolMXBean pool, int firstId, boolean commit) {
        try (Session session = sessionFactory.openSession()) {
            // 요청 스코프를 바인딩하지 않았으므로 세션은 기본 스키마용 식별자를 받아야 한다.
            assertThat(session.getTenantIdentifierValue()).isEqualTo(CmConst.Tenant.NO_SCHEMA);
            Transaction transaction = session.beginTransaction();
            try {
                session.doWork((Connection connection) -> {
                    assertThat(connection.getSchema()).isEqualTo(H2_DEFAULT_SCHEMA);
                    insertRow(connection, firstId);
                });
                session.doWork((Connection connection) -> insertRow(connection, firstId + 1));
                assertThat(pool.getActiveConnections()).as("트랜잭션 진행 중 활성 연결 수").isEqualTo(1);
                if (commit) {
                    transaction.commit();
                } else {
                    transaction.rollback();
                }
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }
    }

    private static void insertRow(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("insert into tenant_tx_test (id) values (?)")) {
            statement.setInt(1, id);
            assertThat(statement.executeUpdate()).isEqualTo(1);
        }
    }

    private static List<Integer> readIds(SessionFactory sessionFactory) {
        return sessionFactory.fromTransaction((Session session) -> session.doReturningWork((Connection connection) -> {
            List<Integer> ids = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("select id from tenant_tx_test order by id")) {
                while (rows.next()) {
                    ids.add(rows.getInt(1));
                }
            }
            return ids;
        }));
    }

    private static void assertReturned(HikariPoolMXBean pool, int baseline, int iteration, String operation) {
        assertThat(pool.getActiveConnections())
                .as("%d번째 반복: %s 세션 종료 직후 활성 연결 수", iteration + 1, operation)
                .isEqualTo(baseline);
    }
}
