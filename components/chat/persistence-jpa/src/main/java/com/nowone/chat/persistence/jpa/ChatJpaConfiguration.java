package com.nowone.chat.persistence.jpa;

import com.nowone.chat.persistence.ChatRepository;
import com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver;
import com.nowone.cm.tenant.SchemaMultiTenantConnectionProvider;
import jakarta.persistence.EntityManager;
import java.util.Map;
import javax.sql.DataSource;
import org.hibernate.cfg.MultiTenancySettings;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EntityScan(basePackageClasses = ChatRoomEntity.class)
@ConditionalOnMissingBean(ChatRepository.class)
public class ChatJpaConfiguration {
    @Bean
    HibernatePropertiesCustomizer chatSchemas(DataSource dataSource) {
        return properties -> {
            properties.putIfAbsent(
                    MultiTenancySettings.MULTI_TENANT_CONNECTION_PROVIDER,
                    new SchemaMultiTenantConnectionProvider(dataSource));
            properties.putIfAbsent(
                    MultiTenancySettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
                    new SchemaCurrentTenantIdentifierResolver(Map.of()));
        };
    }

    @Bean
    ChatRepository chatRepository(EntityManager entityManager) {
        return new JpaChatRepository(entityManager);
    }
}
