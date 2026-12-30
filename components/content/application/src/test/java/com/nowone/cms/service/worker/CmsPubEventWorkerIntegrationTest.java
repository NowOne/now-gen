package com.nowone.cms.service.worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentPubEventJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentPubEventJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentReviewService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.impl.DefaultCmsContentPubEventService;
import com.nowone.cms.service.impl.DefaultCmsContentService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 실제 H2·JPA 어댑터·Spring 트랜잭션 프록시로 워커 선점과 원자성을 검증한다.
 * 두 워커 동시 실행도 같은 후보 목록 조회 장벽으로 재현한다. 운영 DB의 잠금 동작과
 * 멀티테넌트 실제 스키마 라우팅을 H2 결과로 보장하지 않는다.
 */
class CmsPubEventWorkerIntegrationTest {
    private AnnotationConfigApplicationContext context;
    private EntityManager entityManager;
    private JpaTransactionManager jpaTransactionManager;
    private CmsContentPubEventService service;
    private CmsContentPubEventRepository cmsContentPubEventJPAdapterRepository;
    private EventPublisher eventPublisher;

    @BeforeEach
    void 준비한다() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        entityManager = context.getBean(EntityManager.class);
        jpaTransactionManager = context.getBean(JpaTransactionManager.class);
        service = context.getBean(CmsContentPubEventService.class);
        cmsContentPubEventJPAdapterRepository = context.getBean(CmsContentPubEventRepository.class);
        eventPublisher = context.getBean(EventPublisher.class);
    }

    @AfterEach
    void 종료한다() {
        context.close();
    }

    @Test
    void 도래한_대기만_처리하고_상한을_지킨다() {
        seed("immediate", "company", "REVIEW", "SCHEDULED", null);
        seed("due", "company", "REVIEW", "SCHEDULED", 1L);
        seed("future", "company", "REVIEW", "SCHEDULED", Long.MAX_VALUE);
        seed("running", "company", "REVIEW", "RUNNING", null);
        seed("other", "other", "REVIEW", "SCHEDULED", null);
        service.processDue(1);
        long firstCount = List.of(event("immediate"), event("due")).stream()
                .filter(event -> "PUBLISHED".equals(event.getPubStatus()))
                .count();
        assertEquals(1, firstCount);
        service.processDue(100);
        assertEquals("PUBLISHED", event("immediate").getPubStatus());
        assertEquals("PUBLISHED", event("due").getPubStatus());
        assertEquals("SCHEDULED", event("future").getPubStatus());
        assertEquals("RUNNING", event("running").getPubStatus());
        // 회사는 스키마로 구분하므로 같은 스키마의 대기 이벤트도 함께 처리된다.
        assertEquals("PUBLISHED", event("other").getPubStatus());
        assertFalse(service.claimDue("future"));
        assertNull(event("due").getPublishedUser());
    }

    @Test
    void 두_워커가_동일_후보를_조회해도_한_번만_발행한다() throws Exception {
        seed("same", "company", "REVIEW", "SCHEDULED", null);
        CyclicBarrier barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
                    Object result = invocation.callRealMethod();
                    barrier.await(15, TimeUnit.SECONDS);
                    return result;
                })
                .when(cmsContentPubEventJPAdapterRepository)
                .findDue(anyLong(), eq(100));

        // 서로 다른 스레드·트리거가 동일 서비스 프록시의 독립 트랜잭션으로 진입한다.
        CmsContentPubEventWorker first = new CmsContentPubEventWorker(service, "company", 100);
        CmsContentPubEventWorker second = new CmsContentPubEventWorker(service, "company", 100);
        ReflectionTestUtils.setField(first, "enabled", true);
        ReflectionTestUtils.setField(second, "enabled", true);
        try (ExecutorService executorService = Executors.newFixedThreadPool(2)) {
            Future<?> one = executorService.submit(first::run);
            Future<?> two = executorService.submit(second::run);
            one.get(30, TimeUnit.SECONDS);
            two.get(30, TimeUnit.SECONDS);
        }
        assertEquals("PUBLISHED", event("same").getPubStatus());
        verify(eventPublisher, times(1)).publish(argThat(event -> event instanceof CmsContent.Event));
        assertFalse(service.claimDue("same"));
    }

    @Test
    void 한_건_실패는_별도_기록하고_다음_건을_계속한다() {
        seed("a-failed", "company", "DRAFT", "SCHEDULED", null);
        seed("b-good", "company", "REVIEW", "SCHEDULED", null);
        service.processDue(100);
        CmsContentPubEvent.DTO failed = event("a-failed");
        assertEquals("FAILED", failed.getPubStatus());
        assertEquals("PUBLISH_FAILED", failed.getErrorCode());
        assertNotNull(failed.getFailedTime());
        assertTrue(failed.getErrorMessage().contains("CONTENT_STATUS_INVALID"));
        assertEquals(7, failed.getRetryCount());
        assertEquals("PUBLISHED", event("b-good").getPubStatus());
        assertEquals(7, event("b-good").getRetryCount());
    }

    @Test
    void 콘텐츠_전환_후_이벤트_실패시_둘다_롤백하고_실패를_독립_커밋한다() {
        seed("rollback", "company", "REVIEW", "SCHEDULED", null);
        doAnswer(invocation -> {
                    Object published = invocation.getArgument(0);
                    if (published instanceof CmsContentPubEvent.Event event
                            && "PUBLISHED".equals(event.getDto().getPubStatus())) {
                        throw new IllegalStateException("이벤트 완료 저장 후 실패");
                    }
                    return null;
                })
                .when(eventPublisher)
                .publish(any());
        service.processDue(100);
        assertEquals("FAILED", event("rollback").getPubStatus());
        new TransactionTemplate(jpaTransactionManager).executeWithoutResult(status -> {
            CmsContentEntity content = entityManager.find(CmsContentEntity.class, "c-rollback");
            assertEquals("REVIEW", content.getCntStatus());
            assertNull(content.getLiveRevOid());
        });
        assertNull(event("rollback").getPublishedTime());
    }

    @Test
    void 오케스트레이터는_외부_트랜잭션을_중단하고_건별_새_트랜잭션을_연다() {
        seed("tx", "company", "REVIEW", "SCHEDULED", null);
        AtomicInteger dueCalls = new AtomicInteger();
        doAnswer(invocation -> {
                    assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
                    dueCalls.incrementAndGet();
                    return invocation.callRealMethod();
                })
                .when(cmsContentPubEventJPAdapterRepository)
                .findDue(anyLong(), anyInt());
        doAnswer(invocation -> {
                    assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
                    return null;
                })
                .when(eventPublisher)
                .publish(any());
        TransactionTemplate outer = new TransactionTemplate(jpaTransactionManager);
        outer.executeWithoutResult(status -> {
            service.processDue(100);
            status.setRollbackOnly();
        });
        assertEquals(1, dueCalls.get());
        assertEquals("PUBLISHED", event("tx").getPubStatus(), "외부 롤백이 독립 발행을 취소하면 안 된다");
    }

    @Test
    void 비활성과_기본설정에서는_발행_업무를_호출하지_않는다() {
        for (Map<String, Object> properties : List.of(
                Map.<String, Object>of("now.cms.pub-event.worker.comp-oids", "company"),
                Map.<String, Object>of(
                        "now.cms.pub-event.worker.comp-oids",
                        "company",
                        "now.cms.pub-event.worker.enabled",
                        "false"))) {
            CmsContentPubEventService cmsContentPubEventService = mock(CmsContentPubEventService.class);
            try (AnnotationConfigApplicationContext workerContext =
                    workerContext(properties, cmsContentPubEventService)) {
                workerContext.getBean(CmsContentPubEventWorker.class).run();
                verifyNoInteractions(cmsContentPubEventService);
            }
        }
    }

    @Test
    void 빈_회사_목록은_아무_업무도_호출하지_않는다() {
        CmsContentPubEventService cmsContentPubEventService = mock(CmsContentPubEventService.class);
        CmsContentPubEventWorker worker = new CmsContentPubEventWorker(cmsContentPubEventService, " , ", 100);
        ReflectionTestUtils.setField(worker, "enabled", true);
        worker.run();
        verifyNoInteractions(cmsContentPubEventService);
    }

    @Test
    void 회사별_컨텍스트를_정리하고_실패한_회사만_건너뛴다() {
        CmsContentPubEventService cmsContentPubEventService = mock(CmsContentPubEventService.class);
        List<String> visited = new java.util.ArrayList<>();
        doAnswer(invocation -> {
                    // 회사(스키마) 컨텍스트는 워커가 바인딩한다. 업무 호출은 그 컨텍스트 안에서만 일어난다.
                    String compOid = CmScopedHelper.ctx().getCompOid();
                    visited.add(compOid);
                    assertEquals(compOid, CmScopedHelper.ctx().getSchemaId());
                    assertNull(CmScopedHelper.ctx().getSessionId());
                    assertTrue(CmScopedHelper.ctx().getRequestId().startsWith("cms-pub-event-"));
                    if ("bad".equals(compOid)) {
                        throw new IllegalStateException("스키마 접근 실패");
                    }
                    return null;
                })
                .when(cmsContentPubEventService)
                .processDue(eq(10));
        try (AnnotationConfigApplicationContext workerContext = workerContext(
                Map.of(
                        "now.cms.pub-event.worker.enabled", "true",
                        "now.cms.pub-event.worker.comp-oids", "bad, good,good",
                        "now.cms.pub-event.worker.limit", "10"),
                cmsContentPubEventService)) {
            workerContext.getBean(CmsContentPubEventWorker.class).run();
        }
        // 실패한 "bad" 회사만 건너뛰고 "good" 회사는 처리된다.
        assertEquals(List.of("bad", "good"), visited);
        verify(cmsContentPubEventService, times(2)).processDue(10);
        verifyNoMoreInteractions(cmsContentPubEventService);
        assertNull(CmScopedHelper.ctx());
    }

    /** 워커의 실제 @Value 바인딩을 검증하고 스케줄러는 자동 실행하지 않는다. */
    private AnnotationConfigApplicationContext workerContext(
            Map<String, Object> properties, CmsContentPubEventService cmsContentPubEventService) {
        AnnotationConfigApplicationContext workerContext = new AnnotationConfigApplicationContext();
        workerContext.getEnvironment().getPropertySources().addFirst(new MapPropertySource("worker", properties));
        workerContext.registerBean(CmsContentPubEventService.class, () -> cmsContentPubEventService);
        workerContext.register(CmsContentPubEventWorker.class);
        workerContext.refresh();
        return workerContext;
    }

    /** 새 트랜잭션에서 재조회하여 이전 영속성 컨텍스트의 캐시 영향을 제거한다. */
    private CmsContentPubEvent.DTO event(String oid) {
        return new TransactionTemplate(jpaTransactionManager)
                .execute(status -> cmsContentPubEventJPAdapterRepository.get(oid));
    }

    /** 실제 NN 필드를 갖춘 콘텐츠·리비전·이벤트를 저장한다. 재시도 횟수는 7로 고정한다. */
    private void seed(String oid, String compOid, String cntStatus, String pubStatus, Long scheduledTime) {
        new TransactionTemplate(jpaTransactionManager).executeWithoutResult(status -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("c-" + oid);
            content.setCntType("POST");
            content.setCntStatus(cntStatus);
            content.setCntTitle("제목");
            content.setOwnerUserOid("owner");
            content.setDraftRevOid("r-" + oid);
            content.setItemStatus("ENABLED");
            entityManager.persist(content);

            CmsContentRevisionEntity revision = new CmsContentRevisionEntity();
            revision.setOid("r-" + oid);
            revision.setCntOid(content.getOid());
            revision.setVersionNo(1);
            revision.setCntTitle("제목");
            revision.setBodyFormat("HTML");
            revision.setCntBody("본문");
            revision.setItemStatus("ENABLED");
            entityManager.persist(revision);
            cmsContentPubEventJPAdapterRepository.add(CmsContentPubEvent.DTO
                    .builder()
                    .oid(oid)
                    .compOid(compOid)
                    .cntOid(content.getOid())
                    .revOid(revision.getOid())
                    .pubStatus(pubStatus)
                    .scheduledTime(scheduledTime)
                    .schedKey("key-" + oid)
                    .retryCount(7)
                    .itemStatus("ENABLED")
                    .build());
        });
    }

    /** 서비스의 선언적 트랜잭션을 실제 프록시로 적용하는 최소 Spring 구성. */
    @org.springframework.context.annotation.Configuration
    @EnableTransactionManagement(proxyTargetClass = false)
    static class TestConfiguration {
        @Bean(destroyMethod = "close")
        EntityManagerFactory entityManagerFactory() {
            return new Configuration()
                    .setProperty(
                            "hibernate.connection.url",
                            "jdbc:h2:mem:worker_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1")
                    .setProperty("hibernate.connection.username", "sa")
                    .setProperty("hibernate.connection.password", "")
                    .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                    .addAnnotatedClass(CmsContentEntity.class)
                    .addAnnotatedClass(CmsContentRevisionEntity.class)
                    .addAnnotatedClass(CmsContentPubEventEntity.class)
                    .buildSessionFactory();
        }

        @Bean
        EntityManager entityManager(EntityManagerFactory entityManagerFactory) {
            return SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            JpaTransactionManager jpaTransactionManager = new JpaTransactionManager(entityManagerFactory);
            jpaTransactionManager.setJpaDialect(new HibernateJpaDialect());
            return jpaTransactionManager;
        }

        @Bean
        EventPublisher eventPublisher() {
            return mock(EventPublisher.class);
        }

        @Bean
        CmsContentPubEventRepository cmsContentPubEventJPAdapterRepository(EntityManager entityManager) {
            return spy(new CmsContentPubEventJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsContentPubEventJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    () -> UUID.randomUUID().toString()));
        }

        @Bean
        CmsContentRepository cmsContentJPAdapterRepository(EntityManager entityManager) {
            return new CmsContentJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsContentJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    () -> UUID.randomUUID().toString());
        }

        @Bean
        CmsContentRevisionRepository cmsContentRevisionJPAdapterRepository(EntityManager entityManager) {
            return new CmsContentRevisionJPAdapterRepository(
                    new JpaRepositoryFactory(entityManager).getRepository(CmsContentRevisionJPARepository.class),
                    entityManager,
                    new ModelMapper(),
                    () -> UUID.randomUUID().toString());
        }

        @Bean
        DefaultCmsContentService cmsContentService(
                CmsContentRepository cmsContentJPAdapterRepository,
                CmsContentRevisionRepository cmsContentRevisionJPAdapterRepository,
                EventPublisher eventPublisher) {
            return new DefaultCmsContentService(
                    () -> UUID.randomUUID().toString(),
                    cmsContentJPAdapterRepository,
                    cmsContentRevisionJPAdapterRepository,
                    mock(CmsContentReviewRepository.class),
                    mock(CmsContentRevisionService.class),
                    mock(CmsContentReviewService.class),
                    eventPublisher,
                    mock(CmsContentTaxonRepository.class));
        }

        @Bean
        DefaultCmsContentPubEventService cmsContentPubEventService(
                CmsContentPubEventRepository cmsContentPubEventJPAdapterRepository,
                CmsContentRepository cmsContentJPAdapterRepository,
                CmsContentRevisionRepository cmsContentRevisionJPAdapterRepository,
                CmsContentService cmsContentService,
                EventPublisher eventPublisher,
                org.springframework.beans.factory.ObjectProvider<CmsContentPubEventService> objectProvider) {
            return new DefaultCmsContentPubEventService(
                    () -> UUID.randomUUID().toString(),
                    cmsContentPubEventJPAdapterRepository,
                    eventPublisher,
                    cmsContentJPAdapterRepository,
                    cmsContentRevisionJPAdapterRepository,
                    cmsContentService,
                    objectProvider);
        }
    }
}
