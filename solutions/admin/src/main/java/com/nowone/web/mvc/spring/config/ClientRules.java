package com.nowone.web.mvc.spring.config;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.hr.inter.HrGroupInterService;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 동일 종류 안에서는 하나 이상, 서로 다른 조건은 모두 충족해야 한다. */
@ConfigurationProperties("ssx.client")
public record ClientRules(Map<String, Rule> rules) {
    public ClientRules {
        rules = rules == null ? Map.of() : Map.copyOf(rules);
    }

    public record Rule(
            boolean publicAccess,
            List<String> companies,
            List<String> users,
            List<String> groups,
            List<String> roles,
            List<String> permissions,
            String condition,
            String theme,
            String layout) {
        public Rule {
            if (theme != null && !List.of("light", "dark").contains(theme))
                throw new IllegalArgumentException("Client 테마 오류");
            if (layout != null && !List.of("expanded", "compact").contains(layout))
                throw new IllegalArgumentException("Client 배치 오류");
        }
    }

    /** 솔루션별 추가 진입 조건을 지정한다. 이름이 등록되지 않은 조건은 거부한다. */
    @FunctionalInterface
    public interface Condition {
        /** 현재 요청에서 해당 사용자와 앱을 허용할 수 있는지 판정한다. */
        boolean allows(String clientOid, String userOid);
    }

    Condition admission(
            ObjectProvider<AmModelInterService> models,
            ObjectProvider<HrGroupInterService> groups,
            Map<String, Condition> conditions) {
        return (client, user) -> {
            Rule rule = rules.get(client);
            boolean authenticated = user != null && !user.isBlank();
            if (rule == null) return authenticated;
            if (!authenticated
                    && (!rule.publicAccess()
                            || rule.users() != null
                            || rule.groups() != null
                            || rule.roles() != null
                            || rule.permissions() != null)) return false;
            CmRequestContext context = CmScopedHelper.ctx();
            if (rule.companies() != null
                    && (context == null
                            || context.getCompOid() == null
                            || !rule.companies().contains(context.getCompOid()))) return false;
            if (rule.users() != null && !rule.users().contains(user)) return false;
            if (rule.groups() != null
                    && (rule.groups().isEmpty()
                            || !groups.getObject()
                                    .hasActiveMembership(user, rule.groups(), System.currentTimeMillis())))
                return false;
            if (rule.roles() != null
                    && !matches(rule.roles(), models.getObject().listRoles(user))) return false;
            if (rule.permissions() != null
                    && !matches(rule.permissions(), models.getObject().listPerms(user))) return false;
            if (rule.condition() == null) return true;
            Condition condition = conditions.get(rule.condition());
            return condition != null && condition.allows(client, user);
        };
    }

    private static boolean matches(List<String> required, List<String> actual) {
        return actual != null && !Collections.disjoint(required, actual);
    }
}
