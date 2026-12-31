package com.nowone.share.persistence.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import java.io.StringWriter;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShareLargeValueDialectTest {

    /** 기본 길이 255로 대용량 값이 잘리지 않도록 두 캐시와 변경 이력의 방언별 생성 DDL을 확인한다. */
    @ParameterizedTest
    @CsvSource({
        "H2, binary(16), blob, clob",
        "PostgreSQL, bytea, bytea, text",
        "Oracle, raw(16), blob, clob",
        "MySQL, binary(16), longblob, longtext",
        "MariaDB, binary(16), longblob, longtext",
        "SQLServer, binary(16), varbinary(max), varchar(max)"
    })
    void mapsLargeValues(String dialect, String id, String binary, String text) {
        StringWriter ddl = new StringWriter();
        Configuration configuration = new Configuration()
                .addAnnotatedClass(ShareSolidCacheEntity.class)
                .addAnnotatedClass(ShareDbCacheEntity.class)
                .addAnnotatedClass(ShareHistoryEntity.class);
        configuration.setProperty("hibernate.dialect", "org.hibernate.dialect." + dialect + "Dialect");
        configuration.setProperty("hibernate.boot.allow_jdbc_metadata_access", "false");
        configuration.setProperty("jakarta.persistence.schema-generation.scripts.action", "create");
        configuration.getProperties().put("jakarta.persistence.schema-generation.scripts.create-target", ddl);
        try (SessionFactory ignored = configuration.buildSessionFactory()) {
            assertThat(ddl.toString()).contains("hist_before " + text, "hist_after " + text);
            assertThat(ddl.toString()
                            .lines()
                            .filter(line -> line.contains("cache_value "))
                            .toList())
                    .hasSize(2)
                    .allSatisfy(line -> assertThat(line).contains("cache_id " + id, "cache_value " + binary));
        }
    }
}
