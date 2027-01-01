package com.nowone.approval.persistence.jpa;

import com.google.gson.Gson;
import com.nowone.approval.inter.ApprovalAdministration.*;
import com.nowone.approval.inter.ApprovalPlan;
import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.approval.persistence.Ledger;
import com.nowone.approval.persistence.Ledger.*;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import jakarta.persistence.*;
import java.util.*;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
public class JpaApprovalRepository implements ApprovalRepository {
    private final EntityManager entityManager;

    @Override
    public List<Revision> rules(String action, int limit) {
        return entityManager
                .createQuery(
                        "select r from ApprovalRuleEntity r where r.action=:action order by r.number desc",
                        ApprovalRuleEntity.class)
                .setParameter("action", action)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(r -> new Revision(
                        r.number,
                        r.baseVersion,
                        r.rule == null ? null : JSON.fromJson(r.rule, Rule.class),
                        r.editor,
                        r.changedAt))
                .toList();
    }

    @Override
    public void appendRule(String oid, String action, Revision revision) {
        ApprovalRuleEntity r = new ApprovalRuleEntity();
        r.oid = oid;
        r.action = action;
        r.number = revision.number();
        r.baseVersion = revision.baseVersion();
        r.rule = revision.rule() == null ? null : JSON.toJson(revision.rule());
        r.editor = revision.editor();
        r.changedAt = revision.changedAt();
        try {
            entityManager.persist(r);
            entityManager.flush();
        } catch (org.hibernate.exception.ConstraintViolationException conflict) {
            throw new ConcurrentModificationException(conflict);
        }
    }

    private static final Gson JSON = new Gson();

