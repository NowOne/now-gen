package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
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
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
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
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 실제 H2 테이블·JPA 어댑터·Spring 선언적 트랜잭션 프록시로 전달 경계를 검증한다.
 * H2의 잠금 동작이 운영 DB와 동일하다고 단정하지 않는다. 외부 HTTP는 목 포트로만 대체한다.
 */
class CmsWebhookDeliveryIntegrationTest {
    private AnnotationConfigApplicationContext context;
    private DefaultCmsWebhookEventService service;
    private CmsWebhookEventRepository cmsWebhookEventRepository;
    private CmsWebhookDeliverer cmsWebhookDeliverer;

    /** 매 테스트 별도 H2 DB와 실제 저장 어댑터를 구성한다. */
    @BeforeEach
    void 준비한다() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        service = context.getBean(DefaultCmsWebhookEventService.class);
        cmsWebhookEventRepository = context.getBean(CmsWebhookEventRepository.class);
        cmsWebhookDeliverer = context.getBean(CmsWebhookDeliverer.class);
        context.getBean(DefaultCmsWebhookService.class)
                .add(CmsWebhook.DTO
                        .builder()
                        .oid("hook")
                        .compOid("company")
                        .webhookName("테스트")
                        .webhookUrl("https://example.com/hook")
                        .webhookSecret("private-secret")
                        .retryCount(1)
                        .build());
        when(cmsWebhookDeliverer.deliver(any())).thenAnswer(call -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "HTTP 중 DB 트랜잭션을 유지하지 않는다");
            return new CmsWebhookDeliverer.Result(200, "ok", null);
        });
    }

    /** 커넥션과 인메모리 테이블을 종료한다. */
    @AfterEach
    void 정리한다() {
        context.close();
    }

    /** 실제 SearchParam 조회로 멱등을 방어하고 선점 커밋 뒤 두 번째 선점은 건너뛴다. */
    @Test
    void 실제_선점과_성공_전이를_저장한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        assertNull(enqueue("{}"));
        assertEquals("DELIVERING", service.claim(event.getOid()).getStatus());
        assertNull(service.claim(event.getOid()));
        assertNull(enqueue("{}"));
        service.completeSuccess(event.getOid(), 201, "created");
        CmsWebhookEvent.DTO stored = cmsWebhookEventRepository.get(event.getOid());
        assertEquals("SUCCESS", stored.getStatus());
        assertNotNull(stored.getDeliveredTime());
        assertEquals(201, stored.getResponseStatusCode());
    }

    /** 서로 다른 실제 트랜잭션이 같은 행을 선점할 때 한 쪽만 성공해야 한다. */
    @Test
    void 동시_선점은_하나만_성공한다() throws Exception {
        CmsWebhookEvent.DTO event = enqueue("{}");
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executorService = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executorService.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return service.claim(event.getOid()) != null;
            });
            Future<Boolean> second = executorService.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return service.claim(event.getOid()) != null;
            });
            assertEquals(
                    1,
                    List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)).stream()
                            .filter(Boolean::booleanValue)
                            .count());
        } finally {
            executorService.shutdownNow();
        }
    }

    /** 두 processDue 실행도 row lock 선점을 통해 실제 전달을 한 번만 수행한다. */
    @Test
    void 동시_배치는_중복_전달하지_않는다() throws Exception {
        enqueue("{}");
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executorService = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executorService.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return service.processDue(1);
            });
            Future<Integer> second = executorService.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return service.processDue(1);
            });
            assertEquals(1, first.get(20, TimeUnit.SECONDS) + second.get(20, TimeUnit.SECONDS));
            verify(cmsWebhookDeliverer, times(1)).deliver(any());
        } finally {
            executorService.shutdownNow();
        }
    }

    /** 실패 커밋·백오프·수동 재시도·성공의 실제 nullable 결과 덮어쓰기를 확인한다. */
    @Test
    void 실패_예약_후_최신_성공_결과로_덮어쓴다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        when(cmsWebhookDeliverer.deliver(any()))
                .thenReturn(new CmsWebhookDeliverer.Result(503, "x".repeat(9000), "failure"));
        assertEquals(1, service.processDue(1));
        CmsWebhookEvent.DTO scheduled = cmsWebhookEventRepository.get(event.getOid());
        assertEquals("PENDING", scheduled.getStatus());
        assertEquals(1, scheduled.getRetryCount());
        assertEquals(8192, scheduled.getResponseBody().length());
        assertTrue(scheduled.getScheduledTime() > System.currentTimeMillis());
        assertNull(service.claim(event.getOid()), "이전 due 스냅샷으로 미래 예약을 훔치지 못한다");
        cmsWebhookEventRepository.edit(scheduled.toBuilder().scheduledTime(0L).build());
        service.processDue(1);
        assertEquals("FAILED", cmsWebhookEventRepository.get(event.getOid()).getStatus());
        CmsWebhookEvent.DTO retried = service.retry(event.getOid());
        assertEquals(2, retried.getRetryCount());
        assertEquals("failure", retried.getErrorMessage());
        when(cmsWebhookDeliverer.deliver(any())).thenReturn(new CmsWebhookDeliverer.Result(204, null, null));
        service.processDue(1);
        CmsWebhookEvent.DTO success = cmsWebhookEventRepository.get(event.getOid());
        assertEquals("SUCCESS", success.getStatus());
        assertNull(success.getErrorMessage());
        assertNull(success.getResponseBody());
        assertNotNull(success.getDeliveredTime());
    }

    /** NULL 예약도 due이며 한 건의 실패는 다른 건을 롤백하지 않는다. */
    @Test
    void null_예약과_부분실패를_격리한다() {
        CmsWebhookEvent.DTO invalid = enqueue(null);
        CmsWebhookEvent.DTO valid = service.add(CmsWebhookEvent.DTO
                .builder()
                .compOid("company")
                .webhookOid("hook")
                .eventType("CONTENT_PUBLISHED")
                .payload("{}")
                .status("PENDING")
                .retryCount(0)
                .itemStatus("ENABLED")
                .build());
        assertNull(cmsWebhookEventRepository.get(valid.getOid()).getScheduledTime());
        assertEquals(2, service.processDue(10));
        assertEquals("FAILED", cmsWebhookEventRepository.get(invalid.getOid()).getStatus());
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(valid.getOid()).getStatus());
    }

    /** processDue가 고아를 조회·회수한 뒤 정상 전달하며 오류 이력은 최신 결과로 바뀐다. */
    @Test
    void 고아_회수_뒤_재전달한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        cmsWebhookEventRepository.edit(event.toBuilder()
                .status("DELIVERING")
                .scheduledTime(System.currentTimeMillis() - CmsConst.WebhookRetry.STALE_THRESHOLD_MILLIS - 1000)
                .build());
        assertEquals(1, service.processDue(1));
        assertEquals("SUCCESS", cmsWebhookEventRepository.get(event.getOid()).getStatus());
    }

    /** 업무 회사 속성이 다르더라도 단일 스키마의 구독 대상으로 이벤트를 생성한다. */
    private CmsWebhookEvent.DTO enqueue(String payload) {
        return service.enqueue("CONTENT_PUBLISHED", payload);
    }

    /** 테스트에서만 사용되는 선언적 트랜잭션/JPA 구성이다. */
    @org.springframework.context.annotation.Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class TestConfiguration {
        /** 웹훅 엔티티 두 개만 실제 테이블로 생성한다. */
        @Bean(destroyMethod = "close")
        EntityManagerFactory entityManagerFactory() {
            return new Configuration()
                    .setProperty("hibernate.connection.url", "jdbc:h2:mem:hook_" + UUID.randomUUID())
                    .setProperty("hibernate.connection.username", "sa")
                    .setProperty("hibernate.connection.password", "")
                    .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                    .addAnnotatedClass(CmsWebhookEntity.class)
                    .addAnnotatedClass(CmsWebhookEventEntity.class)
                    .buildSessionFactory();
        }

        /** 각 스레드의 Spring 트랜잭션에 엔티티 매니저를 바인딩한다. */
        @Bean
        PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }

        /** 실제 JPA 어댑터를 서비스에 연결한다. */
        @Bean
        CmsWebhookRepository cmsWebhookRepository(EntityManagerFactory entityManagerFactory) {
            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            return new CmsWebhookJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsWebhookJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    idGenerator());
        }

        /** 잠금 JPQL도 실제 Spring Data 구현을 사용한다. */
        @Bean
        CmsWebhookEventRepository cmsWebhookEventRepository(EntityManagerFactory entityManagerFactory) {
            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            return new CmsWebhookEventJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsWebhookEventJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    idGenerator());
        }

        /** 테스트 식별자는 병렬 호출에서도 충돌하지 않는다. */
        @Bean
        IdGenerator idGenerator() {
            return () -> UUID.randomUUID().toString();
        }

        /** 외부 HTTP 호출은 절대로 수행하지 않는 목 포트다. */
        @Bean
        CmsWebhookDeliverer cmsWebhookDeliverer() {
            return mock(CmsWebhookDeliverer.class);
        }

        /** 감사 이벤트의 외부 구독자는 이 테스트 범위가 아니다. */
        @Bean
        EventPublisher eventPublisher() {
            return mock(EventPublisher.class);
        }

        /** Stage 2의 실제 secret 제외 서비스도 그대로 연결한다. */
        @Bean
        DefaultCmsWebhookService cmsWebhookService(
                IdGenerator idGenerator, CmsWebhookRepository cmsWebhookRepository, EventPublisher eventPublisher) {
            return new DefaultCmsWebhookService(idGenerator, cmsWebhookRepository, eventPublisher);
        }

        /** 자기 프록시 조회는 실제 컨테이너의 ObjectProvider로 주입된다. */
        @Bean
        DefaultCmsWebhookEventService cmsWebhookEventService(
                IdGenerator idGenerator,
                CmsWebhookEventRepository cmsWebhookEventRepository,
                CmsWebhookRepository cmsWebhookRepository,
                DefaultCmsWebhookService cmsWebhookService,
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

    /** 웹훅 예약과 재전송 양쪽에서 개인정보·비밀을 차단하고 정상 공개 본문만 포트에 전달한다. */
    @Test
    void preventsPrivateFieldsAtEnqueueAndDelivery() {
        String restricted = """
                {"publicTitle":"public","nested":[{"userEmail":"private@example.test","password":"restricted"}]}
                """;
        assertThrows(com.nowone.cm.exception.CmException.class, () -> enqueue(restricted));
        assertTrue(service.listByWebhook("hook").isEmpty());
        CmsWebhookEvent.DTO previous = enqueue("{}");
        cmsWebhookEventRepository.edit(previous.toBuilder().payload(restricted).build());
        service.processDue(1);
        assertEquals("FAILED", cmsWebhookEventRepository.get(previous.getOid()).getStatus());
        verifyNoInteractions(cmsWebhookDeliverer);
        String allowed = "{\"publicTitle\":\"published\"}";
        assertNotNull(enqueue(allowed));
        assertEquals(1, service.processDue(1));
        verify(cmsWebhookDeliverer).deliver(argThat(request -> allowed.equals(request.body())));
    }
}
