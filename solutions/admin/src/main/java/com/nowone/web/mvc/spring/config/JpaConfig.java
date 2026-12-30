package com.nowone.web.mvc.spring.config;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver;
import com.nowone.cm.tenant.SchemaMultiTenantConnectionProvider;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = {"com.nowone"})
@EnableJpaRepositories(basePackages = {"com.nowone"})
// @EnableTransactionManagement
public class JpaConfig {

    @Bean
    protected CurrentTenantIdentifierResolver<String> tenantIdentifierResolver(DataSource ds) {

        String defaultSchema = CmConst.Tenant.NO_SCHEMA;
        try (Connection connection = ds.getConnection()) {
            defaultSchema = connection.getSchema();
        } catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        Map<String, String> schemaMap = new HashMap<>();

        return new SchemaCurrentTenantIdentifierResolver(defaultSchema, schemaMap);
    }

    @Bean
    protected MultiTenantConnectionProvider<String> multiTenantConnectionProvider(DataSource ds) {
        return new SchemaMultiTenantConnectionProvider(ds); // 내부에서 connection.setSchema(...)
    }

    @Bean
    protected HibernatePropertiesCustomizer multiTenancyCustomizer(
            MultiTenantConnectionProvider<String> mtProvider, CurrentTenantIdentifierResolver<String> tenantResolver) {
        return (Map<String, Object> props) -> {
            props.put(org.hibernate.cfg.Environment.MULTI_TENANT_CONNECTION_PROVIDER, mtProvider);
            props.put(org.hibernate.cfg.Environment.MULTI_TENANT_IDENTIFIER_RESOLVER, tenantResolver);
        };
    }
}
