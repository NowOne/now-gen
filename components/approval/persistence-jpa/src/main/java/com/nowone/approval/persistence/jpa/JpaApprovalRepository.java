package com.nowone.approval.persistence.jpa;

import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import jakarta.persistence.*;
import java.util.Optional;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;

@Repository
public class JpaApprovalRepository implements ApprovalRepository {
    private final EntityManager entityManager;
    private final IdGenerator idGenerator;

    public JpaApprovalRepository(EntityManager entityManager, IdGenerator idGenerator) {
        this.entityManager = entityManager;
        this.idGenerator = idGenerator;
    }

    @Override
    public void requireSchema(String schema) {
        // 트랜잭션이 이미 다른 회사 또는 기본 스키마에 연결돼 있으면 조회 전에 중단한다.
        String actual = entityManager.unwrap(Session.class).doReturningWork(java.sql.Connection::getSchema);
        if (!schema.equals(actual)) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public Optional<Entry> previous(String action, String requester, String requestKey) {
        return entityManager
                .createQuery("""
            select a from ApprovalEntity a where a.action=:action
                and a.requester=:requester and a.requestKey=:requestKey
            """, ApprovalEntity.class)
                .setParameter("action", action)
                .setParameter("requester", requester)
                .setParameter("requestKey", requestKey)
                .getResultList()
                .stream()
                .findFirst()
                .map(this::snapshot);
    }

    @Override
    public Optional<Entry> get(String action, String oid, boolean lock) {
        ApprovalEntity request = entityManager.find(ApprovalEntity.class, oid);
        if (request == null || !request.action.equals(action)) return Optional.empty();
        if (lock) entityManager.refresh(request, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(snapshot(request));
    }

    private ApprovalReviewerEntity assignment(ApprovalEntity request) {
        // 다단계 결재선을 임의로 한 명의 결재로 처리하지 않는다.
        ApprovalReviewerEntity reviewer = entityManager
                .createQuery("""
            select r from ApprovalReviewerEntity r join fetch r.step s where s.request=:request
            """, ApprovalReviewerEntity.class)
                .setParameter("request", request)
                .getSingleResult();
        if (!reviewer.step.single()
                || !request.status.name().equals(reviewer.step.status)
                || !request.status.name().equals(reviewer.status)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        return reviewer;
    }

    private Entry snapshot(ApprovalEntity request) {
        ApprovalReviewerEntity reviewer = assignment(request);
        Decision decision = request.status == Status.PENDING
                ? null
                : entityManager
                        .createQuery(
                                "select d from ApprovalDecisionEntity d where d.reviewer=:reviewer",
                                ApprovalDecisionEntity.class)
                        .setParameter("reviewer", reviewer)
                        .getSingleResult()
                        .decision();
        return new Entry(
                request.oid,
                request.action,
                request.requester,
                request.requestKey,
                new Subject(request.target, request.baseVersion, reviewer.userOid),
                decision,
                request.status,
                request.version);
    }

    @Override
    public void add(Entry entry) {
        long now = System.currentTimeMillis();
        ApprovalEntity request = new ApprovalEntity(entry, now);
        ApprovalStepEntity step = new ApprovalStepEntity(idGenerator.id(), request);
        ApprovalReviewerEntity reviewer = new ApprovalReviewerEntity(
                idGenerator.id(), step, entry.subject().reviewer(), now);
        entityManager.persist(request);
        entityManager.persist(step);
        entityManager.persist(reviewer);
        entityManager.persist(new ApprovalHistoryEntity(
                idGenerator.id(), request, 1, "REQUESTED", entry.requester(), reviewer.oid, now));
    }

    @Override
    public void finish(String oid, String actor, Decision decision) {
        ApprovalEntity request = entityManager.find(ApprovalEntity.class, oid);
        ApprovalReviewerEntity reviewer = assignment(request);
        if (request.status != Status.PENDING
                || request.version != decision.version()
                || !actor.equals(reviewer.userOid)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        long now = System.currentTimeMillis();
        ApprovalDecisionEntity vote = new ApprovalDecisionEntity(idGenerator.id(), reviewer, actor, decision, now);
        entityManager.persist(vote);
        request.status = decision.status();
        reviewer.status = request.status.name();
        reviewer.step.status = reviewer.status;
        entityManager.persist(
                new ApprovalHistoryEntity(idGenerator.id(), request, 2, request.status.name(), actor, vote.oid, now));
        if (request.status == Status.APPROVED)
            entityManager.persist(new ApprovalExecutionEntity(idGenerator.id(), request, now));
    }

    @Override
    public void applied(String oid, String actor) {
        ApprovalEntity request = entityManager.find(ApprovalEntity.class, oid);
        ApprovalExecutionEntity execution = entityManager
                .createQuery("""
            select e from ApprovalExecutionEntity e where e.request=:request and e.attempt=1
            """, ApprovalExecutionEntity.class)
                .setParameter("request", request)
                .getSingleResult();
        long now = System.currentTimeMillis();
        execution.succeeded(now, request.target);
        entityManager.persist(
                new ApprovalHistoryEntity(idGenerator.id(), request, 3, "APPLIED", actor, execution.oid, now));
    }
}
