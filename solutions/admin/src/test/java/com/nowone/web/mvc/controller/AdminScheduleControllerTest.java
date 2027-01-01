package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.scheduler.EmbeddedScheduler;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.service.CmsWebhookEventService;
import com.nowone.cms.service.worker.CmsWebhookWorker;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdminScheduleControllerTest {
    private static final String JOBS = "/adm/api/scheduler/jobs";
    private static final String WEBHOOK = JOBS + "/cms.webhook";
    private static final String INPUT = "{\"delayMillis\":60000,\"arguments\":{\"limit\":3}}";
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final CmsWebhookEventService delivery = mock(CmsWebhookEventService.class);

    @TempDir
    Path directory;

    private AnnotationConfigApplicationContext context;
    private MockMvc mvc;

    /** 실제 등록·저장·예약을 사용하고 외부 웹훅 전달과 로그인 경계만 대체한다. */
    @BeforeEach
    void open() {
        context = new AnnotationConfigApplicationContext();
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "admin",
                        Map.of(
                                "now.scheduler.enabled",
                                "true",
                                "now.scheduler.company",
                                "A",
                                "now.scheduler.directory",
                                directory.toString(),
                                "now.cms.webhook.worker.enabled",
                                "true",
                                "now.cms.webhook.worker.limit",
                                "5")));
        context.registerBean("securityLoggedInfoService", LoggedInfoService.class, () -> logged);
        context.registerBean(CmAccessChecker.class, () -> access);
        context.registerBean(CmsWebhookEventService.class, () -> delivery);
        context.register(EmbeddedScheduler.class, CmsWebhookWorker.class, AdminScheduleController.class);
        context.refresh();
        mvc = MockMvcBuilders.standaloneSetup(context.getBean(AdminScheduleController.class))
                .build();
    }

    /** 각 시험에서 등록한 주기 실행을 끝내고 다음 사례와 격리한다. */
    @AfterEach
    void close() {
        context.close();
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request, String company) {
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").compOid(company).build());
        return request.with(req -> {
            req.addUserRole("ADMIN");
            return req;
        });
    }

    private MockHttpServletRequestBuilder change(String path, String body) {
        return put(path).contentType("application/json").content(body);
    }

    /** 비회원·역할 누락·설정 권한 누락·타사 요청은 목록과 쓰기를 거절하고 예약을 만들지 않는다. */
    @Test
    void requiresCompanyAndManagementAccess() throws Exception {
        mvc.perform(get(JOBS)).andExpect(status().isUnauthorized());
        mvc.perform(admin(get(JOBS), "A")).andExpect(status().isForbidden());
        mvc.perform(admin(change(WEBHOOK, INPUT), "A")).andExpect(status().isForbidden());
        when(access.check("admin", "/adm/share-config")).thenReturn(true);
        mvc.perform(get(JOBS)).andExpect(status().isForbidden());
        mvc.perform(admin(get(JOBS), "B")).andExpect(status().isForbidden());
        mvc.perform(admin(change(WEBHOOK, INPUT), "B")).andExpect(status().isForbidden());
        assertFalse(Files.exists(directory.resolve("A")));
        assertFalse(Files.exists(directory.resolve("B")));
        verifyNoInteractions(delivery);
    }

    /** 정상 설정 뒤 미등록 이름, 회사 위조, 스크립트와 잘못된 인수를 제출해도 기존 파일과 재시작 결과를 유지한다. */
    @Test
    void preservesSavedScheduleWhenRejected() throws Exception {
        when(access.check("admin", "/adm/share-config")).thenReturn(true);
        mvc.perform(admin(get(JOBS), "A"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$[0].definition.name").value("cms.webhook"))
                .andExpect(jsonPath("$[0].definition.limits.limit").value(5));
        mvc.perform(admin(change(WEBHOOK, INPUT), "A")).andExpect(status().isNoContent());
        Path file = directory.resolve("A/cms.webhook.properties");
        byte[] saved = Files.readAllBytes(file);
        for (String body : List.of(
                INPUT.replace("limit", "script"),
                INPUT.replace("limit", "company"),
                INPUT.replace("3}", "6}"),
                INPUT.replace("3}", "0}"),
                INPUT.replace("3}", "2.5}"),
                INPUT.replace("3}", "\"run()\"}"),
                INPUT.replace("60000", "0"),
                INPUT.replace("{\"limit\":3}", "{}"),
                INPUT.replace("{\"delayMillis", "{\"script\":\"run()\",\"delayMillis"))) {
            mvc.perform(admin(change(WEBHOOK, body), "A")).andExpect(status().isBadRequest());
        }
        mvc.perform(admin(change(JOBS + "/missing", INPUT), "A")).andExpect(status().isBadRequest());
        mvc.perform(admin(change(WEBHOOK, INPUT).param("script", "run()"), "A")).andExpect(status().isBadRequest());
        assertArrayEquals(saved, Files.readAllBytes(file));
        mvc.perform(admin(get(JOBS), "A"))
                .andExpect(jsonPath("$[0].schedule.arguments.limit").value(3));
        close();
        open();
        mvc.perform(admin(get(JOBS), "A"))
                .andExpect(jsonPath("$[0].schedule.delayMillis").value(60000))
                .andExpect(jsonPath("$[0].schedule.arguments.limit").value(3));
        verifyNoInteractions(delivery);
    }
}
