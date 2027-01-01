package com.nowone.cms.service.worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentPubEventJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentReviewJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentReviewEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentPubEventJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentReviewJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentReviewService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.impl.DefaultCmsContentPubEventService;
import com.nowone.cms.service.impl.DefaultCmsContentService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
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
        start("jdbc:h2:mem:worker_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "create-drop");
    }

    private void start(String url, String ddl) {
        start(url, ddl, "company");
    }

    private void start(String url, String ddl, String company) {
        context = new AnnotationConfigApplicationContext();
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "schedule",
                        Map.of(
                                "test.url",
                                url,
                                "test.ddl",
                                ddl,
                                "now.cms.pub-event.worker.enabled",
                                "true",
                                "now.cms.pub-event.worker.comp-oids",
                                company)));
        context.register(TestConfiguration.class);
        context.refresh();
        entityManager = context.getBean(EntityManager.class);
        jpaTransactionManager = context.getBean(JpaTransactionManager.class);
        service = context.getBean(CmsContentPubEventService.class);
        cmsContentPubEventJPAdapterRepository = context.getBean(CmsContentPubEventRepository.class);
        eventPublisher = context.getBean(EventPublisher.class);
    }

    /** 미래 예약을 수동 호출해도 워커와 동일하게 예약 시각을 지킨다. */
    @Test
    void 미래_예약은_수동으로도_앞당길_수_없다() {
        seed("later", "company", "REVIEW", "SCHEDULED", System.currentTimeMillis() + 600000);
        assertThrows(CmException.class, () -> service.publishNow("later"));
        assertEquals("SCHEDULED", event("later").getPubStatus());
    }

    /** 워커로 발행한 버전을 중단하면 이력만 남고 같은 주소의 공개 조회는 비어야 한다. */
    @Test
    void 중단한_콘텐츠는_재조회할_수_없다() {
        seed("withdraw", "company", "REVIEW", "SCHEDULED", 1L);
        service.processDue(10);
        CmsContentService contents = context.getBean(CmsContentService.class);
        assertEquals("본문", contents.getLiveContent("c-withdraw").getCntBody());
        service.unpublish("withdraw");
        assertEquals("UNPUBLISHED", event("withdraw").getPubStatus());
        assertNull(contents.getLiveContent("c-withdraw"));
        assertEquals("본문", contents.getContent("c-withdraw").getCntBody());
    }

    /** 구버전 중단 기록은 포인터가 남아도 숨기고, 명시적인 재게시 뒤에만 다시 노출한다. */
    @Test
    void 게시_중단_기록과_남은_포인터를_대조한다() {
        seed("history", "company", "REVIEW", "SCHEDULED", 1L);
        service.processDue(10);
        service.unpublish("history");
        CmsContentService contents = context.getBean(CmsContentService.class);
        new TransactionTemplate(jpaTransactionManager)
                .executeWithoutResult(tx ->
                        entityManager.find(CmsContentEntity.class, "c-history").setLiveRevOid("r-history"));
        assertNull(contents.getLiveContent("c-history"));
        contents.publishImmediately("c-history", "owner", "r-history");
        assertEquals("본문", contents.getLiveContent("c-history").getCntBody());
        assertEquals("UNPUBLISHED", event("history").getPubStatus());
        assertThrows(CmException.class, () -> service.unpublish("history"));
        assertEquals("본문", contents.getLiveContent("c-history").getCntBody());
    }

    private void inCompany(Runnable work) {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("request", "session", "company", "company"))
                .run(work);
    }

    private CmsContent.DTO page() {
        return context.getBean(CmsContentService.class)
                .add(CmsContent.DTO
                        .builder()
                        .cntType("PAGE")
                        .cntTitle("예약 제목")
                        .cntBody("예약 원문")
                        .bodyFormat("HTML")
                        .ownerUserOid("writer")
                        .itemStatus("ENABLED")
                        .build());
    }

    private void makeDue(String oid) {
        new TransactionTemplate(jpaTransactionManager)
                .executeWithoutResult(tx ->
                        entityManager.find(CmsContentPubEventEntity.class, oid).setScheduledTime(1L));
    }

    /** 공식 페이지에서 승인 후 다시 편집해도 예약한 원문만 한 번 공개하고 최신 초안을 보존한다. */
    @Test
    void 승인과_시각을_모두_충족한_버전만_발행한다() {
        inCompany(() -> {
            CmsContentService content = context.getBean(CmsContentService.class);
            CmsContent.DTO page = page();
            String id = page.getOid();
            long future = System.currentTimeMillis() + 600000;
            assertThrows(CmException.class, () -> service.schedule(id, future, "stale"));
            CmsContentPubEvent.DTO pending = service.schedule(id, future, page.getDraftRevOid());
            assertEquals("WAITING", pending.getPubStatus());
            assertThrows(CmException.class, () -> service.schedule(id, future + 1, page.getDraftRevOid()));
            content.submitReview(id, "writer");
            assertThrows(CmException.class, () -> content.approveReview(id, "writer", null));
            content.approveReview(id, "reviewer", null);
            assertEquals("APPROVED", event(pending.getOid()).getPubStatus());
            assertThrows(CmException.class, () -> service.publishNow(pending.getOid()));
            assertNull(content.getLiveContent(id));
            CmsContent.DTO draft = content.edit(
                    page.toBuilder().cntTitle("새 초안").cntBody("새 본문").build());
            assertThrows(CmException.class, () -> content.submitReview(id, "writer"));
            makeDue(pending.getOid());
            service.processDue(1);
            service.processDue(1);
            assertEquals("PUBLISHED", event(pending.getOid()).getPubStatus());
            assertEquals("예약 원문", content.getLiveContent(id).getCntBody());
            assertEquals("새 본문", content.getContent(id).getCntBody());
            assertEquals("DRAFT", content.getContent(id).getCntStatus());
            assertThrows(CmException.class, () -> service.stopPublication(id, draft.getDraftRevOid()));
            content.submitReview(id, "writer");
            content.approveReview(id, "reviewer", null);
            assertThrows(CmException.class, () -> service.unpublish(pending.getOid()));
            assertEquals("새 본문", content.getLiveContent(id).getCntBody());
            service.stopPublication(id, draft.getDraftRevOid());
            assertNull(content.getLiveContent(id));
        });
    }

    /** 같은 시각으로 다시 예약해도 취소한 버전의 승인을 새 버전으로 승계하지 않는다. */
    @Test
    void 예약을_취소하면_같은_시각으로_수정본을_재예약하고_다시_승인한다() {
        inCompany(() -> {
            CmsContentService content = context.getBean(CmsContentService.class);
            CmsContent.DTO page = page();
            String id = page.getOid();
            long future = System.currentTimeMillis() + 600000;
            String prior = service.schedule(id, future, page.getDraftRevOid()).getOid();
            content.submitReview(id, "writer");
            content.approveReview(id, "reviewer", null);
            CmsContent.DTO draft =
                    content.edit(page.toBuilder().cntBody("재예약 본문").build());
            service.cancel(prior);
            String next = service.schedule(id, future, draft.getDraftRevOid()).getOid();
            assertEquals("CANCELED", event(prior).getPubStatus());
            assertThrows(CmException.class, () -> service.schedule(id, future, draft.getDraftRevOid()));
            makeDue(next);
            service.processDue(10);
            assertEquals("WAITING", event(next).getPubStatus());
            assertNull(content.getLiveContent(id));
            content.submitReview(id, "writer");
            content.approveReview(id, "reviewer", null);
            service.processDue(10);
            assertEquals("재예약 본문", content.getLiveContent(id).getCntBody());
        });
    }

    /** 시각이 지나도 미승인 건은 대기하고 반려한 예약은 후속 승인으로 부활하지 않는다. */
    @Test
    void 승인_전에는_대기하고_반려하면_예약을_제외한다() {
        inCompany(() -> {
            CmsContentService content = context.getBean(CmsContentService.class);
            CmsContent.DTO page = page();
            String id = page.getOid();
            String eventId = service.schedule(id, System.currentTimeMillis() + 600000, page.getDraftRevOid())
                    .getOid();
            content.submitReview(id, "writer");
            makeDue(eventId);
            service.processDue(10);
            assertEquals("WAITING", event(eventId).getPubStatus());
            assertThrows(CmException.class, () -> service.publishNow(eventId));
            assertNull(content.getLiveContent(id));
            content.rejectReview(id, "reviewer", "보완 필요");
            assertEquals("CANCELED", event(eventId).getPubStatus());
            service.processDue(10);
            assertNull(content.getLiveContent(id));
            assertNull(service.activeSchedule(id));
        });
    }

    /** 워커가 비활성인 회사에서 수동 실행으로 예약 처리를 우회할 수 없다. */
    @Test
    void 미등록_회사에서_예약을_강제_실행하지_않는다() {
        seed("blocked", "company", "REVIEW", "SCHEDULED", 1L);
        assertThrows(CmException.class, () -> service.publishNow("blocked"));
        assertEquals("SCHEDULED", event("blocked").getPubStatus());
    }

    /** 실제 선점 트랜잭션만 끝낸 상태에서 15분 경과를 재현하고 최근 선점과 구별한다. */
    @Test
    void 기한을_넘긴_선점만_실패로_복구하고_수동_재시도한다(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) {
        context.close();
        String url = "jdbc:h2:file:" + directory.resolve("restart");
        start(url, "create");
        seed("old", "company", "REVIEW", "SCHEDULED", 1L);
        seed("new", "company", "REVIEW", "SCHEDULED", 1L);
        assertTrue(service.claimDue("old"));
        assertTrue(service.claimDue("new"));
        context.close();
        start(url, "validate");
        assertEquals("RUNNING", event("old").getPubStatus());
        expire("old");
        service.processDue(10);
        assertEquals("FAILED", event("old").getPubStatus());
        assertEquals("CLAIM_TIMEOUT", event("old").getErrorCode());
        assertEquals("RUNNING", event("new").getPubStatus());
        assertThrows(CmException.class, () -> service.publishClaimed("old"));
        assertThrows(CmException.class, () -> service.requeue("old"));
        inCompany(() -> service.requeue("old"));
        service.processDue(10);
        assertEquals("PUBLISHED", event("old").getPubStatus());
        assertEquals(8, event("old").getRetryCount());
        assertNull(event("old").getErrorCode());
        service.publishClaimed("new");
        assertEquals("PUBLISHED", event("new").getPubStatus());
    }

    /** 두 중단 지점의 커밋 경계를 실제 프로세스로 분리해 기한 전 중복 선점과 복구 후 재발행을 막는다. */
    @Test
    void processExit(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
        Path evidence = Files.createDirectories(Path.of("../../../build/accept13"));
        for (String point : List.of("claimed", "publishing")) {
            String request = "cms13-" + UUID.randomUUID();
            Path log = directory.resolve(point + ".log");
            Path stop = directory.resolve(point + ".stop");
            String url = "jdbc:h2:file:" + directory.resolve(point) + ";DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0";
            Process child = new ProcessBuilder(
                            Path.of(System.getProperty("java.home"), "bin", "java")
                                    .toString(),
                            "-Xmx256m",
                            "-cp",
                            System.getProperty("cms.worker.classpath", System.getProperty("java.class.path")),
                            CmsPubEventWorkerIntegrationTest.class.getName(),
                            url,
                            point,
                            request,
                            stop.toString())
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                assertTrue(child.waitFor(90, TimeUnit.SECONDS));
                assertEquals(73, child.exitValue(), Files.readString(log));
            } finally {
                if (child.isAlive()) child.destroyForcibly().waitFor();
            }
            context.close();
            start(url, "validate");
            service.processDue(10);
            assertEquals("RUNNING", event(point).getPubStatus());
            assertFalse(service.claimDue(point));
            assertNull(event(point).getPublishedTime());
            assertNull(live(point));
            CmsContentService contents = context.getBean(CmsContentService.class);
            assertNull(contents.getLiveContent("c-" + point));
            expire(point);
            service.processDue(10);
            assertEquals("FAILED", event(point).getPubStatus());
            assertEquals("CLAIM_TIMEOUT", event(point).getErrorCode());
            assertNull(live(point));
            assertNull(contents.getLiveContent("c-" + point));
            Instant detected = Instant.now();
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext(request, "session", "company", "company"))
                    .run(() -> service.requeue(point));
            service.processDue(10);
            Long published = event(point).getPublishedTime();
            assertNotNull(published);
            service.processDue(10);
            assertEquals("PUBLISHED", event(point).getPubStatus());
            assertEquals(8, event(point).getRetryCount());
            assertEquals("r-" + point, live(point));
            assertEquals(published, event(point).getPublishedTime());
            assertEquals("본문", contents.getLiveContent("c-" + point).getCntBody());
            verify(eventPublisher, times(1))
                    .publish(argThat(value -> value instanceof CmsContentPubEvent.Event e
                            && "PUBLISHED".equals(e.getDto().getPubStatus())));
            Files.writeString(
                    evidence.resolve(point + ".txt"),
                    request + " " + point + " " + Files.readString(stop) + " RUNNING/null -> " + detected
                            + " CLAIM_TIMEOUT/null (16분 경과 모의) -> " + Instant.ofEpochMilli(published) + " PUBLISHED/"
                            + live(point) + " retry=7→8 public=null→null→본문\n");
        }
    }

    private String live(String point) {
        return new TransactionTemplate(jpaTransactionManager)
                .execute(tx ->
                        entityManager.find(CmsContentEntity.class, "c-" + point).getLiveRevOid());
    }

    /** 자식 JVM에서만 실행한다. 정상 종료 훅이나 예외 처리로 실패 이력이 기록되기 전에 멈춘다. */
    public static void main(String[] args) {
        CmsPubEventWorkerIntegrationTest worker = new CmsPubEventWorkerIntegrationTest();
        worker.start(args[0], "create");
        String point = args[1];
        worker.seed(point, "company", "REVIEW", "SCHEDULED", 1L);
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext(args[2], "session", "company", "company"))
                .run(() -> {
                    assertTrue(worker.service.claimDue(point));
                    if ("claimed".equals(point)) stop(Path.of(args[3]));
                    doAnswer(call -> {
                                if (call.getArgument(0) instanceof CmsContentPubEvent.Event e
                                        && "PUBLISHED".equals(e.getDto().getPubStatus())) {
                                    worker.entityManager.flush();
                                    assertEquals("r-" + point, worker.live(point));
                                    stop(Path.of(args[3]));
                                }
                                return null;
                            })
                            .when(worker.eventPublisher)
                            .publish(any());
                    worker.service.publishClaimed(point);
                });
    }

    private static void stop(Path marker) {
        try {
            Files.writeString(marker, Instant.now().toString());
        } catch (java.io.IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
        Runtime.getRuntime().halt(73);
    }

    /** JPA의 자동 수정 시각 처리를 건너뛰고 장기 중단된 레코드를 재현한다. */
    private void expire(String oid) {
        new TransactionTemplate(jpaTransactionManager)
                .executeWithoutResult(tx -> assertEquals(
                        1,
                        entityManager
                                .createQuery(
                                        "update CmsContentPubEventEntity e set e.updateTime = :past where e.oid = :oid")
                                .setParameter("past", System.currentTimeMillis() - 960000)
                                .setParameter("oid", oid)
                                .executeUpdate()));
    }

    /** 예약을 취소하고 늦게 들어온 검토 응답이 자동 게시로 전환되지 않게 한다. */
    @Test
    void 검토_중_취소한_예약은_지연된_승인으로_게시되지_않는다() {
        inCompany(() -> {
            CmsContentService content = context.getBean(CmsContentService.class);
            CmsContent.DTO page = page();
            String id = page.getOid();
            String eventId = service.schedule(id, System.currentTimeMillis() + 600000, page.getDraftRevOid())
                    .getOid();
            content.submitReview(id, "writer");
            service.cancel(eventId);
            assertThrows(CmException.class, () -> content.approveReview(id, "reviewer", null));
            assertNull(content.getLiveContent(id));
            assertEquals("DRAFT", content.getContent(id).getCntStatus());
        });
    }

    /** 예약 시각이 지난 뒤 승인한 문서는 워커 재시작과 재시도 후에도 승인 버전만 공개한다. */
    @Test
    void 뒤늦게_승인한_예약은_복구_후에도_승인을_유지한다() {
        inCompany(() -> {
            CmsContentService content = context.getBean(CmsContentService.class);
            CmsContent.DTO page = page();
            String id = page.getOid();
            String eventId = service.schedule(id, System.currentTimeMillis() + 600000, page.getDraftRevOid())
                    .getOid();
            content.submitReview(id, "writer");
            makeDue(eventId);
            assertFalse(service.claimDue(eventId));
            content.approveReview(id, "reviewer", null);
            assertTrue(service.claimDue(eventId));
            expire(eventId);
            service.processDue(10);
            assertNull(content.getLiveContent(id));
            assertEquals("FAILED", service.activeSchedule(id).getPubStatus());
            assertEquals("APPROVED", service.requeue(eventId).getPubStatus());
            service.processDue(10);
            assertEquals(page.getDraftRevOid(), content.getLiveContent(id).getLiveRevOid());
            assertNull(service.activeSchedule(id));
        });
    }

    /** 구버전에서 승인 정보 없이 실패했던 공식 문서는 재시도 후에도 승인을 기다린다. */
    @Test
    void 구버전_실패_건을_재시도해도_미승인_문서를_게시하지_않는다() {
        seed("legacy", "company", "REVIEW", "FAILED", 1L);
        new TransactionTemplate(jpaTransactionManager)
                .executeWithoutResult(tx ->
                        entityManager.find(CmsContentEntity.class, "c-legacy").setCntType("PAGE"));
        inCompany(() -> {
            assertThrows(CmException.class, () -> service.publishNow("legacy"));
            assertEquals("WAITING", service.requeue("legacy").getPubStatus());
            service.processDue(10);
            assertNull(context.getBean(CmsContentService.class).getLiveContent("c-legacy"));
        });
    }

    @AfterEach
    void 종료한다() {
        context.close();
    }

    /** 내장 스케줄러가 호출한 실제 발행 서비스는 지정 회사의 도래한 글만 커밋하고 다른 회사와 미래 글을 보존한다. */
    @Test
    void embeddedTriggerPublishesDueContent() throws InterruptedException {
        seed("due", "company", "REVIEW", "SCHEDULED", 1L);
        seed("future", "company", "REVIEW", "SCHEDULED", Long.MAX_VALUE);
        // 실제 라우터 대신 회사별로 H2를 분리하고 워커가 바인딩한 스키마로 서비스를 선택한다.
        CmsPubEventWorkerIntegrationTest other = new CmsPubEventWorkerIntegrationTest();
        other.start("jdbc:h2:mem:other_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "create-drop", "other");
        try (AnnotationConfigApplicationContext otherContext = other.context) {
            Map<String, CmsContentPubEventService> schemas = Map.of("company", service, "other", other.service);
            other.seed("due", "other", "REVIEW", "SCHEDULED", 1L);
            java.util.concurrent.CountDownLatch completed = new java.util.concurrent.CountDownLatch(1);
            CmsContentPubEventService callback = mock(CmsContentPubEventService.class);
            doAnswer(call -> {
                        schemas.get(CmScopedHelper.ctx().getSchemaId()).processDue(call.getArgument(0, Integer.class));
                        completed.countDown();
                        return null;
                    })
                    .when(callback)
                    .processDue(7);
            try (AnnotationConfigApplicationContext scheduler = CmsSchedulerTest.start(
                    true, Map.of("now.scheduler.enabled", "true", "now.scheduler.job", "cms.publish"), callback)) {
                assertTrue(completed.await(10, java.util.concurrent.TimeUnit.SECONDS));
                assertEquals("PUBLISHED", event("due").getPubStatus());
                assertEquals("SCHEDULED", other.event("due").getPubStatus());
                assertEquals("SCHEDULED", event("future").getPubStatus());
                verify(callback, times(1)).processDue(7);
            }
        }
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
        EntityManagerFactory entityManagerFactory(org.springframework.core.env.Environment environment) {
            return new Configuration()
                    .setProperty("hibernate.connection.url", environment.getRequiredProperty("test.url"))
                    .setProperty("hibernate.connection.username", "sa")
                    .setProperty("hibernate.connection.password", "")
                    .setProperty("hibernate.hbm2ddl.auto", environment.getRequiredProperty("test.ddl"))
                    .addAnnotatedClass(CmsContentEntity.class)
                    .addAnnotatedClass(CmsContentRevisionEntity.class)
                    .addAnnotatedClass(CmsContentReviewEntity.class)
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
                EntityManager entityManager,
                CmsContentRepository cmsContentJPAdapterRepository,
                CmsContentRevisionRepository cmsContentRevisionJPAdapterRepository,
                CmsContentPubEventRepository pubEvents,
                EventPublisher eventPublisher) {
            return new DefaultCmsContentService(
                    () -> UUID.randomUUID().toString(),
                    cmsContentJPAdapterRepository,
                    cmsContentRevisionJPAdapterRepository,
                    new CmsContentReviewJPAdapterRepository(
                            new JpaRepositoryFactory(entityManager).getRepository(CmsContentReviewJPARepository.class),
                            entityManager,
                            new ModelMapper(),
                            () -> UUID.randomUUID().toString()),
                    mock(CmsContentRevisionService.class),
                    mock(CmsContentReviewService.class),
                    eventPublisher,
                    mock(CmsContentTaxonRepository.class),
                    pubEvents);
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
