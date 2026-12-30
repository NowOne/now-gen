package com.nowone.web.mvc.spring.config;

import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.service.LoggedInfoService;
import graphql.execution.instrumentation.InstrumentationState;
import graphql.execution.instrumentation.SimplePerformantInstrumentation;
import graphql.execution.instrumentation.parameters.InstrumentationFieldFetchParameters;
import graphql.schema.DataFetcher;
import graphql.schema.GraphQLNamedType;
import java.util.HashMap;
import java.util.Map;

/** 별칭이나 개인 보기 설정과 무관하게 실제 스키마의 필드명과 인증 주체로 판단한다. */
final class GraphQlFieldPolicy extends SimplePerformantInstrumentation {
    private final LoggedInfoService logged;
    private final Map<String, String> roles = new HashMap<>();

    GraphQlFieldPolicy(LoggedInfoService logged, String config) {
        this.logged = logged;
        if (config.isBlank()) return;
        for (String entry : config.split(",")) {
            String[] parts = entry.trim().split("=", 2);
            if (parts.length != 2
                    || !parts[0].matches("[a-zA-Z_][a-zA-Z0-9_]*\\.[a-zA-Z_][a-zA-Z0-9_]*")
                    || parts[1].isBlank()
                    || roles.putIfAbsent(parts[0], parts[1].trim()) != null) {
                throw new IllegalArgumentException("ssx.web.field-roles 설정을 확인하세요.");
            }
        }
    }

    @Override
    public DataFetcher<?> instrumentDataFetcher(
            DataFetcher<?> fetcher, InstrumentationFieldFetchParameters params, InstrumentationState state) {
        var field = params.getEnvironment();
        if (!(field.getParentType() instanceof GraphQLNamedType type)) return fetcher;
        String name = field.getFieldDefinition().getName();
        if ("LoginUserInfo".equals(type.getName()) && FieldGrade.of(name) == FieldGrade.SECRET) {
            return environment -> null;
        }
        if (roles.isEmpty()) return fetcher;
        String required = roles.get(type.getName() + "." + name);
        if (required == null) return fetcher;
        return environment -> {
            var actor = logged.loginUser();
            if (actor == null
                    || actor.getRoleList() == null
                    || !actor.getRoleList().contains(required)) return null;
            return fetcher.get(environment);
        };
    }
}
