package com.nowone.cms.service.worker;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.persistence.CmsWebhookEventRepository;
import com.nowone.cms.persistence.CmsWebhookRepository;
import com.nowone.cms.persistence.jpa.CmsWebhookEventJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsWebhookJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEntity;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEventEntity;
import com.nowone.cms.persistence.jpa.repository.CmsWebhookEventJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsWebhookJPARepository;
import com.nowone.cms.service.CmsWebhookDeliverer;
import com.nowone.cms.service.CmsWebhookEventService;
import com.nowone.cms.service.CmsWebhookService;
import com.nowone.cms.service.impl.DefaultCmsWebhookEventService;
import com.nowone.cms.service.impl.DefaultCmsWebhookService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 실제 H2·JPA·트랜잭션 프록시로 트리거를 검증한다. H2 잠금이 운영 DB와 동일하다고 단정하지 않는다. */
class CmsWebhookWorkerIntegrationTest {
    private AnnotationConfigApplicationContext context;
    private CmsWebhookEventService service;
    private CmsWebhookEventRepository cmsWebhookEventRepository;
    private CmsWebhookDeliverer cmsWebhookDeliverer;

    /** 독립 스키마와 목 전달 포트를 조립하며 실제 외부 HTTP를 수행하지 않는다. */
    @BeforeEach
    void 준비한다() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        service = context.getBean(CmsWebhookEventService.class);
        cmsWebhookEventRepository = context.getBean(CmsWebhookEventRepository.class);
        cmsWebhookDeliverer = context.getBean(CmsWebhookDeliverer.class);
        context.getBean(CmsWebhookService.class)
                .add(CmsWebhook.DTO
                        .builder()
                        .oid("hook")
                        .compOid("company")
                        .webhookName("테스트")
                        .webhookUrl("https://example.com/hook")
                        .webhookSecret("secret")
                        .retryCount(0)
                        .build());
        when(cmsWebhookDeliverer.deliver(any())).thenReturn(new CmsWebhookDeliverer.Result(200, "ok", null));
    }

    /** 실제 테이블과 커넥션을 해제한다. */
    @AfterEach
    void 종료한다() {
        context.close();
    }

    /** 활성화와 limit을 실제 @Value로 주입하여 전달 상한과 성공 기록을 확인한다. */
    @Test
    void 활성_워커는_바인딩된_상한만큼_전달한다() {
        CmsWebhookEvent.DTO first = service.enqueue("CONTENT_PUBLISHED", "first");
        CmsWebhookEvent.DTO second = service.enqueue("CONTENT_PUBLISHED", "second");
        try (AnnotationConfigApplicationContext workerContext = workerContext(
                Map.of("now.cms.webhook.worker.enabled", "true", "now.cms.webhook.worker.limit", "1"), service)) {
            workerContext.getBean(CmsWebhookWorker.class).run();
        }
        long success = List.of(first, second).stream()
                .filter(event -> "SUCCESS"
                        .equals(cmsWebhookEventRepository.get(event.getOid()).getStatus()))
                .count();
        assertEquals(1, success);
        verify(cmsWebhookDeliverer, times(1)).deliver(any());
    }

    /** 미설정과 명시적 false 모두 서비스 호출 자체가 없어야 한다. */
    @Test
    void 기본값과_비활성은_업무를_호출하지_않는다() {
        for (Map<String, Object> properties :
                List.of(Map.<String, Object>of(), Map.<String, Object>of("now.cms.webhook.worker.enabled", "false"))) {
            CmsWebhookEventService cmsWebhookEventService = mock(CmsWebhookEventService.class);
            try (AnnotationConfigApplicationContext workerContext = workerContext(properties, cmsWebhookEventService)) {
                workerContext.getBean(CmsWebhookWorker.class).run();
                verifyNoInteractions(cmsWebhookEventService);
            }
        }
    }

    /** 두 워커가 동일 후보 스냅샷을 읽도록 장벽을 두어 실제 row lock 경쟁을 재현한다. */
    @Test
    void 두_워커는_같은_이벤트를_한번만_전달한다() throws Exception {
        CmsWebhookEvent.DTO event = service.enqueue("CONTENT_PUBLISHED", "{}");
        CyclicBarrier barrier = new CyclicBarrier(2);
        // 선점 이후 완료 기록도 같은 저장소를 사용하므로 첫 두 호출에만 장벽을 적용한다.
        java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();
        doAnswer(invocation -> {
                    if (calls.incrementAndGet() <= 2) {
                        barrier.await(15, TimeUnit.SECONDS);
                    }
                    return invocation.callRealMethod();
                })
                .when(cmsWebhookEventRepository)
                .findByOidForUpdate(event.getOid());
        try (AnnotationConfigApplicationContext first =
                        workerContext(Map.of("now.cms.webhook.worker.enabled", "true"), service);
                AnnotationConfigApplicationContext second =
                        workerContext(Map.of("now.cms.webhook.worker.enabled", "true"), service);
                ExecutorService executorService = Executors.newFixedThreadPool(2)) {
            Future<?> one = executorService.submit(first.getBean(CmsWebhookWorker.class)::run);
            Future<?> two = executorService.submit(second.getBean(CmsWebhookWorker.class)::run);
            one.get(30, TimeUnit.SECONDS);
            two.get(30, TimeUnit.SECONDS);
        }
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(event.getOid()).getStatus());
        verify(cmsWebhookDeliverer, times(1)).deliver(any());
    }

    /** 목 전달체가 첫 건에서 예외를 던져도 다음 건은 독립적으로 성공한다. */
    @Test
    void 한건_전송_실패는_다음건을_중단하지_않는다() {
        CmsWebhookEvent.DTO failed = service.enqueue("CONTENT_PUBLISHED", "bad");
        CmsWebhookEvent.DTO good = service.enqueue("CONTENT_PUBLISHED", "good");
        when(cmsWebhookDeliverer.deliver(any())).thenAnswer(invocation -> {
            CmsWebhookDeliverer.Request request = invocation.getArgument(0);
            if ("bad".equals(request.body())) {
                throw new IllegalStateException("전송 실패");
            }
            return new CmsWebhookDeliverer.Result(200, "ok", null);
        });
        try (AnnotationConfigApplicationContext workerContext =
                workerContext(Map.of("now.cms.webhook.worker.enabled", "true"), service)) {
            workerContext.getBean(CmsWebhookWorker.class).run();
        }
        assertEquals("FAILED", cmsWebhookEventRepository.get(failed.getOid()).getStatus());
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(good.getOid()).getStatus());
    }

    /** 재시도 한도가 0이면 만료된 선점은 실패로 남고 관리자 수동 재시도만 전달한다. */
    @Test
    void 고아_전달을_회수한다() {
        CmsWebhookEvent.DTO event = service.enqueue("CONTENT_PUBLISHED", "{}");
        cmsWebhookEventRepository.edit(event.toBuilder()
                .status("DELIVERING")
                .scheduledTime(System.currentTimeMillis() - CmsConst.WebhookRetry.STALE_THRESHOLD_MILLIS - 1000)
                .build());
        try (AnnotationConfigApplicationContext workerContext =
                workerContext(Map.of("now.cms.webhook.worker.enabled", "true"), service)) {
            workerContext.getBean(CmsWebhookWorker.class).run();
        }
        assertEquals("FAILED", cmsWebhookEventRepository.get(event.getOid()).getStatus());
        assertEquals(0, cmsWebhookEventRepository.get(event.getOid()).getRetryCount());
        verifyNoInteractions(cmsWebhookDeliverer);
        service.retry(event.getOid());
        assertEquals(1, service.processDue(1));
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(event.getOid()).getStatus());
    }

    /** 워커를 중단하고 새 컨텍스트로 시작해도 완료한 항목은 보존하고 만료된 마지막 선점만 정리한다. */
    @Test
    void restartPreservesCommittedSuccess() {
        Map<String, Object> settings = Map.of("now.cms.webhook.worker.enabled", "true");
        CmsWebhookEvent.DTO done = service.enqueue("CONTENT_PUBLISHED", "first");
        CmsWebhookEvent.DTO interrupted;
        try (AnnotationConfigApplicationContext before = workerContext(settings, service)) {
            CmsWebhookWorker worker = before.getBean(CmsWebhookWorker.class);
            worker.run();
            interrupted = service.enqueue("CONTENT_PUBLISHED", "second");
            when(cmsWebhookDeliverer.deliver(any())).thenThrow(new java.io.IOError(new java.io.IOException("전송 중단")));
            assertThrows(java.io.IOError.class, worker::run);
        }
        CmsWebhookEvent.DTO lost = cmsWebhookEventRepository.get(interrupted.getOid());
        assertEquals("DELIVERING", lost.getStatus());
        cmsWebhookEventRepository.edit(lost.toBuilder().scheduledTime(0L).build());
        try (AnnotationConfigApplicationContext after = workerContext(settings, service)) {
            after.getBean(CmsWebhookWorker.class).run();
        }
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(done.getOid()).getStatus());
        assertEquals(
                "FAILED", cmsWebhookEventRepository.get(interrupted.getOid()).getStatus());
        verify(cmsWebhookDeliverer, times(2)).deliver(any());
    }

    /** 배치 진입 자체의 예외도 삼켜 다음 스케줄 호출이 계속 가능하고 기본 limit은 100이다. */
    @Test
    void 회차_예외_이후에도_다시_실행한다() {
        CmsWebhookEventService cmsWebhookEventService = mock(CmsWebhookEventService.class);
        when(cmsWebhookEventService.processDue(100))
                .thenThrow(new IllegalStateException("민감정보"))
                .thenReturn(0);
        try (AnnotationConfigApplicationContext workerContext =
                workerContext(Map.of("now.cms.webhook.worker.enabled", "true"), cmsWebhookEventService)) {
            CmsWebhookWorker worker = workerContext.getBean(CmsWebhookWorker.class);
            assertDoesNotThrow(worker::run);
            assertDoesNotThrow(worker::run);
        }
        verify(cmsWebhookEventService, times(2)).processDue(100);
    }

    /** 정규 기동과 세 회차 누락 모두 거절 전 상한만큼 DB에서 한 번 전달하고 재기동 시 반복하지 않는다. */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void restoresApprovedWebhook(boolean missed, @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory)
            throws Exception {
        CmsWebhookEvent.DTO first = service.enqueue("CONTENT_PUBLISHED", "first");
        CmsWebhookEvent.DTO second = service.enqueue("CONTENT_PUBLISHED", "second");
        CmsWebhookEventService delivery = mock(CmsWebhookEventService.class);
        try (AnnotationConfigApplicationContext worker = managedContext(directory, delivery)) {
            JobScheduler.Managed jobs = worker.getBean(JobScheduler.Managed.class);
            jobs.schedule("company", "cms.webhook", new JobScheduler.Schedule(60000, Map.of("limit", 2)));
            jobs.schedule(
                    "company", "cms.webhook", new JobScheduler.Schedule(missed ? 60000 : 1000, Map.of("limit", 1)));
            assertThrows(
                    IllegalArgumentException.class,
                    () -> jobs.schedule(
                            "company", "cms.webhook", new JobScheduler.Schedule(1000, Map.of("limit", 11))));
        }
        if (missed) {
            // 정규 주기 60초 중 세 회차가 지난 상태로 재기동한다.
            java.nio.file.Files.writeString(
                    directory.resolve("company/cms.webhook.properties"),
                    "nextMillis=" + (System.currentTimeMillis() - 121000) + "\n",
                    java.nio.file.StandardOpenOption.APPEND);
        }
        CompletableFuture<Integer> completed = new CompletableFuture<>();
        when(delivery.processDue(1)).thenAnswer(call -> {
            int count = service.processDue(1);
            completed.complete(count);
            return count;
        });
        try (AnnotationConfigApplicationContext worker = managedContext(directory, delivery)) {
            assertEquals(1, completed.get(10, TimeUnit.SECONDS));
        }
        if (missed)
            try (AnnotationConfigApplicationContext restarted = managedContext(directory, delivery)) {
                verify(delivery, after(300).times(1)).processDue(1);
            }
        assertEquals(
                1,
                List.of(first, second).stream()
                        .filter(event -> "SUCCESS"
                                .equals(cmsWebhookEventRepository
                                        .get(event.getOid())
                                        .getStatus()))
                        .count());
        verify(cmsWebhookDeliverer, times(1)).deliver(any());
    }

    /** 관리자 예약 모드에서 등록만 한 웹훅은 관리자가 저장하기 전에 기존 트리거로 전달하면 안 된다. */
    @Test
    void waitsForAdminSchedule(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) {
        CmsWebhookEventService delivery = mock(CmsWebhookEventService.class);
        try (AnnotationConfigApplicationContext worker = managedContext(directory, delivery)) {
            assertEquals(
                    0,
                    worker.getBean(org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor.class)
                            .getScheduledTasks()
                            .size());
            verifyNoInteractions(delivery);
        }
    }

    private AnnotationConfigApplicationContext managedContext(
            java.nio.file.Path directory, CmsWebhookEventService delivery) {
        AnnotationConfigApplicationContext worker = new AnnotationConfigApplicationContext();
        worker.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "managed",
                        Map.of(
                                "now.scheduler.enabled",
                                "true",
                                "now.scheduler.company",
                                "company",
                                "now.scheduler.directory",
                                directory.toString(),
                                "now.cms.webhook.worker.enabled",
                                "true",
                                "now.cms.webhook.worker.limit",
                                "10")));
        worker.registerBean(CmsWebhookEventService.class, () -> delivery);
        worker.register(com.nowone.cm.scheduler.EmbeddedScheduler.class, CmsWebhookWorker.class);
        worker.refresh();
        return worker;
    }

    /** Boot 자동설정 없이 @Value를 실바인딩하고 스케줄 자동 실행은 활성화하지 않는다. */
    private AnnotationConfigApplicationContext workerContext(
            Map<String, Object> properties, CmsWebhookEventService cmsWebhookEventService) {
        AnnotationConfigApplicationContext workerContext = new AnnotationConfigApplicationContext();
        workerContext.getEnvironment().getPropertySources().addFirst(new MapPropertySource("worker", properties));
        workerContext.registerBean(CmsWebhookEventService.class, () -> cmsWebhookEventService);
        workerContext.register(CmsWebhookWorker.class);
        workerContext.refresh();
        return workerContext;
    }

    /** 실제 영속성 어댑터와 선언적 트랜잭션을 조립하는 테스트 전용 구성. */
    @org.springframework.context.annotation.Configuration
    @EnableTransactionManagement(proxyTargetClass = false)
    static class TestConfiguration {
        /** 웹훅 테이블만 독립 인메모리 DB에 생성한다. */
        @Bean(destroyMethod = "close")
        EntityManagerFactory entityManagerFactory() {
            return new Configuration()
                    .setProperty("hibernate.connection.url", "jdbc:h2:mem:worker_" + UUID.randomUUID())
                    .setProperty("hibernate.connection.username", "sa")
                    .setProperty("hibernate.connection.password", "")
                    .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                    .addAnnotatedClass(CmsWebhookEntity.class)
                    .addAnnotatedClass(CmsWebhookEventEntity.class)
                    .buildSessionFactory();
        }

        /** 스레드별 트랜잭션을 관리한다. */
        @Bean
        PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }

        /** 실제 endpoint 어댑터를 제공한다. */
        @Bean
        CmsWebhookRepository cmsWebhookRepository(EntityManagerFactory entityManagerFactory) {
            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            return new CmsWebhookJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsWebhookJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    idGenerator());
        }

        /** 실제 행 잠금을 사용하며 동시 실행 장벽 주입을 위해 spy로 감싼다. */
        @Bean
        CmsWebhookEventRepository cmsWebhookEventRepository(EntityManagerFactory entityManagerFactory) {
            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            return spy(new CmsWebhookEventJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsWebhookEventJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    idGenerator()));
        }

        /** 충돌 없는 테스트 식별자를 제공한다. */
        @Bean
        IdGenerator idGenerator() {
            return () -> UUID.randomUUID().toString();
        }

        /** 네트워크 대신 호출 횟수와 결과만 검증한다. */
        @Bean
        CmsWebhookDeliverer cmsWebhookDeliverer() {
            return mock(CmsWebhookDeliverer.class);
        }

        /** 외부 감사 이벤트 구독자를 격리한다. */
        @Bean
        EventPublisher eventPublisher() {
            return mock(EventPublisher.class);
        }

        /** endpoint 규칙은 실제 Stage 2 서비스를 사용한다. */
        @Bean
        DefaultCmsWebhookService cmsWebhookService(
                IdGenerator idGenerator, CmsWebhookRepository cmsWebhookRepository, EventPublisher eventPublisher) {
            return new DefaultCmsWebhookService(idGenerator, cmsWebhookRepository, eventPublisher);
        }

        /** 자기 프록시와 포트는 실제 컨테이너에서 조회된다. */
        @Bean
        DefaultCmsWebhookEventService cmsWebhookEventService(
                IdGenerator idGenerator,
                CmsWebhookEventRepository cmsWebhookEventRepository,
                CmsWebhookRepository cmsWebhookRepository,
                CmsWebhookService cmsWebhookService,
                ObjectProvider<CmsWebhookDeliverer> cmsWebhookDelivererProvider,
                EventPublisher eventPublisher) {
            return new DefaultCmsWebhookEventService(
                    idGenerator,
                    cmsWebhookEventRepository,
                    cmsWebhookRepository,
                    cmsWebhookService,
                    cmsWebhookDelivererProvider,
                    eventPublisher);
        }
    }
}
