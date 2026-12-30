package com.nowone.web.mvc.spring.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.Version;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class RegisteredEventListenerIsolationTest {

    // Stage 1 schema baseline only; listener delivery and persisted history are separate tests.
    @Test
    void createsAndDropsShareHistorySchemaInH2() throws Exception {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource("jdbc:h2:mem:task184_" + UUID.randomUUID(), "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        Configuration configuration = new Configuration()
                .addAnnotatedClass(ShareHistoryEntity.class)
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .setProperty("hibernate.hbm2ddl.halt_on_error", "true")
                .setProperty("hibernate.show_sql", "true");
        configuration.getProperties().put("hibernate.connection.datasource", dataSource);

        // Keep the database alive until JDBC has verified both creation and teardown.
        try (Connection connection = dataSource.getConnection()) {
            try (SessionFactory ignored = configuration.buildSessionFactory();
                    Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("select * from public.now_share_history where 1 = 0")) {
                assertEquals(27, rows.getMetaData().getColumnCount());
                System.out.printf(
                        "Stage 1: PUBLIC.NOW_SHARE_HISTORY query succeeded (%d columns, H2 %s, Hibernate %s); DTO=%s%n",
                        rows.getMetaData().getColumnCount(),
                        connection.getMetaData().getDatabaseProductVersion(),
                        Version.getVersionString(),
                        ShareGroup.Event.class.getName());
            }
            assertTrue(connection.isValid(1));
            try (ResultSet tables = connection.getMetaData().getTables(null, "PUBLIC", "NOW_SHARE_HISTORY", null)) {
                assertFalse(tables.next(), "create-drop must remove the table on SessionFactory close");
            }
            System.out.println("Stage 1: PUBLIC.NOW_SHARE_HISTORY absent after SessionFactory close");
        }
    }
}
