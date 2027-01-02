package com.nowone.notice.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.NoticeCenter.*;
import com.nowone.notice.persistence.NoticeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;

public class JpaNoticeRepository implements NoticeRepository {
    private static final String OWN = "n.company=:company and n.recipient=:recipient";
    private static final String DELIVERED = " from NoticeOutboxEntity n where " + OWN + " and n.state='DELIVERED'";
    private static final String DUE = "n.state in ('PENDING','RETRY') and n.nextAt<=:now";
    private static final String WAITING = " and n.ackRequired=true and n.ackAt is null";
    private final EntityManager entityManager;
    private final IdGenerator idGenerator;

    public JpaNoticeRepository(EntityManager entityManager, IdGenerator idGenerator) {
        this.entityManager = entityManager;
        this.idGenerator = idGenerator;
    }

    @Override
    public void enqueue(Message message, String recipient) {
        lockRegistration(message.company(), message.eventId());
        if (row(new Delivered(message.company(), recipient, message.eventId())).getSingleResultOrNull() != null) return;
        NoticeOutboxEntity n = new NoticeOutboxEntity();
        n.oid = idGenerator.id();
        n.company = message.company();
        n.eventId = message.eventId();
        n.recipient = recipient;
        n.importance = message.level().name();
        n.title = message.title();
        n.body = message.body();
        n.nextAt = n.dueAt = message.dueAt();
        n.state = "PENDING";
        n.ackRequired = message.receipt().ackRequired();
        n.ackDueAt = message.receipt().ackDueAt();
        entityManager.persist(n);
    }

    private void lockRegistration(String company, String key) {
        String slot = Integer.toString(Math.floorMod(java.util.Objects.hash(company, key), 64));
        if (entityManager.find(NoticeLockEntity.class, slot, LockModeType.PESSIMISTIC_WRITE) == null)
            throw new IllegalStateException("알림 잠금 초기 자료를 설치하세요.");
    }

    private TypedQuery<NoticeOutboxEntity> query(String clause) {
        return entityManager.createQuery("select n " + clause, NoticeOutboxEntity.class);
    }

    private TypedQuery<NoticeOutboxEntity> row(Delivered target) {
        return query("from NoticeOutboxEntity n where " + OWN + " and n.eventId=:event")
                .setParameter("company", target.company())
                .setParameter("recipient", target.recipient())
                .setParameter("event", target.eventId());
    }

    private static Delivered key(NoticeOutboxEntity n) {
        return new Delivered(n.company, n.recipient, n.eventId);
    }

    private static Receipt receipt(NoticeOutboxEntity n) {
        return new Receipt(n.ackRequired, n.ackDueAt, n.readAt, n.ackAt, n.escalatedAt);
    }

    private static Message message(NoticeOutboxEntity n) {
        return new Message(n.company, n.eventId, Level.valueOf(n.importance), n.title, n.body, n.dueAt, receipt(n));
    }

    @Override
    public List<Delivered> due(String company, long now, int limit) {
        return query("from NoticeOutboxEntity n where n.company=:company and " + DUE
                        + " order by n.nextAt,n.eventId,n.recipient")
                .setParameter("company", company)
                .setParameter("now", now)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(JpaNoticeRepository::key)
                .toList();
    }

    private Optional<NoticeOutboxEntity> lock(Delivered target) {
        NoticeOutboxEntity n =
                row(target).setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResultOrNull();
        if (n != null) entityManager.refresh(n, LockModeType.PESSIMISTIC_WRITE);
        return Optional.ofNullable(n);
    }

    @Override
    public Optional<Pending> lockDue(Delivered target, long now) {
        return lock(target)
                .filter(n -> ("PENDING".equals(n.state) || "RETRY".equals(n.state)) && n.nextAt <= now)
                .map(n -> new Pending(Level.valueOf(n.importance), n.attempts));
    }

    @Override
    public void record(Delivered target, long now, State state, long nextAt) {
        NoticeOutboxEntity n = row(target).getSingleResult();
        n.state = state.name();
        n.nextAt = nextAt;
        n.deliveredAt = state == State.DELIVERED ? now : null;
        NoticeAttemptEntity attempt = new NoticeAttemptEntity();
        attempt.oid = idGenerator.id();
        attempt.notice = n;
        attempt.attemptNo = ++n.attempts;
        attempt.attemptedAt = now;
        attempt.state = n.state;
        entityManager.persist(attempt);
    }

    @Override
    public List<Message> inbox(String company, String recipient, int limit) {
        return query(DELIVERED + " order by n.deliveredAt desc,n.eventId")
                .setParameter("company", company)
                .setParameter("recipient", recipient)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(JpaNoticeRepository::message)
                .toList();
    }

    @Override
    public List<Message> pending(String company, String recipient, String after, int limit) {
        String cursor = after.isEmpty() ? "" : " and n.eventId>:after";
        TypedQuery<NoticeOutboxEntity> page = query(DELIVERED + WAITING + cursor + " order by n.eventId");
        if (!after.isEmpty()) page.setParameter("after", after);
        return page
                .setParameter("company", company)
                .setParameter("recipient", recipient)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(JpaNoticeRepository::message)
                .toList();
    }

    @Override
    public List<Candidate> overdue(String company, long now, String after, int limit) {
        String cursor = after.isEmpty() ? "" : " and n.oid>:after";
        TypedQuery<NoticeOutboxEntity> page =
                query("from NoticeOutboxEntity n where n.company=:company and n.state='DELIVERED'" + WAITING
                        + " and n.escalatedAt is null and n.ackDueAt<:now" + cursor + " order by n.oid");
        if (!after.isEmpty()) page.setParameter("after", after);
        return page
                .setParameter("company", company)
                .setParameter("now", now)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(n -> new Candidate(n.oid, key(n)))
                .toList();
    }

    @Override
    public Optional<Receipt> lockReceipt(Delivered target) {
        return lock(target).filter(n -> "DELIVERED".equals(n.state)).map(JpaNoticeRepository::receipt);
    }

    @Override
    public void saveReceipt(Delivered target, Receipt receipt) {
        NoticeOutboxEntity n = row(target).getSingleResult();
        n.readAt = receipt.readAt();
        n.ackAt = receipt.ackAt();
        n.escalatedAt = receipt.escalatedAt();
    }

    @Override
    public boolean muted(String company, String recipient, Level level) {
        return !entityManager
                .createQuery(
                        "select n.oid from NoticeMutedEntity n where " + OWN + " and n.importance=:level", String.class)
                .setParameter("company", company)
                .setParameter("recipient", recipient)
                .setParameter("level", level.name())
                .getResultList()
                .isEmpty();
    }

    @Override
    public void setMuted(String company, String recipient, Level level, boolean muted) {
        lockRegistration(company, recipient);
        if (muted) {
            if (muted(company, recipient, level)) return;
            NoticeMutedEntity n = new NoticeMutedEntity();
            n.oid = idGenerator.id();
            n.company = company;
            n.recipient = recipient;
            n.importance = level.name();
            entityManager.persist(n);
        } else {
            entityManager
                    .createQuery("delete from NoticeMutedEntity n where " + OWN + " and n.importance=:level")
                    .setParameter("company", company)
                    .setParameter("recipient", recipient)
                    .setParameter("level", level.name())
                    .executeUpdate();
        }
    }
}
