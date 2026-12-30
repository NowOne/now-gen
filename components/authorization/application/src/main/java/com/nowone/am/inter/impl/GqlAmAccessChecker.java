package com.nowone.am.inter.impl;

import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.util.StringCheck;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

/** 전역 역할을 통과한 요청에도 타입·필드별 추가 제한과 연결한 화면 권한을 적용한다. */
@Service("gqlAmAccessChecker")
public class GqlAmAccessChecker implements CmAccessChecker {
    private static final String PREFIX = "ssx.gql.access.";
    private static final java.util.regex.Pattern OPERATION =
            java.util.regex.Pattern.compile("GQL:[A-Za-z_][A-Za-z0-9_]*[.][A-Za-z_][A-Za-z0-9_]*");
    private final AmModelInterService amModelInterService;
    private final List<String> roleList;
    private final CmAccessChecker cmAccessChecker;
    private final Environment environment;
    private final List<AmAccessRestriction> restrictions;

    public GqlAmAccessChecker(
            AmModelInterService amModelInterService,
            @Value("${ssx.gql.access.list:roleoid0001}") List<String> roleList,
            @Qualifier("defaultAmAccessChecker") CmAccessChecker cmAccessChecker,
            Environment environment,
            List<AmAccessRestriction> restrictions) {
        this.amModelInterService = amModelInterService;
        this.roleList = roleList;
        this.cmAccessChecker = cmAccessChecker;
        this.environment = environment;
        this.restrictions = List.copyOf(restrictions);
    }

    @Override
    public boolean check(String userOid, String requestPath) {
        if (StringCheck.isEmpty(userOid, true) || StringCheck.isEmpty(requestPath, true)) return false;
        if (!OPERATION.matcher(requestPath).matches()) return false;
        String required = environment.getProperty(PREFIX + requestPath.substring(4) + ".requires");
        if (required != null) {
            String dependency = "GQL:" + required;
            // 선행 동작 한 단계만 허용한다. 순환이나 중첩 설정은 닫힌 상태로 처리한다.
            if (!OPERATION.matcher(dependency).matches()
                    || environment.containsProperty(PREFIX + required + ".requires")
                    || !allows(userOid, dependency)) return false;
        }
        return allows(userOid, requestPath);
    }

    private boolean allows(String userOid, String requestPath) {
        if (restrictions.stream().anyMatch(rule -> rule.denies(userOid, requestPath))) return false;
        List<String> levels = levels(requestPath);
        for (String level : levels) {
            if (environment.getProperty(level + "blocked", Boolean.class, false)
                    || members(level + "denied-users").contains(userOid)) return false;
        }

        List<String> roles = amModelInterService.listRoles(userOid);
        if (roles == null || roles.isEmpty() || Collections.disjoint(roles, roleList)) return false;

        String field = requestPath.substring(requestPath.indexOf('.') + 1);
        boolean mapped = members(levels.getFirst() + "fields").contains(field);
        for (String level : levels) {
            if (environment.containsProperty(level + "roles")) {
                mapped = true;
                if (Collections.disjoint(roles, members(level + "roles"))) return false;
            }
            String path = environment.getProperty(level + "resource");
            if (path != null) {
                mapped = true;
                if (path.isBlank() || !cmAccessChecker.check(userOid, path)) return false;
            }
        }
        return mapped || !environment.getProperty(PREFIX + "require-mapping", Boolean.class, true);
    }

    private List<String> levels(String path) {
        String name = path.substring(4);
        int separator = name.indexOf('.');
        return List.of(PREFIX + name.substring(0, separator) + ".", PREFIX + name + ".");
    }

    private List<String> members(String property) {
        return Arrays.stream(environment.getProperty(property, "").split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }
}