    public JpaApprovalRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void requireSchema(String schema) {
        String actual = entityManager.unwrap(Session.class).doReturningWork(java.sql.Connection::getSchema);
        if (!schema.equals(actual)) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public Optional<Ledger> previous(String action, String requester, String key) {
        return entityManager
                .createQuery("""
                select a from ApprovalEntity a where a.action=:action and a.requester=:user and a.requestKey=:key
                """, ApprovalEntity.class)
                .setParameter("action", action)
                .setParameter("user", requester)
                .setParameter("key", key)
                .getResultList()
                .stream()
                .findFirst()
                .map(this::load);
    }

    @Override
    public Optional<Ledger> get(String action, String oid, boolean lock) {
        ApprovalEntity request = entityManager.find(ApprovalEntity.class, oid);
        if (request == null || !action.equals(request.action)) return Optional.empty();
        if (lock) entityManager.refresh(request, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(load(request));
    }

    @Override
    public boolean occupied(String action, String target, String field, boolean editing) {
        return !entityManager
                .createQuery("""
            select a.oid from ApprovalEntity a where a.action=:action and a.target=:target and a.slot like 'OPEN:%'
            and (:allFields=true or a.slot='OPEN:' or a.slot=:slot) and (:editing=false or a.editLocked=true)
            """, String.class)
                .setParameter("action", action)
                .setParameter("target", target)
                .setParameter("allFields", field.isEmpty())
                .setParameter("slot", "OPEN:" + field)
                .setParameter("editing", editing)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    public List<Ledger> page(Box box, String user, int offset, int limit) {
        String condition = switch (box) {
            case WAITING ->
                "exists(select r.oid from ApprovalReviewerEntity r where r.step.request=a and r.userOid=:user and r.status='PENDING')";
            case SUBMITTED -> "a.requester=:user";
            case PROCESSED ->
                "exists(select d.oid from ApprovalDecisionEntity d where d.reviewer.step.request=a and d.actor=:user)";
        };
        return loadPage(
                entityManager
                        .createQuery(
                                "select a from ApprovalEntity a where " + condition
                                        + " order by a.requestedAt desc,a.oid",
                                ApprovalEntity.class)
                        .setParameter("user", user)
                        .setFirstResult(offset)
                        .setMaxResults(limit)
                        .getResultList(),
                false);
    }

    @Override
    public List<Work> due(long now, int limit) {
        return entityManager
                .createQuery(
                        "select a from ApprovalEntity a where a.nextWork<=:now order by a.nextWork,a.oid",
                        ApprovalEntity.class)
                .setParameter("now", now)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(a -> new Work(a.action, a.oid, a.version, a.nextWork))
                .toList();
    }

    @Override
    public void defer(Work work, long now) {
        entityManager
                .createQuery("""
                update ApprovalEntity a set a.nextWork=:now
                where a.oid=:oid and a.action=:action and a.version=:version
                and a.nextWork=:due and a.nextWork<:now
                """)
                .setParameter("now", now)
                .setParameter("oid", work.oid())
                .setParameter("action", work.action())
                .setParameter("version", work.version())
                .setParameter("due", work.due())
                .executeUpdate();
    }

    private Ledger load(ApprovalEntity a) {
        return loadPage(List.of(a), true).getFirst();
    }

    private List<Ledger> loadPage(List<ApprovalEntity> requests, boolean full) {
        if (requests.isEmpty()) return List.of();
        Map<ApprovalEntity, Ledger> rows = new LinkedHashMap<>();
        for (ApprovalEntity a : requests) {
            Ledger l = new Ledger(
                    a.oid,
                    a.action,
                    a.requester,
                    a.requestKey,
                    new Subject(a.target, a.baseVersion, a.originalReviewer),
                    JSON.fromJson(a.snapshot, ApprovalPlan.class),
                    a.evidence,
                    a.requestedAt);
            l.version = a.version;
            l.status = a.status;
            rows.put(a, l);
        }
        for (ApprovalStepEntity s : entityManager
                .createQuery(
                        "select s from ApprovalStepEntity s where s.request in :requests order by s.stepNo",
                        ApprovalStepEntity.class)
                .setParameter("requests", requests)
                .getResultList()) rows.get(s.request).stages.add(new Stage(s.oid, s.stepNo, s.status, s.dueAt));
        for (ApprovalReviewerEntity r : entityManager
                .createQuery(
                        "select r from ApprovalReviewerEntity r join fetch r.step s where s.request in :requests",
                        ApprovalReviewerEntity.class)
                .setParameter("requests", requests)
                .getResultList()) {
            rows.get(r.step.request)
                    .stages
                    .get(r.step.stepNo - 1)
                    .members
                    .put(
                            r.userOid,
                            new Assignment(
                                    r.oid,
                                    r.userOid,
                                    Set.copyOf(Arrays.asList(JSON.fromJson(r.sources, Candidate[].class))),
                                    r.assignedAt,
                                    "REMOVED".equals(r.status)));
        }
        if (full) {
            for (ApprovalDecisionEntity d : entityManager
                    .createQuery("""
                select d from ApprovalDecisionEntity d join fetch d.reviewer r join fetch r.step s
                where s.request in :requests order by d.version
                """, ApprovalDecisionEntity.class)
                    .setParameter("requests", requests)
                    .getResultList())
                rows.get(d.reviewer.step.request)
                        .votes
                        .add(new Vote(
                                d.oid,
                                d.reviewer.step.stepNo,
                                d.reviewer.oid,
                                d.actor,
                                new Decision(d.version, d.type, d.reason, d.decisionKey),
                                d.decidedAt));
            for (ApprovalHistoryEntity h : entityManager
                    .createQuery(
                            "select h from ApprovalHistoryEntity h where h.request in :requests order by h.eventNo",
                            ApprovalHistoryEntity.class)
                    .setParameter("requests", requests)
                    .getResultList())
                rows.get(h.request)
                        .history
                        .add(new Audit(
                                h.oid,
                                new Event(h.eventNo, h.eventType, h.actor, h.previous, h.next, h.occurredAt, h.reason),
                                h.reference));
        }
        for (ApprovalExecutionEntity e : entityManager
                .createQuery(
                        "select e from ApprovalExecutionEntity e where e.request in :requests order by e.attempt",
                        ApprovalExecutionEntity.class)
                .setParameter("requests", requests)
                .getResultList()) {
            Run run = new Run(e.oid, e.attempt);
            run.status = Execution.valueOf(e.status);
            run.started = e.startedAt;
            run.finished = e.finishedAt;
            run.result = e.resultRef;
            run.error = e.errorCode;
            rows.get(e.request).attempts.add(run);
        }
        return List.copyOf(rows.values());
    }

    @Override
    public void save(Ledger l) {
        ApprovalEntity a = entityManager.find(ApprovalEntity.class, l.oid);
        boolean fresh = a == null;
        if (fresh) {
            a = new ApprovalEntity();
            a.oid = l.oid;
            a.action = l.action;
            a.requestKey = l.key;
            a.requester = l.requester;
            a.target = l.subject.target();
            a.baseVersion = l.subject.version();
            a.originalReviewer = l.subject.reviewer();
            a.ruleVersion = l.plan.version();
            a.snapshot = JSON.toJson(l.plan);
            a.evidence = l.evidence;
            a.requestedAt = l.created;
        }
        a.status = l.status;
        a.version = l.version;
        a.nextWork = l.nextWork;
        a.slot = l.open() ? "OPEN:" + l.plan.independentField() : "CLOSED:" + l.oid;
        a.editLocked = l.open() && l.plan.editLocked();
        if (fresh) entityManager.persist(a);
        for (Stage stage : l.stages) saveStage(a, l, stage);
        for (Vote vote : l.votes) {
            if (entityManager.find(ApprovalDecisionEntity.class, vote.oid()) != null) continue;
            ApprovalDecisionEntity d = new ApprovalDecisionEntity();
            d.oid = vote.oid();
            d.actor = vote.actor();
            d.reviewer = entityManager.getReference(ApprovalReviewerEntity.class, vote.assignment());
            d.type = vote.decision().status();
            d.version = vote.decision().version();
            d.reason = vote.decision().reason();
            d.decisionKey = vote.decision().key();
            d.decidedAt = vote.time();
            entityManager.persist(d);
        }
        for (Audit audit : l.history) {
            if (entityManager.find(ApprovalHistoryEntity.class, audit.oid()) != null) continue;
            Event event = audit.event();
            ApprovalHistoryEntity h = new ApprovalHistoryEntity();
            h.oid = audit.oid();
            h.request = a;
            h.eventNo = event.sequence();
            h.eventType = event.type();
            h.actor = event.actor();
            h.reference = audit.reference();
            h.occurredAt = event.time();
            h.previous = event.before();
            h.next = event.after();
            h.reason = event.reason();
            entityManager.persist(h);
        }
        for (Run run : l.attempts) {
            ApprovalExecutionEntity e = entityManager.find(ApprovalExecutionEntity.class, run.oid);
            boolean insert = e == null;
            if (insert) {
                e = new ApprovalExecutionEntity();
                e.oid = run.oid;
                e.request = a;
                e.attempt = run.number;
                e.executionKey = l.oid;
                e.mode = l.plan.mode().name();
                e.scheduledAt = l.plan.mode() == Mode.SCHEDULED ? l.plan.scheduledAt() : null;
            }
            e.status = run.status.name();
            e.startedAt = run.started;
            e.finishedAt = run.finished;
            e.resultRef = run.result;
            e.errorCode = run.error;
            if (insert) entityManager.persist(e);
        }
        entityManager.flush();
    }

    private void saveStage(ApprovalEntity a, Ledger l, Stage stage) {
        ApprovalStepEntity s = entityManager.find(ApprovalStepEntity.class, stage.oid);
        boolean fresh = s == null;
        if (fresh) {
            Step spec = l.plan.steps().get(stage.number - 1);
            s = new ApprovalStepEntity();
            s.oid = stage.oid;
            s.request = a;
            s.stepNo = stage.number;
            s.approvalRule = spec.quorum().name();
            s.requiredCount = spec.threshold();
            s.rejectionRule = spec.rejection().name();
        }
        s.status = stage.state;
        s.dueAt = stage.due;
        if (fresh) entityManager.persist(s);
        for (Assignment member : stage.members.values()) {
            ApprovalReviewerEntity r = entityManager.find(ApprovalReviewerEntity.class, member.oid());
            boolean insert = r == null;
            if (insert) {
                r = new ApprovalReviewerEntity();
                r.oid = member.oid();
                r.step = s;
                r.userOid = member.user();
                r.sources = JSON.toJson(member.sources());
                r.assignedAt = member.assigned();
            }
            r.status = member.removed()
                    ? "REMOVED"
                    : l.votes.stream()
                            .filter(v -> v.assignment().equals(member.oid()))
                            .map(v -> v.decision().status().name())
                            .findFirst()
                            .orElse(stage.state);
            if (insert) entityManager.persist(r);
        }
    }
}
