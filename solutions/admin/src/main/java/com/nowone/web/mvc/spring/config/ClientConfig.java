package com.nowone.web.mvc.spring.config;

import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmMenuPolicy;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.CmClientRoutes;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.hr.inter.HrGroupInterService;
import com.nowone.web.mvc.spring.security.ClientNavigation;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({CommonBeanConfig.DefaultClient.class, ClientConfig.Routes.class, ClientRules.class})
public class ClientConfig {
    /** 인증 시 검증한 요청의 Client만 사용한다. 다른 앱이나 요청 파라미터의 주소를 섞지 않는다. */
    @Bean
    public ClientNavigation clientNavigation(
            CmClientResolver cmClientResolver,
            CtModelInterService ctModelInterService,
            @Qualifier("defaultAmAccessChecker") CmAccessChecker access) {
        return new ClientNavigation() {
            @Override
            public boolean allowed(Authentication authentication, String path) {
                return authentication != null
                        && authentication.getPrincipal() instanceof SecurityUserDetails details
                        && details.getUserInfo() != null
                        && access.check(details.getUserInfo().getOid(), path);
            }

            @Override
            public String resolve(Authentication authentication, Route route) {
                if (authentication == null
                        || !(authentication.getPrincipal() instanceof SecurityUserDetails details)
                        || details.getUserInfo() == null) return null;
                String clientOid =
                        cmClientResolver.resolve(details.getUserInfo().getOid(), null);
                if (clientOid == null) return null;
                Map<String, String> uris = ctModelInterService.getUriMap(clientOid);
                return uris == null ? null : uris.get(route.name());
            }
        };
    }

    @ConfigurationProperties("ssx.client")
    public record Routes(List<Mapping> mappings) implements CmClientRoutes {
        public Routes {
            mappings = mappings == null ? List.of() : List.copyOf(mappings);
        }

        @Override
        public String match(String host, String path) {
            for (Mapping mapping : mappings) {
                if (mapping.matches(host, path)) {
                    return mapping.oid();
                }
            }
            return null;
        }
    }

    public record Mapping(String host, String path, String oid) {
        public Mapping {
            if ((host == null || host.isBlank()) && (path == null || path.isBlank())) {
                throw new IllegalArgumentException("Client 매핑에는 도메인 또는 경로가 필요합니다.");
            }
            if (path != null && (!path.startsWith("/") || (path.length() > 1 && path.endsWith("/")))) {
                throw new IllegalArgumentException("Client 경로에 올바른 절대 경로를 지정하세요.");
            }
            if (oid == null || oid.isBlank()) {
                throw new IllegalArgumentException("Client 매핑에 OID가 필요합니다.");
            }
        }

        boolean matches(String serverName, String requestPath) {
            return (host == null || host.equalsIgnoreCase(serverName))
                    && (path == null
                            || path.equals("/")
                            || requestPath.equals(path)
                            || requestPath.startsWith(path + "/"));
        }
    }

    /** 앱과 메뉴 OID를 명시해 기존 공개 메뉴만 이전한다. 맞춤 조건은 솔루션에서 정책 빈으로 교체한다. */
    @Bean
    @ConditionalOnMissingBean(AmMenuPolicy.class)
    AmMenuPolicy menuPolicy(Environment environment) {
        return (client, id) -> client == null
                ? null
                : environment.getProperty("ssx.client.menu." + client + "." + id, AmMenuPolicy.Mode.class);
    }

    @Bean
    CmClientResolver clientResolver(
            CommonBeanConfig.DefaultClient defaultClient,
            Routes routes,
            CtModelInterService ctModelInterService,
            CtInterService ctInterService,
            ClientRules clientRules,
            ObjectProvider<AmModelInterService> models,
            ObjectProvider<HrGroupInterService> groups,
            Map<String, ClientRules.Condition> conditions) {
        return new RequestClientResolver(
                defaultClient.oid(),
                routes,
                ctModelInterService,
                ctInterService,
                clientRules.admission(models, groups, conditions));
    }

    /** 웹 요청에서는 개별 필드의 역할과 별도로 현재 앱의 진입 조건을 다시 검사한다. */
    @Bean
    AmAccessRestriction graphQlClientRestriction(CmClientResolver cmClientResolver) {
        return (user, path) -> path.startsWith("GQL:")
                && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes
                && cmClientResolver.resolve(user, null) == null;
    }
}
