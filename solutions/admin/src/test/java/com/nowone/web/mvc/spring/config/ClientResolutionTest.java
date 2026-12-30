package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.inter.impl.DefaultAmAccessChecker;
import com.nowone.am.inter.impl.GqlAmAccessChecker;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.service.impl.ResourceMenuNodeInterService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.hr.inter.HrGroupInterService;
import com.nowone.web.http.action.impl.DefaultSnsResultHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class ClientResolutionTest {
    private static final String KEY = "ssx.default.client.oid";
    private static final String USER = "user1";
    private final CtModelInterService clients = mock(CtModelInterService.class);
    private final CtInterService members = mock(CtInterService.class);
    private final AmModelInterService amModel = mock(AmModelInterService.class);
    private final HrGroupInterService groups = mock(HrGroupInterService.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @AfterEach
    void resetRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private AnnotationConfigApplicationContext start(String... properties) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(CtModelInterService.class, () -> clients);
        context.registerBean(CtInterService.class, () -> members);
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                context, "ssx.gql.access.Query.fields=company", "ssx.gql.access.Mutation.fields=edit");
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                context, "ssx.gql.access.Query.fields=company", "ssx.gql.access.Mutation.fields=edit");
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context, properties);
        if (context.getEnvironment().containsProperty("xml.path")) {
            context.register(XmlSettings.class);
        }
        context.registerBean("defaultAmAccessChecker", CmAccessChecker.class, () -> (user, path) -> false);
        context.registerBean(AmModelInterService.class, () -> amModel);
        context.registerBean(HrGroupInterService.class, () -> groups);
        context.registerBean("editorOnly", ClientRules.Condition.class, () -> (client, user) -> USER.equals(user));
        context.register(ClientConfig.class);
        context.refresh();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        return context;
    }

    @org.springframework.context.annotation.PropertySource("${xml.path}")
    static class XmlSettings {}

    private void register(String oid, String status, String restricted) {
        when(clients.getClient(oid))
                .thenReturn(CtClient.DTO
                        .builder()
                        .oid(oid)
                        .itemStatus(status)
                        .checkUserYn(restricted)
                        .startTime(0L)
                        .endTime(0L)
                        .build());
    }

    /** 호스트만 또는 경로만 매핑해도 해당 요청에만 앱을 적용하고 다른 경로에서는 기본값을 쓴다. */
    @Test
    void matchesHostAndPathAtSegmentBoundaries() {
        register("client0001", CmConst.ItemStatus.ENABLED, "N");
        register("client0002", CmConst.ItemStatus.ENABLED, "N");
        request.setServerName("ADMIN.EXAMPLE.ORG");
        request.setRequestURI("/orders");
        try (AnnotationConfigApplicationContext context = start(
                "ssx.client.mappings[0].host=admin.example.org",
                "ssx.client.mappings[0].oid=client0002",
                "ssx.client.mappings[1].path=/shop",
                "ssx.client.mappings[1].oid=client0002")) {
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            assertEquals("client0002", resolver.resolve(USER, null));
            assertNull(resolver.resolve(USER, "client0001"));
            request.setServerName("ordinary.example.org");
            assertEquals("client0001", resolver.resolve(USER, null));
            request.setRequestURI("/shop/orders");
            assertEquals("client0002", resolver.resolve(USER, null));
            request.setRequestURI("/shopping");
            assertEquals("client0001", resolver.resolve(USER, null));
            assertEquals("client0002", resolver.resolve(USER, "client0002"));
        }
    }

    /** 권한이 있는 사용자라도 유효 기간 밖의 Client로 진입할 수 없다. */
    @Test
    void deniesOutsideValidityPeriod() {
        try (AnnotationConfigApplicationContext context = start()) {
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            when(clients.getClient("expired"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .endTime(1L)
                            .build());
            when(clients.getClient("future"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .startTime(Long.MAX_VALUE)
                            .build());
            assertNull(resolver.resolve(USER, "expired"));
            assertNull(resolver.resolve(USER, "future"));
        }
    }

    private void checkHttpAndSns(CmClientResolver resolver, String expected) {
        AmResourceService resources = mock(AmResourceService.class);
        AmModelInterService model = mock(AmModelInterService.class);
        DefaultAmAccessChecker am = new DefaultAmAccessChecker(model, resources, null, resolver);

        LoginInterService login = mock(LoginInterService.class);
        DefaultSnsResultHttpAction sns = new DefaultSnsResultHttpAction(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                login,
                null,
                mock(HttpParamService.class),
                null,
                null,
                resolver,
                mock(LoginSessionInterService.class),
                "id",
                "form",
                "/adm");
        AuthCheck.Response auth = AuthCheck.Response.builder().userOid(USER).build();
        Runnable callback =
                () -> ReflectionTestUtils.invokeMethod(sns, "afterAuth", auth, request, new MockHttpServletResponse());
        assertFalse(am.check(USER, "/adm"));
        if (expected == null) {
            assertThrows(CmException.class, callback::run);
            verifyNoInteractions(resources, model, login);
        } else {
            verify(clients).getClient(expected);
            verify(resources).getByResUrl(expected, "/adm");
            callback.run();
            verify(login)
                    .login(argThat((Login.Request value) ->
                            expected.equals(value.getInfo().getClientOid())));
            verify(clients, times(2)).getClient(expected);
        }
    }

    /** 새 키 지정·생략·구 키 단독·충돌에서 일반 HTTP 권한 검사와 SNS 로그인은 새 키 또는 기본값만 사용한다. */
    @ParameterizedTest(name = "newKeyOnly({index})")
    @CsvSource({"client0002,,client0002", ",,client0001", ",legacy,client0001", "client0002,legacy,client0002"})
    void newKeyOnly(String current, String legacy, String expected) {
        register(expected, CmConst.ItemStatus.ENABLED, "N");
        try (AnnotationConfigApplicationContext context = start(
                current == null ? "test.empty=true" : KEY + "=" + current,
                legacy == null ? "test.none=true" : "default.client.oid=" + legacy)) {
            checkHttpAndSns(context.getBean(CmClientResolver.class), expected);
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            when(amModel.listRoles(USER)).thenReturn(List.of("admin"));
            org.junit.jupiter.api.Assertions.assertTrue(graphQl(context).check(USER, "GQL:Query.company"));
            verify(clients, times(3)).getClient(expected);
            new ResourceMenuNodeInterService(amModel, resolver).getList(Map.of("userOid", USER));
            verify(amModel).listMenus(USER, expected);
        }
    }

    /** 운영 XML의 기본값을 읽고 파일만 변경한 뒤 컨텍스트를 다시 시작하면 일반 HTTP와 SNS가 변경값을 사용한다. */
    @Test
    void reloadServerXml(@TempDir Path directory) throws Exception {
        Path xml = directory.resolve("cfg.server.settings.xml");
        Files.copy(Path.of("src/main/resources/config/cfg.server.settings.xml"), xml);
        for (String oid : List.of("client0001", "client0002")) {
            Properties settings = new Properties();
            try (java.io.InputStream input = Files.newInputStream(xml)) {
                settings.loadFromXML(input);
            }
            assertEquals(oid, settings.getProperty(KEY));
            register(oid, CmConst.ItemStatus.ENABLED, "N");
            try (AnnotationConfigApplicationContext context = start("xml.path=" + xml.toUri())) {
                checkHttpAndSns(context.getBean(CmClientResolver.class), oid);
            }
            Files.writeString(
                    xml,
                    Files.readString(xml).replace("key=\"" + KEY + "\">client0001", "key=\"" + KEY + "\">client0002"));
        }
    }

    /** 기본 앱이 유효해도 매핑된 앱이 미등록·비활성·권한 없음이면 일반 HTTP와 SNS에서 모두 거부한다. */
    @ParameterizedTest(name = "mappedClientWinsOrDenies({index})")
    @CsvSource({"unknown", "disabled", "forbidden", "client0002"})
    void mappedClientWinsOrDenies(String oid) {
        register("client0001", CmConst.ItemStatus.ENABLED, "N");
        register("disabled", CmConst.ItemStatus.DISABLED, "N");
        register("forbidden", CmConst.ItemStatus.ENABLED, "Y");
        register("client0002", CmConst.ItemStatus.ENABLED, "N");
        request.setServerName("admin.example.org");
        request.setRequestURI("/shop/orders");
        try (AnnotationConfigApplicationContext context = start(
                "ssx.client.mappings[0].host=admin.example.org",
                "ssx.client.mappings[0].path=/shop",
                "ssx.client.mappings[0].oid=" + oid)) {
            checkHttpAndSns(context.getBean(CmClientResolver.class), oid.equals("client0002") ? oid : null);
            verify(clients, never()).getClient("client0001");
        }
    }

    /** 키 생략 시 기본 앱도 존재·활성·사용자 권한 조건을 만족해야 한다. */
    @Test
    void defaultNeedsPermission() {
        try (AnnotationConfigApplicationContext context = start()) {
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            assertNull(resolver.resolve(USER, null));
            register("client0001", CmConst.ItemStatus.DISABLED, "N");
            assertNull(resolver.resolve(USER, null));
            register("client0001", CmConst.ItemStatus.ENABLED, "Y");
            assertNull(resolver.resolve(USER, null));
            when(members.isExistUser("client0001", USER)).thenReturn(true);
            assertEquals("client0001", resolver.resolve(USER, null));
            assertNull(resolver.resolve(USER, "unknown"));
            assertNull(resolver.resolve(USER, " "));
        }
    }

    private GqlAmAccessChecker graphQl(AnnotationConfigApplicationContext context) {
        return new GqlAmAccessChecker(
                amModel,
                List.of("admin"),
                context.getBean(CmAccessChecker.class),
                context.getEnvironment(),
                context.getBeanProvider(AmAccessRestriction.class).stream().toList());
    }

    /** 접속 도중 회사·그룹·역할·권한·사용자 소속 변경을 웹과 GraphQL에서 매번 재판정한다. */
    @Test
    void restrictsExistingSession() {
        register("east", CmConst.ItemStatus.ENABLED, "Y");
        when(members.isExistUser("east", USER)).thenReturn(true);
        when(amModel.listRoles(USER)).thenReturn(List.of("admin"));
        when(amModel.listPerms(USER)).thenReturn(List.of("read"));
        when(groups.hasActiveMembership(
                        org.mockito.ArgumentMatchers.eq(USER),
                        org.mockito.ArgumentMatchers.eq(List.of("editor")),
                        org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(true);
        try (AnnotationConfigApplicationContext context = start(
                KEY + "=east",
                "ssx.client.rules.east.companies=company",
                "ssx.client.rules.east.groups=editor",
                "ssx.client.rules.east.users=user1",
                "ssx.client.rules.east.roles=admin",
                "ssx.client.rules.east.permissions=read")) {
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            GqlAmAccessChecker checker = graphQl(context);
            assertNull(resolver.resolve(USER, null));
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("request", "session", "company"))
                    .run(() -> {
                        assertEquals("east", resolver.resolve(USER, null));
                        org.junit.jupiter.api.Assertions.assertTrue(checker.check(USER, "GQL:Mutation.edit"));
                        when(groups.hasActiveMembership(
                                        org.mockito.ArgumentMatchers.eq(USER),
                                        org.mockito.ArgumentMatchers.eq(List.of("editor")),
                                        org.mockito.ArgumentMatchers.anyLong()))
                                .thenReturn(false);
                        assertNull(resolver.resolve(USER, null));
                        when(groups.hasActiveMembership(
                                        org.mockito.ArgumentMatchers.eq(USER),
                                        org.mockito.ArgumentMatchers.eq(List.of("editor")),
                                        org.mockito.ArgumentMatchers.anyLong()))
                                .thenReturn(true);
                        when(amModel.listPerms(USER)).thenReturn(List.of());
                        assertFalse(checker.check(USER, "GQL:Mutation.edit"));
                        when(amModel.listPerms(USER)).thenReturn(List.of("read"));
                        when(members.isExistUser("east", USER)).thenReturn(false);
                        assertNull(resolver.resolve(USER, null));
                        assertFalse(checker.check(USER, "GQL:Mutation.edit"));
                    });
        }
    }

    /** 공개 앱도 CT 기간과 소속 검사를 우회하지 않으며 맞춤 조건은 미등록 시 거절한다. */
    @Test
    void publicAndCustomConditions() {
        for (String client : List.of("open", "closed", "custom", "missing"))
            register(client, CmConst.ItemStatus.ENABLED, "N");
        try (AnnotationConfigApplicationContext context = start(
                "ssx.client.rules.open.public-access=true",
                "ssx.client.rules.custom.condition=editorOnly",
                "ssx.client.rules.missing.condition=unknown")) {
            CmClientResolver resolver = context.getBean(CmClientResolver.class);
            assertEquals("open", resolver.resolve(null, "open"));
            assertNull(resolver.resolve(null, "closed"));
            assertEquals("custom", resolver.resolve(USER, "custom"));
            assertNull(resolver.resolve("other", "custom"));
            assertNull(resolver.resolve(USER, "missing"));
            register("open", CmConst.ItemStatus.ENABLED, "Y");
            assertNull(resolver.resolve(null, "open"));
        }
    }
}
