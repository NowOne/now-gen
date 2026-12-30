package com.nowone.am.inter.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.service.CmAccessChecker;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

class GqlAmAccessCheckerTest {
    /** 전역 허용 역할을 유지해도 읽기, 복원, 명시적 거부와 미등록 동작은 독립 판정한다. */
    @Test
    void deniesUndeclaredAndUnassignedOperations() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            AmModelInterService model = mock(AmModelInterService.class);
            CmAccessChecker screen = mock(CmAccessChecker.class);
            context.registerBean(AmModelInterService.class, () -> model);
            context.registerBean("defaultAmAccessChecker", CmAccessChecker.class, () -> screen);
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource(
                            "policy",
                            Map.of(
                                    "ssx.gql.access.require-mapping", "true",
                                    "ssx.gql.access.ShareHistoryQuery.roles", "reader",
                                    "ssx.gql.access.ShareHistoryQuery.get.denied-users", "user",
                                    "ssx.gql.access.ShareHistoryQuery.count.blocked", "true",
                                    "ssx.gql.access.ShareHistoryMutation.rollback.roles", "restore",
                                    "ssx.gql.access.ShareHistoryMutation.rollback.resource", "/adm/restore")));
            context.register(GqlAmAccessChecker.class);
            context.refresh();
            CmAccessChecker checker = context.getBean("gqlAmAccessChecker", CmAccessChecker.class);
            when(model.listRoles("user")).thenReturn(List.of("roleoid0001", "reader"));
            assertTrue(checker.check("user", "GQL:ShareHistoryQuery.list"));
            assertFalse(checker.check("user", "GQL:ShareHistoryQuery.get"));
            assertFalse(checker.check("user", "GQL:ShareHistoryQuery.count"));
            assertFalse(checker.check("user", "GQL:LoginHistoryQuery.list"));
            assertFalse(checker.check("user", "GQL:ShareHistoryMutation.rollback"));
            when(model.listRoles("user")).thenReturn(List.of("roleoid0001", "reader", "restore"));
            assertFalse(checker.check("user", "GQL:ShareHistoryMutation.rollback"));
            when(screen.check("user", "/adm/restore")).thenReturn(true);
            assertTrue(checker.check("user", "GQL:ShareHistoryMutation.rollback"));
            when(model.listRoles("user")).thenReturn(List.of("roleoid0001", "reader"));
            assertFalse(checker.check("user", "GQL:ShareHistoryMutation.rollback"));
        }
    }

    /** 전역 관리자 역할만으로 미등록 타입과 필드를 허용하지 않는다. 솔루션이 추가한 필드는 별도 등록한다. */
    @Test
    void rejectsUnmappedByDefault() {
        AmModelInterService roles = mock(AmModelInterService.class);
        when(roles.listRoles("admin")).thenReturn(List.of("admin"));
        var environment = new org.springframework.core.env.StandardEnvironment();
        environment
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "registered",
                        Map.of(
                                "ssx.gql.access.Probe.fields",
                                "get,list",
                                "ssx.gql.access.Probe.restore.roles",
                                "admin")));
        var checker = new GqlAmAccessChecker(roles, List.of("admin"), (user, path) -> true, environment, List.of());
        assertTrue(checker.check("admin", "GQL:Probe.get"));
        assertTrue(checker.check("admin", "GQL:Probe.restore"));
        assertFalse(checker.check("admin", "GQL:Probe.export"));
        assertFalse(checker.check("admin", "GQL:Unregistered.get"));
        assertFalse(checker.check("admin", "GQL:Probe.get.nested"));
        assertFalse(checker.check("admin", "GQL:Probe"));
    }

    /** 사전 검증 API도 쓰기 동작의 강제 차단·대상 거부·허용 역할을 모두 확인한다. */
    @Test
    void rechecksRequiredOperation() {
        AmModelInterService roles = mock(AmModelInterService.class);
        when(roles.listRoles("admin")).thenReturn(List.of("admin"));
        var environment = new org.springframework.core.env.StandardEnvironment();
        var rules = new java.util.HashMap<String, Object>();
        rules.put("ssx.gql.access.Probe.fields", "add,validate");
        rules.put("ssx.gql.access.Probe.validate.requires", "Probe.add");
        environment.getPropertySources().addFirst(new MapPropertySource("policy", rules));
        var checker = new GqlAmAccessChecker(roles, List.of("admin"), (user, path) -> true, environment, List.of());
        assertTrue(checker.check("admin", "GQL:Probe.validate"));
        for (var rule : Map.of(
                        "blocked", "true", "denied-users", "admin", "roles", "other", "requires", "Probe.validate")
                .entrySet()) {
            String key = "ssx.gql.access.Probe.add." + rule.getKey();
            rules.put(key, rule.getValue());
            assertFalse(checker.check("admin", "GQL:Probe.validate"));
            rules.remove(key);
        }
    }
}
