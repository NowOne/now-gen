package com.nowone.web.mvc.spring.config;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNodeService;
import com.nowone.cm.tree.impl.AdminLTEPathNodeService;
import com.nowone.common.service.impl.ResourceMenuNodeInterService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@Configuration(proxyBeanMethods = false)
@Import(ClientConfig.class)
public class CommonBeanConfig {

    @ConfigurationProperties("ssx.default.client")
    public record DefaultClient(@DefaultValue("client0001") String oid) {}

    @Primary
    @Bean(name = "defaultIdGenerator")
    IdGenerator defaultIdGenerator() {
        return new DefaultIdGenerator();
    }

    @Bean(name = "resourceMenuNodeService")
    MenuNodeService resourceMenuNodeService(
            AmModelInterService amModelInterService, CmClientResolver cmClientResolver) {
        return new ResourceMenuNodeInterService(amModelInterService, cmClientResolver);
    }

    @Bean(name = "adminLTEPathNodeService")
    PathNodeService pathNodeService() {
        return new AdminLTEPathNodeService();
    }

    @Primary
    @Bean(name = "httpModelService")
    protected HttpModelService httpModelService(
            @Qualifier("defaultHttpModelService") HttpModelService defaultHttpModelService) {
        return defaultHttpModelService;
    }

    @Bean(name = "commonValidator")
    protected LocalValidatorFactoryBean commonValidator() {
        return new LocalValidatorFactoryBean();
    }

    @Primary
    @Bean(name = "keyPairService")
    protected KeyPairService keyPairService(@Qualifier("defaultKeyPairInterService") KeyPairService keyPairService) {
        return keyPairService;
    }

    @Bean(name = "serverKeyPairService")
    protected KeyPairService serverKeyPairService(
            @Qualifier("serverKeyPairInterService") KeyPairService keyPairService) {
        return keyPairService;
    }
}
