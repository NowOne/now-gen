package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.approval.inter.*;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.jpa.*;
import com.nowone.cm.context.*;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.*;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.*;
import com.nowone.cms.persistence.jpa.*;
import com.nowone.cms.persistence.jpa.entity.*;
import com.nowone.cms.persistence.jpa.repository.*;
import com.nowone.cms.service.*;
import jakarta.persistence.*;
import java.util.*;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.*;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

class CmsApprovalIntegrationTest {
    @EnableTransactionManagement
    static class Transactions {}

    final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    EntityManagerFactory factory;
    EntityManager em;
    CmsContentService content;
    CmsContentPubEventService events;
    ApprovalService approval;
    TransactionTemplate tx;
    String actor = "author";
    CmAccessChecker access = mock(CmAccessChecker.class);
    String oid;

    @BeforeEach
    void open() {
        Configuration cfg = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:" + UUID.randomUUID())
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        for (Class<?> type : List.of(
                CmsContentEntity.class,
                CmsContentRevisionEntity.class,
                CmsContentReviewEntity.class,
                CmsContentPubEventEntity.class,
                CmsContentTaxonEntity.class,
                CmsTaxonEntity.class,
                CmsBoardEntity.class,
                CmsContentBoardEntity.class,
                CmsRouteEntity.class,
                CmsCommentEntity.class,
                ApprovalEntity.class,
                ApprovalStepEntity.class,
                ApprovalReviewerEntity.class,
                ApprovalDecisionEntity.class,
                ApprovalHistoryEntity.class,
                ApprovalExecutionEntity.class,
                ApprovalRuleEntity.class)) cfg.addAnnotatedClass(type);
        cfg.addAnnotatedClass(com.nowone.cms.approval.CmsApprovalEntity.class);
        factory = cfg.buildSessionFactory();
        em = SharedEntityManagerCreator.createSharedEntityManager(factory);
        JpaTransactionManager tm = new JpaTransactionManager(factory);
        tx = new TransactionTemplate(tm);
        JpaRepositoryFactory r = new JpaRepositoryFactory(em);
        IdGenerator ids = () -> UUID.randomUUID().toString();
        ModelMapper map = new ModelMapper();
        EventPublisher publisher = mock(EventPublisher.class);
        CmsContentRepository c =
                new CmsContentJPAdapterRepository(r.getRepository(CmsContentJPARepository.class), em, map, ids);
        CmsContentRevisionRepository v = new CmsContentRevisionJPAdapterRepository(
                r.getRepository(CmsContentRevisionJPARepository.class), em, map, ids);
        CmsContentReviewRepository h = new CmsContentReviewJPAdapterRepository(
                r.getRepository(CmsContentReviewJPARepository.class), em, map, ids);
        CmsContentTaxonRepository t = new CmsContentTaxonJPAdapterRepository(
                r.getRepository(CmsContentTaxonJPARepository.class), em, map, ids);
        CmsContentPubEventRepository e = new CmsContentPubEventJPAdapterRepository(
                r.getRepository(CmsContentPubEventJPARepository.class), em, map, ids);
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "approval",
                        Map.of(
                                "now.cms.approval.A.schema",
                                "PUBLIC",
                                "now.cms.approval.A.reviewer",
                                "reviewer",
                                "now.cms.pub-event.worker.enabled",
                                "true",
                                "now.cms.pub-event.worker.comp-oids",
                                "A")));
        context.register(Transactions.class);
        context.registerBean(EntityManager.class, () -> em);
        context.registerBean(JpaTransactionManager.class, () -> tm);
        context.registerBean(IdGenerator.class, () -> ids);
        context.registerBean(
                "securityLoggedInfoService",
                LoggedInfoService.class,
                () -> () -> CmUserInfo.builder()
                        .compOid("A")
                        .oid(actor)
                        .userId(actor)
                        .build());
        context.registerBean("defaultAmAccessChecker", CmAccessChecker.class, () -> access);
        when(access.check(anyString(), eq("/adm/cms-content"))).thenReturn(true);
        context.registerBean(CmsContentRepository.class, () -> c);
        context.registerBean(CmsContentPubEventRepository.class, () -> e);
        context.registerBean(
                CmsContentService.class,
                () -> new DefaultCmsContentService(
                        ids,
                        c,
                        v,
                        h,
                        new DefaultCmsContentRevisionService(ids, v, publisher),
                        new DefaultCmsContentReviewService(ids, h, publisher),
                        publisher,
                        t,
                        e));
        context.registerBean(
                CmsContentPubEventService.class,
                () -> new DefaultCmsContentPubEventService(
                        ids, e, publisher, c, v, context.getBean(CmsContentService.class)));
        context.scan("com.nowone.approval", "com.nowone.cms.approval");
        context.refresh();
        content = context.getBean(CmsContentService.class);
        events = context.getBean(CmsContentPubEventService.class);
        approval = context.getBean(ApprovalService.class);
    }

    @AfterEach
    void close() {
        context.close();
        if (factory != null) factory.close();
    }

    private ScopedValue.Carrier company() {
        return ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("test", null, "A", "PUBLIC"));
    }

    private CmsContent.DTO draft() {
        CmsContent.DTO c = content.add(CmsContent.DTO
                .builder()
                .compOid("A")
                .ownerUserOid("author")
                .cntType("PAGE")
                .cntTitle("제목")
                .cntSummary("요약")
                .cntBody("본문")
                .build());
        oid = c.getOid();
        return c;
    }

    /** 회수 후 같은 작업본을 다시 상신해도 이전 화면의 승인은 적용되지 않는다. */
    @Test
    void withdrawnReviewCannotApproveResubmission() {
        company().run(() -> {
            draft();
            Item first = submit();
            CmsContent.ReviewTarget previous = target();
            actor = "author";
            approval.withdraw(action(), first.receipt().oid(), 0, "보완");
            Item next = submit();
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, "이전 화면", previous));
            assertThrows(CmException.class, () -> content.rejectReview(oid, actor, "이전 화면", previous));
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, "대상 누락"));
            CmsContent.ReviewTarget current = target();
            assertThrows(
                    CmException.class,
                    () -> content.approveReview(
                            oid,
                            actor,
                            "다른 버전",
                            new CmsContent.ReviewTarget(current.approvalOid(), "other", current.version())));
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(next.receipt(), approval.get(action(), next.receipt().oid()));
        });
    }

    /** 같은 검토자가 연속 단계에 있어도 승인 재전송으로 다음 단계가 처리되지 않는다. */
    @Test
    void duplicateDecisionCannotAdvanceNextStep() {
        company().run(() -> {
            actor = "editor";
            when(access.check("editor", "/adm/approval-settings")).thenReturn(true);
            ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
            ApprovalAdministration.Settings settings = admin.settings().getFirst();
            ApprovalPlan.Step step = ApprovalPlan.Step.one("reviewer");
            admin.update(new ApprovalAdministration.Change(
                    settings.action(),
                    settings.baseVersion(),
                    0,
                    new ApprovalAdministration.Rule(ApprovalPlan.Requirement.MANDATORY, List.of(step, step))));
            actor = "author";
            String revision = draft().getDraftRevOid();
            submit();
            CmsContent.ReviewTarget first = target();
            Runnable vote = () -> content.approveReview(oid, actor, "동의", first);
            vote.run();
            assertNull(content.get(oid).getLiveRevOid());
            vote.run();
            assertThrows(CmException.class, () -> content.rejectReview(oid, actor, "다른 결정", first));
            assertEquals(first.version() + 1, target().version());
            assertEquals(1L, count("CmsContentReviewEntity"));
            assertNull(content.get(oid).getLiveRevOid());
            content.approveReview(oid, actor, "다음 단계", target());
            assertEquals(revision, content.get(oid).getLiveRevOid());
        });
    }

    /** 회수한 A의 결정을 수정 후 다시 상신한 작업본 B에 적용할 수 없다. */
    @Test
    void changedDraftRequiresANewDecision() {
        company().run(() -> {
            CmsContent.DTO before = draft();
            Item first = submit();
            CmsContent.ReviewTarget previous = target();
            actor = "author";
            approval.withdraw(action(), first.receipt().oid(), 0, "보완");
            CmsContent.DTO edited =
                    content.edit(before.toBuilder().cntBody("수정한 본문").build());
            assertNotEquals(before.getDraftRevOid(), edited.getDraftRevOid());
            Item next = submit();
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, "수정 전", previous));
            assertThrows(CmException.class, () -> content.rejectReview(oid, actor, "수정 전", previous));
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(next.receipt(), approval.get(action(), next.receipt().oid()));
            content.approveReview(oid, actor, "수정 후", target());
            assertEquals(edited.getDraftRevOid(), content.get(oid).getLiveRevOid());
        });
    }

    private Item submit() {
        content.submitReview(oid, "author");
        actor = "reviewer";
        Item item = approval.inbox(Box.WAITING, 0, 10).getFirst();
        assertEquals("CMS.CONTENT.PUBLISH", item.action());
        return item;
    }

    private CmsContent.ReviewTarget target() {
        return content.reviewAccess(content.get(oid)).target();
    }

    private Action<?> action() {
        return context.getBean(Action.class);
    }
    /** CMS 제출 건을 공통 결재함에서 승인하면 심사 이력 두 건과 발행 한 건만 남는다. */
    @Test
    void inboxPublication() {
        company().run(() -> {
            String draft = draft().getDraftRevOid();
            Item item = submit();
            assertThrows(CmException.class, () -> content.publishRevision(oid, draft));
            assertThrows(
                    CmException.class,
                    () -> content.remove(
                            CmsContent.DTO.builder().oid(oid).updateUser(actor).build()));
            Decision decision = new Decision(0, Status.APPROVED, "확인", "vote");
            approval.decide(action(), item.receipt().oid(), decision);
            approval.decide(action(), item.receipt().oid(), decision);
            assertEquals(draft, content.get(oid).getLiveRevOid());
            assertEquals(
                    Execution.SUCCEEDED,
                    approval.detail(action(), item.receipt().oid()).item().execution());
            assertEquals(2L, count("CmsContentReviewEntity"));
            assertEquals(1L, count("CmsContentPubEventEntity"));
        });
    }

    /** 결재를 회수한 요청은 삭제를 막지 않는다. */
    @Test
    void removeAfterWithdrawal() {
        company().run(() -> {
            draft();
            Item item = submit();
            actor = "author";
            approval.withdraw(action(), item.receipt().oid(), 0, "삭제");
            assertNotNull(content.remove(
                    CmsContent.DTO.builder().oid(oid).updateUser(actor).build()));
        });
    }

    /** 예약 승인은 기존 예약을 재사용하며 발행 직전의 권한 회수와 실패·재시도를 원장에 반영한다. */
    @Test
    void scheduledRetry() {
        company().run(() -> {
            String revision = draft().getDraftRevOid();
            CmsContentPubEvent.DTO schedule = events.schedule(oid, System.currentTimeMillis() - 1);
            Item item = submit();
            String request = item.receipt().oid();
            content.approveReview(oid, actor, "검토 완료", target());
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(
                    Execution.PENDING, approval.detail(action(), request).item().execution());
            assertEquals(0, context.getBean(ApprovalJobs.class).run(10));
            assertThrows(CmException.class, () -> events.cancel(schedule.getOid()));
            assertTrue(events.claimDue(schedule.getOid()));
            when(access.check("reviewer", "/adm/cms-content")).thenReturn(false);
            assertThrows(CmException.class, () -> events.publishClaimed(schedule.getOid()));
            assertNull(content.get(oid).getLiveRevOid());
            events.failDue(schedule.getOid(), "BLOCKED", "blocked");
            when(access.check("reviewer", "/adm/cms-content")).thenReturn(true);
            assertEquals(
                    Execution.FAILED, approval.detail(action(), request).item().execution());
            events.requeue(schedule.getOid());
            assertEquals(
                    Execution.PENDING, approval.detail(action(), request).item().execution());
            assertTrue(events.claimDue(schedule.getOid()));
            events.publishClaimed(schedule.getOid());
            assertEquals(revision, content.get(oid).getLiveRevOid());
            Detail result = approval.detail(action(), request);
            assertEquals(Execution.SUCCEEDED, result.item().execution());
            assertEquals(2, result.attempts().size());
            assertEquals(1L, count("CmsContentPubEventEntity"));
            assertEquals(2L, count("CmsContentReviewEntity"));
        });
    }
    /** 저장된 예약 시각이 변경되면 기존 요청을 승인할 수 없고 다른 예약도 생성하지 않는다. */
    @Test
    void scheduleChanged() {
        company().run(() -> {
            draft();
            CmsContentPubEvent.DTO schedule = events.schedule(oid, System.currentTimeMillis() + 60000);
            Item item = submit();
            tx.executeWithoutResult(s -> em.createQuery(
                            "update CmsContentPubEventEntity e set e.scheduledTime=:changed where e.oid=:oid")
                    .setParameter("changed", schedule.getScheduledTime() + 100)
                    .setParameter("oid", schedule.getOid())
                    .executeUpdate());
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, "확인", target()));
            assertEquals(
                    Status.PENDING, approval.get(action(), item.receipt().oid()).status());
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(1L, count("CmsContentReviewEntity"));
        });
    }
    /** 공통 회수는 CMS의 심사 대기를 해제해 같은 원본을 다시 제출할 수 있게 한다. */
    @Test
    void withdrawal() {
        company().run(() -> {
            draft();
            Item item = submit();
            actor = "author";
            approval.withdraw(action(), item.receipt().oid(), 0, "보완");
            assertEquals("DRAFT", content.get(oid).getCntStatus());
            assertNotEquals(item.receipt().oid(), submit().receipt().oid());
        });
    }
    /** 승인된 예약을 공통 결재함에서 취소하면 CMS 발행 대상에 더는 포함되지 않는다. */
    @Test
    void cancelScheduled() {
        company().run(() -> {
            draft();
            CmsContentPubEvent.DTO schedule = events.schedule(oid, System.currentTimeMillis() + 60000);
            Item item = submit();
            content.approveReview(oid, actor, "확인", target());
            actor = "author";
            String req = item.receipt().oid();
            approval.cancel(action(), req, approval.get(action(), req).version(), "취소");
            assertNull(events.activeSchedule(oid));
            assertEquals(
                    Execution.CANCELLED, approval.detail(action(), req).item().execution());
            assertNull(content.get(oid).getLiveRevOid());
        });
    }

    /** 공통 설정의 두 단계 중 첫 승인만으로는 공개하지 않고 기존 심사 API에서 마지막 단계를 처리한다. */
    @Test
    void twoSteps() {
        company().run(() -> {
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource("extra", Map.of("now.cms.approval.A.reviewers", "editor")));
            actor = "editor";
            when(access.check("editor", "/adm/approval-settings")).thenReturn(true);
            ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
            ApprovalAdministration.Settings settings = admin.settings().getFirst();
            assertEquals(Set.of(ApprovalPlan.Requirement.MANDATORY), settings.choices());
            admin.update(new ApprovalAdministration.Change(
                    settings.action(),
                    settings.baseVersion(),
                    0,
                    new ApprovalAdministration.Rule(
                            ApprovalPlan.Requirement.MANDATORY,
                            List.of(ApprovalPlan.Step.one("reviewer"), ApprovalPlan.Step.one("editor")))));
            actor = "author";
            String revision = draft().getDraftRevOid();
            Item item = submit();
            String request = item.receipt().oid();
            approval.decide(action(), request, new Decision(0, Status.APPROVED, null, "one"));
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(1L, count("CmsContentReviewEntity"));
            actor = "editor";
            content.approveReview(oid, actor, "최종 승인", target());
            assertEquals(revision, content.get(oid).getLiveRevOid());
            assertEquals(2, approval.detail(action(), request).steps().size());
            assertEquals(1L, count("CmsContentPubEventEntity"));
            assertEquals(2L, count("CmsContentReviewEntity"));
            assertEquals(
                    1L,
                    tx.execute(s -> em.createQuery(
                                            "select count(a) from CmsApprovalEntity a where a.oid=:oid and a.active is null and a.submission is not null and a.decision is not null",
                                            Long.class)
                                    .setParameter("oid", request)
                                    .getSingleResult())
                            .longValue());
        });
    }
    /** 회사별 설정이 없는 기존 CMS는 별도 결재 원장 없이 기존 심사 절차를 유지한다. */
    @Test
    void disabled() {
        company().run(() -> {
            context.getEnvironment().getPropertySources().remove("approval");
            String revision = draft().getDraftRevOid();
            content.submitReview(oid, actor);
            actor = "reviewer";
            content.approveReview(oid, actor, "확인");
            assertEquals(revision, content.get(oid).getLiveRevOid());
            assertEquals(0L, count("ApprovalEntity"));
        });
    }
    /** 회사 스키마 설정이 다른 경우 심사 제출과 공통 원장 저장을 함께 차단한다. */
    @Test
    void mismatchedSchema() {
        company().run(() -> {
            draft();
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource("wrong", Map.of("now.cms.approval.A.schema", "OTHER")));
            assertThrows(CmException.class, () -> content.submitReview(oid, actor));
            assertEquals(0L, count("ApprovalEntity"));
            assertEquals(0L, count("CmsContentReviewEntity"));
        });
    }

    private long count(String type) {
        return tx.execute(s -> em.createQuery("select count(e) from " + type + " e", Long.class)
                .getSingleResult());
    }
    /** 기존 CMS 결정 API도 제출자·권한·사유를 검사하고 공통 요청만 반려한다. */
    @Test
    void legacyReview() {
        company().run(() -> {
            draft();
            Item item = submit();
            actor = "author";
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, null));
            actor = "reviewer";
            when(access.check("reviewer", "/adm/cms-content")).thenReturn(false);
            assertThrows(CmException.class, () -> content.approveReview(oid, actor, null));
            when(access.check("reviewer", "/adm/cms-content")).thenReturn(true);
            assertThrows(CmException.class, () -> content.rejectReview(oid, actor, " ", target()));
            content.rejectReview(oid, actor, "수정 필요", target());
            assertEquals(
                    Status.REJECTED,
                    approval.get(action(), item.receipt().oid()).status());
            assertNull(content.get(oid).getLiveRevOid());
            assertEquals(2L, count("CmsContentReviewEntity"));
        });
    }
}
