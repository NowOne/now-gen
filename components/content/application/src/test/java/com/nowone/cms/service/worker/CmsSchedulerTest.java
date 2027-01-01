package com.nowone.cms.service.worker;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.scheduler.EmbeddedScheduler;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cms.service.CmsContentPubEventService;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;

class CmsSchedulerTest {
    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    static class Scheduling {}

    static AnnotationConfigApplicationContext start(
            boolean installed, Map<String, Object> settings, CmsContentPubEventService service) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "cms",
                        Map.of(
                                "now.cms.pub-event.worker.enabled", "true",
                                "now.cms.pub-event.worker.comp-oids", "company,company",
                                "now.cms.pub-event.worker.limit", "7",
                                "now.cms.pub-event.worker.fixed-delay", "60000")));
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("jobs", settings));
        context.registerBean(CmsContentPubEventService.class, () -> service);
        context.register(Scheduling.class, CmsContentPubEventWorker.class);
        if (installed) {
            assertTrue(org.springframework.boot.context.annotation.ImportCandidates.load(
                            org.springframework.boot.autoconfigure.AutoConfiguration.class, context.getClassLoader())
                    .getCandidates()
                    .contains(EmbeddedScheduler.class.getName()));
            context.register(EmbeddedScheduler.class);
        }
        context.refresh();
        return context;
    }

    private void checkSingleTrigger(boolean installed, Map<String, Object> settings) throws InterruptedException {
        CmsContentPubEventService service = mock(CmsContentPubEventService.class);
        CountDownLatch called = new CountDownLatch(1);
        AtomicReference<String> company = new AtomicReference<>();
        doAnswer(call -> {
                    company.set(CmScopedHelper.ctx().getCompOid());
                    called.countDown();
                    return null;
                })
                .when(service)
                .processDue(7);
        try (AnnotationConfigApplicationContext context = start(installed, settings, service)) {
            assertEquals(
                    installed && "true".equals(settings.get("now.scheduler.enabled")),
                    !context.getBeansOfType(JobScheduler.class).isEmpty());
            assertTrue(called.await(5, TimeUnit.SECONDS));
            assertEquals("company", company.get());
            assertEquals(
                    1,
                    context.getBean(ScheduledAnnotationBeanPostProcessor.class)
                            .getScheduledTasks()
                            .size());
            verify(service, only()).processDue(7);
        }
    }

    /** 모듈이 없는 서버에서는 기존 회사와 처리 건수로 예약 발행을 한 번만 실행한다. */
    @Test
    void usesLegacyWhenAbsent() throws InterruptedException {
        checkSingleTrigger(false, Map.of());
        checkSingleTrigger(false, Map.of("now.scheduler.enabled", "true", "now.scheduler.job", "cms.publish"));
    }

    /** 모듈을 설치해도 비활성 상태에서는 기존 트리거가 유지되고 재기동으로 복귀한다. */
    @Test
    void switchesAndRestores() throws InterruptedException {
        checkSingleTrigger(true, Map.of());
        checkSingleTrigger(true, Map.of("now.scheduler.enabled", "true", "now.scheduler.job", "cms.publish"));
        checkSingleTrigger(true, Map.of("now.scheduler.enabled", "false", "now.scheduler.job", "cms.publish"));
    }

    /** 임의 스크립트와 문법상 유효한 미등록 이름은 모두 시작 단계에서 거부한다. */
    @ParameterizedTest
    @ValueSource(strings = {"script:unknown", "cms.unknown", ""})
    void rejectsUnknownJob(String job) {
        rejected(Map.of("now.scheduler.enabled", "true", "now.scheduler.job", job));
    }

    /** 허용된 작업이라도 실행 인수로 회사나 처리 건수를 바꾸거나 스크립트를 전달할 수 없다. */
    @ParameterizedTest
    @ValueSource(strings = {"args.limit", "args.comp-oids", "script"})
    void rejectsExtraArguments(String key) {
        rejected(Map.of(
                "now.scheduler.enabled", "true", "now.scheduler.job", "cms.publish", "now.scheduler." + key, "other"));
    }

    /** 스케줄러 설정만으로 꺼진 워커를 켜거나 빈 회사 목록에서 전체 회사를 실행할 수 없다. */
    @Test
    void rejectsDisabledWorkerAndEmptyCompanies() {
        rejected(Map.of(
                "now.scheduler.enabled",
                "true",
                "now.scheduler.job",
                "cms.publish",
                "now.cms.pub-event.worker.enabled",
                "false"));
        rejected(Map.of(
                "now.scheduler.enabled",
                "true",
                "now.scheduler.job",
                "cms.publish",
                "now.cms.pub-event.worker.comp-oids",
                " "));
    }

    private void rejected(Map<String, Object> settings) {
        CmsContentPubEventService service = mock(CmsContentPubEventService.class);
        RuntimeException error = assertThrows(RuntimeException.class, () -> {
            try (AnnotationConfigApplicationContext ignored = start(true, settings, service)) {}
        });
        Throwable cause = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(error);
        if (settings.keySet().stream()
                .anyMatch(key -> key.startsWith("now.scheduler.args.") || key.equals("now.scheduler.script"))) {
            assertInstanceOf(
                    org.springframework.boot.context.properties.bind.UnboundConfigurationPropertiesException.class,
                    cause);
        } else {
            assertInstanceOf(IllegalArgumentException.class, cause);
        }
        verifyNoInteractions(service);
    }
}
