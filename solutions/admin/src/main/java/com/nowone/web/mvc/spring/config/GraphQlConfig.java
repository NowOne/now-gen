package com.nowone.web.mvc.spring.config;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.graphql.crypto.GraphqlDataCryptoService;
import com.nowone.cm.graphql.crypto.impl.DefaultGraphqlDataCryptoService;
import com.nowone.cm.graphql.filter.CmGraphQlCryptoInterceptor;
import com.nowone.cm.service.LoggedInfoService;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.scalars.ExtendedScalars;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

@Slf4j
@Configuration("graphQlConfig")
public class GraphQlConfig {

    @Bean
    RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder
                .scalar(ExtendedScalars.GraphQLLong)
                .scalar(ExtendedScalars.GraphQLBigDecimal)
                .scalar(ExtendedScalars.Date)
                .scalar(ExtendedScalars.DateTime);
    }

    @Bean
    GraphQlSourceBuilderCustomizer graphQlSourceBuilderCustomizer(
            @Qualifier("securityLoggedInfoService") LoggedInfoService logged,
            @Value("${ssx.web.field-roles:}") String fieldRoles) {
        return builder -> builder.instrumentation(
                        Arrays.asList(new MaxQueryDepthInstrumentation(12), new GraphQlFieldPolicy(logged, fieldRoles)))
                .inspectSchemaMappings(report -> log.info(report.toString()));
    }

    @Bean
    CmGraphQlCryptoInterceptor cmGraphQlCryptoInterceptor(CryptoService cryptoService) {
        GraphqlDataCryptoService graphqlDataCryptoService = new DefaultGraphqlDataCryptoService(cryptoService);

        return new CmGraphQlCryptoInterceptor(graphqlDataCryptoService);
    }
}
