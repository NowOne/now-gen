package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.inter.impl.GqlAmAccessChecker;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.graphql.exception.CmGraphQLException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** 같은 사용자의 일반 리소스 권한과 GraphQL 역할을 서로 반대로 구성해 판정기 오배선을 검출한다. */
class AmAuthorizationWiringTest {
    private static final String CLIENT = "wiring-test-client";
    private static final String USER = "user-1";
    private static final String RESOURCE_PATH = "/adm/test-resource";
    private final AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();

    @BeforeEach
    void setUp() {
        context.setServletContext(new MockServletContext());
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                context,
                "ssx.default.client.oid=" + CLIENT,
                "ssx.gql.access.Probe.fields=read",
                "ssx.gql.access.Probe.restore.resource=" + RESOURCE_PATH,
                "ssx.gql.access.Probe.restore.roles=restorer",
                "ssx.gql.access.ShareHistoryQuery.list.roles=history-reader",
                "ssx.gql.access.LoginHistoryQuery.list.roles=login-reader",
                "ssx.gql.access.ShareHistoryMutation.rollback.roles=restorer");
        context.register(ProbeConfiguration.class);
        AdminSecurityTestContext.register(context);
        context.refresh();
    }

    private void registerEnabledClient() {
        when(context.getBean(CtModelInterService.class).getClient(CLIENT))
                .thenReturn(CtClient.DTO
                        .builder()
                        .oid(CLIENT)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
    }

    /** 기본 Client가 미등록이어도 GraphQL은 허용 역할의 보유 여부로 판정하고 Client와 사용자 매핑을 조회하지 않는다. */
    @ParameterizedTest
    @CsvSource({"roleoid0001, true", "other-role, false"})
    void graphQlChecksRolesWithoutResolvingClient(String role, boolean allowed) {
        loginWithRoles(List.of(role));

        assertEquals(allowed, context.getBean(GqlAmAccessChecker.class).check(USER, "GQL:Probe.read"));
        verifyNoInteractions(context.getBean(CtModelInterService.class), context.getBean(CtInterService.class));
    }

    @AfterEach
    void close() {
        context.close();
    }

    /** 기본값과 다른 Client를 지정하면 인증과 메뉴에 주입되는 설정도 AM과 같은 OID를 사용한다. */
    @Test
    void defaultClientUsesConfiguredAmClient() {
        assertEquals(
                CLIENT, context.getBean(CommonBeanConfig.DefaultClient.class).oid());
    }

    @Test
    void anonymousGraphQlRequestStopsBeforeRoleLookupAndBusinessOperation() {
        // 로그인 정보가 없는 요청은 역할 조회와 업무 호출에 앞서 종료된다.
        CmGraphQLException denied = assertThrows(
                CmGraphQLException.class,
                () -> context.getBean(ProbeMapping.class).read());
        assertEquals(CmErrorCode.NOT_LOGIN.getErrorId(), denied.getExtensions().get("error"));
        verifyNoInteractions(context.getBean(AmModelInterService.class), context.getBean(Runnable.class));
    }

    /** 일반 화면 권한이 일치해도 GraphQL 허용 역할이 없으면 업무 호출을 거부한다. */
    @Test
    void matchingPermissionAllowsOrdinaryAccessButMissingRoleDeniesGraphQl() {
        registerEnabledClient();
        loginWithRoles(List.of("other-role"));
        AmResource.DTO resource = AmResource.DTO
                .builder()
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .permHashOid("test-hash")
                .build();
        when(context.getBean(AmModelInterService.class).listPerms(USER)).thenReturn(List.of("read"));
        when(context.getBean(AmPermHashService.class).listPerms("test-hash")).thenReturn(List.of("read"));
        when(context.getBean(AmResourceService.class).getByResUrl(CLIENT, RESOURCE_PATH))
                .thenReturn(resource);
        assertTrue(context.getBean(CmAccessChecker.class).check(USER, RESOURCE_PATH));

        CmGraphQLException denied = assertThrows(
                CmGraphQLException.class,
                () -> context.getBean(ProbeMapping.class).read());
        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(), denied.getExtensions().get("error"));
        verifyNoInteractions(context.getBean(Runnable.class));
    }

    /** 일반 화면이 미등록이어도 GraphQL 허용 역할이 있으면 업무를 한 번 실행한다. */
    @Test
    void missingResourceDeniesOrdinaryAccessButAllowedRoleCanInvokeGraphQl() {
        registerEnabledClient();
        loginWithRoles(List.of("roleoid0001"));
        assertFalse(context.getBean(CmAccessChecker.class).check(USER, RESOURCE_PATH));
        verify(context.getBean(AmResourceService.class)).getByResUrl(CLIENT, RESOURCE_PATH);

        context.getBean(ProbeMapping.class).read();
        verify(context.getBean(Runnable.class)).run();
    }

    /** 같은 로그인 세션에서 여러 역할 중 복원 역할만 부여하고 회수한다. 화면과 API, 직접 판정을 비교한다. */
    @Test
    void rechecksRoleAndMappedResourceAfterRevocation() {
        registerEnabledClient();
        loginWithRoles(List.of("roleoid0001", "viewer"));
        AmModelInterService model = context.getBean(AmModelInterService.class);
        CmAccessChecker screen = context.getBean(CmAccessChecker.class);
        CmAccessChecker graph = context.getBean("gqlAmAccessChecker", CmAccessChecker.class);
        ProbeMapping probe = context.getBean(ProbeMapping.class);
        when(context.getBean(AmResourceService.class).getByResUrl(CLIENT, RESOURCE_PATH))
                .thenReturn(AmResource.DTO
                        .builder()
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .permHashOid("hash")
                        .build());
        when(context.getBean(AmPermHashService.class).listPerms("hash")).thenReturn(List.of("restore"));
        for (boolean grant : List.of(false, true, false)) {
            when(model.listPerms(USER)).thenReturn(grant ? List.of("view", "restore") : List.of("view"));
            when(model.listRoles(USER))
                    .thenReturn(
                            grant ? List.of("roleoid0001", "viewer", "restorer") : List.of("roleoid0001", "viewer"));
            assertEquals(grant, screen.check(USER, RESOURCE_PATH));
            assertEquals(grant, graph.check(USER, "GQL:Probe.restore"));
            if (grant) probe.restore();
            else assertThrows(CmGraphQLException.class, probe::restore);
        }
        verify(context.getBean(Runnable.class), times(1)).run();
    }

    /** 이력 종류별 조회와 복원은 별도 권한이고 연결한 자원이 없으면 역할만으로 호출할 수 없다. */
    @Test
    void separatesHistoryReadersAndRestoration() {
        registerEnabledClient();
        loginWithRoles(List.of("roleoid0001", "history-reader"));
        CmAccessChecker graph = context.getBean("gqlAmAccessChecker", CmAccessChecker.class);
        assertTrue(graph.check(USER, "GQL:ShareHistoryQuery.list"));
        assertFalse(graph.check(USER, "GQL:LoginHistoryQuery.list"));
        assertFalse(graph.check(USER, "GQL:ShareHistoryMutation.rollback"));
        loginWithRoles(List.of("roleoid0001", "restorer"));
        assertThrows(CmGraphQLException.class, context.getBean(ProbeMapping.class)::restore);
        verifyNoInteractions(context.getBean(Runnable.class));
    }

    /** 솔루션이 화면을 강제 차단하면 직접 API와 화면 모두 허용 권한보다 차단을 우선한다. */
    @Test
    void appliesSolutionDenialBeforeAllow() {
        registerEnabledClient();
        loginWithRoles(List.of("roleoid0001", "restorer"));
        when(context.getBean("restriction", AmAccessRestriction.class).denies(USER, RESOURCE_PATH))
                .thenReturn(true);
        assertFalse(context.getBean(CmAccessChecker.class).check(USER, RESOURCE_PATH));
        assertThrows(CmGraphQLException.class, context.getBean(ProbeMapping.class)::restore);
        verifyNoInteractions(context.getBean(Runnable.class), context.getBean(AmResourceService.class));
    }

    private void loginWithRoles(List<String> roles) {
        LoggedInfoService loggedInfoService = context.getBean(LoggedInfoService.class);
        CmUserInfo user = mock(CmUserInfo.class);
        when(user.getOid()).thenReturn(USER);
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(user);
        when(context.getBean(AmModelInterService.class).listRoles(USER)).thenReturn(roles);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableAspectJAutoProxy
    static class ProbeConfiguration {
        @Bean
        AmAccessRestriction restriction() {
            return mock(AmAccessRestriction.class);
        }

        @Bean
        Runnable businessOperation() {
            return mock(Runnable.class);
        }

        @Bean
        ProbeMapping probeMapping(Runnable businessOperation) {
            return new ProbeMapping(businessOperation);
        }
    }

    @SchemaMapping(typeName = "Probe")
    static class ProbeMapping {
        private final Runnable businessOperation;

        ProbeMapping(Runnable businessOperation) {
            this.businessOperation = businessOperation;
        }

        @SchemaMapping
        public void restore() {
            businessOperation.run();
        }

        @SchemaMapping
        public void read() {
            businessOperation.run();
        }
    }
}
