package com.nowone.cms.approval;

import com.nowone.approval.inter.*;
import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.constant.CmsConst.*;
import com.nowone.cms.cmm.dto.*;
import com.nowone.cms.persistence.*;
import com.nowone.cms.service.*;
import jakarta.persistence.EntityManager;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class CmsPublicationAction implements Action<CmsContent.DTO>, CmsReviewFlow {
    private final Environment environment;
    private final EntityManager entityManager;
    private final ApprovalService approvalService;
    private final ApprovalJobs approvalJobs;
    private final CmsContentRepository cmsContentRepository;
    private final CmsContentPubEventRepository cmsContentPubEventRepository;
    private final ObjectProvider<CmsContentService> contents;
    private final ObjectProvider<CmsContentPubEventService> events;
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final ScopedValue<CmsContent.DTO> submission = ScopedValue.newInstance();
    private final ScopedValue<CmsApprovalEntity> applying = ScopedValue.newInstance();

    public CmsPublicationAction(
            Environment environment,
            EntityManager entityManager,
            ApprovalService approvalService,
            ApprovalJobs approvalJobs,
            CmsContentRepository cmsContentRepository,
            CmsContentPubEventRepository cmsContentPubEventRepository,
            ObjectProvider<CmsContentService> contents,
            ObjectProvider<CmsContentPubEventService> events,
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            @Qualifier("defaultAmAccessChecker") CmAccessChecker cmAccessChecker) {
        this.environment = environment;
        this.entityManager = entityManager;
        this.approvalService = approvalService;
        this.approvalJobs = approvalJobs;
        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentPubEventRepository = cmsContentPubEventRepository;
        this.contents = contents;
        this.events = events;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
    }

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private String setting(String company, String key) {
        return environment.getProperty("now.cms.approval." + company + "." + key);
    }

    @Override
    public String name() {
        return "CMS.CONTENT.PUBLISH";
    }

    @Override
    public void checkScope(String company, String schema) {
        if (company == null || schema == null || !schema.equals(setting(company, "schema"))) throw denied();
    }

    private boolean enabled(CmsContent.DTO c) {
        if (ContentType.POST.equals(c.getCntType())) return false;
        String company =
                CmScopedHelper.ctx() == null ? null : CmScopedHelper.ctx().getCompOid();
        if (company == null || setting(company, "schema") == null) return false;
        checkScope(company, CmScopedHelper.ctx().getSchemaId());
        if (c.getCompOid() != null && !company.equals(c.getCompOid())) throw denied();
        return true;
    }

    private boolean allowed(String user) {
        return user != null && cmAccessChecker.check(user, "/adm/cms-content");
    }

    @Override
    public boolean canReview(String company, String user) {
        String extra = setting(company, "reviewers");
        return allowed(user)
                && (user.equals(setting(company, "reviewer"))
                        || extra != null
                                && Arrays.stream(extra.split(","))
                                        .map(String::trim)
                                        .anyMatch(user::equals));
    }

    @Override
    public boolean mayRequest(String company, Reference ref) {
        return allowed(ref.requester());
    }

    @Override
    public boolean readable(CmUserInfo user, Reference ref) {
        return allowed(user.getOid());
    }

    @Override
    public Preview preview(CmUserInfo user, Reference ref) {
        return new Preview("공식 콘텐츠 발행", null, "/adm/cms-content");
    }

    @Override
    public Preview detailPreview(CmUserInfo user, Reference ref) {
        CmsContent.DTO c = cmsContentRepository.get(ref.subject().target());
        if (c == null || !enabled(c)) throw denied();
        return new Preview("공식 콘텐츠 발행", c.getCntTitle() + " · " + ref.subject().version(), "/adm/cms-content");
    }

    private CmsApprovalEntity active(String target) {
        return entityManager
                .createQuery("select a from CmsApprovalEntity a where a.active=:target", CmsApprovalEntity.class)
                .setParameter("target", target)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    private CmsApprovalEntity link(String oid) {
        CmsApprovalEntity link = entityManager.find(CmsApprovalEntity.class, oid);
        if (link == null) throw denied();
        return link;
    }

    private boolean internal(String target) {
        return applying.isBound() && target.equals(applying.get().content);
    }

    @Override
    public Access reviewAccess(CmsContent.DTO content) {
        if (!enabled(content)) return new Access(true, null);
        CmsApprovalEntity row = active(content.getOid());
        if (row == null || !row.revision.equals(content.getDraftRevOid())) return new Access(false, null);
        Receipt pending = approvalService.pendingDecision(this, row.oid);
        return pending == null
                ? new Access(false, null)
                : new Access(true, new CmsContent.ReviewTarget(row.oid, row.revision, pending.version()));
    }

    @Override
    public CmsContent.DTO route(
            CmsContent.DTO content, String user, String feedback, String type, CmsContent.ReviewTarget target) {
        if (!enabled(content) || internal(content.getOid())) return null;
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || !Objects.equals(actor.getOid(), user) || !allowed(user)) throw denied();
        if (ReviewType.SUBMIT.equals(type)) {
            ScopedValue.where(submission, content)
                    .run(() -> approvalService.request(this, UUID.randomUUID().toString(), content));
            return null;
        }
        CmsApprovalEntity row = active(content.getOid());
        if (row == null
                || target == null
                || !row.oid.equals(target.approvalOid())
                || !row.revision.equals(target.draftRevOid())
                || !row.revision.equals(content.getDraftRevOid())) throw denied();
        approvalService.decide(
                this,
                row.oid,
                new Decision(
                        target.version(),
                        ReviewType.APPROVE.equals(type) ? Status.APPROVED : Status.REJECTED,
                        feedback,
                        "cms-" + target.version()));
        return cmsContentRepository.get(content.getOid());
    }

    @Override
    public void recorded(CmsContent.DTO content, CmsContentReview.DTO review) {
        if (!enabled(content)) return;
        CmsApprovalEntity row = internal(content.getOid()) ? applying.get() : active(content.getOid());
        if (row == null) throw denied();
        if (ReviewType.SUBMIT.equals(review.getReviewType())) row.submission = review.getOid();
        else row.decision = review.getOid();
    }

    @Override
    public Subject prepare(CmUserInfo actor, String oid, CmsContent.DTO content) {
        if (!submission.isBound()
                || submission.get() != content
                || !enabled(content)
                || !actor.getOid().equals(content.getOwnerUserOid())
                || content.getDraftRevOid() == null) throw denied();
        CmsApprovalEntity row = new CmsApprovalEntity();
        row.oid = oid;
        row.active = row.content = content.getOid();
        row.revision = content.getDraftRevOid();
        CmsContentPubEvent.DTO event = cmsContentPubEventRepository.active(row.content);
        if (event != null) {
            if (!PubStatus.WAITING.equals(event.getPubStatus())
                    || !row.revision.equals(event.getRevOid())
                    || event.getScheduledTime() == null) throw denied();
            row.event = event.getOid();
            row.time = event.getScheduledTime();
        }
        entityManager.persist(row);
        return new Subject(row.content, row.revision, setting(actor.getCompOid(), "reviewer"));
    }

    @Override
    public boolean matches(String oid, CmsContent.DTO content) {
        CmsApprovalEntity row = link(oid);
        return row.content.equals(content.getOid()) && row.revision.equals(content.getDraftRevOid());
    }

    @Override
    public ApprovalPlan defaults(String company) {
        String reviewer = setting(company, "reviewer");
        if (reviewer == null || reviewer.isBlank()) return null;
        return new ApprovalPlan(
                "1",
                Requirement.MANDATORY,
                Set.of(),
                Requirement.MANDATORY,
                List.of(Step.one(reviewer)),
                Mode.IMMEDIATE,
                0,
                Evidence.REFERENCE,
                "",
                true);
    }

    @Override
    public ApprovalPlan plan(String company, Reference ref) {
        ApprovalPlan base = defaults(company);
        if (base == null) throw denied();
        CmsApprovalEntity row = link(ref.oid());
        if (row.event == null) return base;
        return new ApprovalPlan(
                base.version(),
                base.upper(),
                base.allowed(),
                base.selected(),
                base.steps(),
                Mode.EXTERNAL,
                row.time,
                base.evidence(),
                "",
                true);
    }

    private static void checkEvent(CmsApprovalEntity row, CmsContentPubEvent.DTO e) {
        if (e == null
                || !Objects.equals(row.event, e.getOid())
                || !row.content.equals(e.getCntOid())
                || !row.revision.equals(e.getRevOid())
                || !Objects.equals(row.time, e.getScheduledTime())) throw denied();
    }

    private CmsContent.DTO validate(Reference ref) {
        CmsApprovalEntity row = link(ref.oid());
        CmsContent.DTO c = cmsContentRepository.getForUpdate(row.content);
        if (c == null
                || !enabled(c)
                || !row.content.equals(row.active)
                || !row.content.equals(ref.subject().target())
                || !row.revision.equals(ref.subject().version())) throw denied();
        CmsContentPubEvent.DTO event = cmsContentPubEventRepository.active(row.content);
        if (row.event != null) checkEvent(row, event);
        else if (event != null) throw denied();
        if (row.decision == null) {
            if (!ContentStatus.REVIEW.equals(c.getCntStatus())
                    || !row.revision.equals(c.getDraftRevOid())
                    || event != null && !PubStatus.WAITING.equals(event.getPubStatus())) throw denied();
        } else if (event == null || !PubStatus.APPROVED_RUNNING.equals(event.getPubStatus())) throw denied();
        return c;
    }

    @Override
    public boolean current(String company, Reference ref) {
        validate(ref);
        return true;
    }

    @Override
    public void reviewing(String company, Reference ref, String user, Decision decision, Status status) {
        CmsContent.DTO c = validate(ref);
        if (user.equals(c.getOwnerUserOid()) || !mayRequest(company, ref)) throw denied();
        if (status == Status.REJECTED) {
            CmsApprovalEntity row = link(ref.oid());
            ScopedValue.where(applying, row)
                    .run(() -> contents.getObject().rejectReview(row.content, user, decision.reason()));
            row.active = null;
        }
    }

    @Override
    public void approved(String company, Reference ref, String user, String reason, Mode mode) {
        CmsApprovalEntity row = link(ref.oid());
        ScopedValue.where(applying, row).run(() -> contents.getObject().approveReview(row.content, user, reason));
        if (mode == Mode.IMMEDIATE) row.active = null;
    }

    @Override
    public void apply(String company, String requester, String oid, Subject subject) {
        throw denied();
    }

    @Override
    public void publishing(CmsContent.DTO c, CmsContentPubEvent.DTO event, String revision) {
        if (!enabled(c)) return;
        if (internal(c.getOid())
                && applying.get().event == null
                && applying.get().revision.equals(revision)) return;
        CmsApprovalEntity row = active(c.getOid());
        if (row == null || !row.revision.equals(revision)) throw denied();
        checkEvent(row, event);
        approvalJobs.external(this, row.oid, Execution.SUCCEEDED, row.event);
        row.active = null;
    }

    @Override
    public void checkSchedule(CmsContent.DTO c) {
        if (enabled(c) && !internal(c.getOid()) && active(c.getOid()) != null) throw denied();
    }

    @Override
    public void scheduled(CmsContentPubEvent.DTO e) {
        CmsContent.DTO c = cmsContentRepository.get(e.getCntOid());
        if (!enabled(c)) return;
        CmsApprovalEntity row = active(c.getOid());
        if (row == null) throw denied();
        checkEvent(row, e);
        approvalJobs.external(
                this,
                row.oid,
                PubStatus.APPROVED_FAILED.equals(e.getPubStatus()) ? Execution.FAILED : Execution.PENDING,
                row.event);
    }

    @Override
    public void closed(String company, Reference ref, Status status) {
        if (status == Status.REJECTED) return;
        CmsApprovalEntity row = link(ref.oid());
        CmsContent.DTO c = cmsContentRepository.getForUpdate(row.content);
        if (c == null || !enabled(c)) throw denied();
        if (row.event != null) {
            checkEvent(row, cmsContentPubEventRepository.active(row.content));
            ScopedValue.where(applying, row).run(() -> events.getObject().cancel(row.event));
        } else if (ContentStatus.REVIEW.equals(c.getCntStatus()) && row.revision.equals(c.getDraftRevOid())) {
            cmsContentRepository.edit(
                    c.toBuilder().cntStatus(ContentStatus.DRAFT).build());
        }
        row.active = null;
    }
}
