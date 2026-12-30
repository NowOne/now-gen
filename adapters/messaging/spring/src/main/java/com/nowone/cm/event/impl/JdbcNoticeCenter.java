package com.nowone.cm.event.impl;

import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeRule;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 업무 DB에 보관한 수신자별 요청을 알림함으로 원자적으로 전환한다. 브로커가 필요하지 않다. */
@Profile("notice-jdbc")
@Service
public class JdbcNoticeCenter implements NoticeCenter {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate required;
    private final TransactionTemplate independent;
    private final List<NoticeRule> rules;
    private final NoticeAudience noticeAudience;
    private final ApplicationEventPublisher applicationEventPublisher;
    private static final String KEY = "company_oid=? AND event_id=? AND recipient_oid=?";
    private static final String DUE = "state IN ('PENDING','RETRY') AND next_at<=?";
    private static final String MUTED = "company_oid=? AND recipient_oid=? AND importance=?";
    private static final System.Logger LOG = System.getLogger(JdbcNoticeCenter.class.getName());

    public JdbcNoticeCenter(
            DataSource dataSource,
            PlatformTransactionManager transactionManager,
            NoticeAudience noticeAudience,
            ApplicationEventPublisher applicationEventPublisher) {
        this(dataSource, transactionManager, noticeAudience, applicationEventPublisher, List.of());
    }

    @Autowired
    public JdbcNoticeCenter(
            DataSource dataSource,
            PlatformTransactionManager transactionManager,
            NoticeAudience noticeAudience,
            ApplicationEventPublisher applicationEventPublisher,
            List<NoticeRule> rules) {
        this.rules = List.copyOf(rules);
        jdbc = new JdbcTemplate(dataSource);
        required = new TransactionTemplate(transactionManager);
        independent = new TransactionTemplate(transactionManager);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.noticeAudience = noticeAudience;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    private static void checkOwner(String company, String recipient) {
        if (company == null
                || company.isBlank()
                || company.length() > 50
                || recipient == null
                || recipient.isBlank()
                || recipient.length() > 50) {
            throw new IllegalArgumentException("회사와 수신자를 확인하세요.");
        }
    }

    @Override
    public void enqueue(Message message, Collection<String> recipients) {
        LinkedHashSet<String> targets = new LinkedHashSet<>(recipients);
        if (targets.isEmpty()) throw new IllegalArgumentException("수신자가 필요합니다.");
        targets.forEach(user -> checkOwner(message.company(), user));
        required.executeWithoutResult(tx -> {
            for (String user : targets) {
                if (jdbc.queryForObject(
                                "SELECT COUNT(*) FROM now_notice_outbox WHERE " + KEY,
                                Integer.class,
                                message.company(),
                                message.eventId(),
                                user)
                        > 0) continue;
                jdbc.update(
                        """
                    INSERT INTO now_notice_outbox(company_oid,event_id,recipient_oid,importance,title,body,due_at,next_at,attempts,state)
                    VALUES(?,?,?,?,?,?,?,?,0,'PENDING')
                    """,
                        message.company(),
                        message.eventId(),
                        user,
                        message.level().name(),
                        message.title(),
                        message.body(),
                        message.dueAt(),
                        message.dueAt());
            }
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    long now = System.currentTimeMillis();
                    if (message.dueAt() <= now) {
                        for (String user : targets)
                            deliver(new Delivered(message.company(), user, message.eventId()), now);
                    }
                }
            });
        });
    }

    @Override
    public int deliverDue(String company, long now, int limit) {
        checkLimit(limit);
        List<Delivered> pending = jdbc.query(
                connection -> {
                    java.sql.PreparedStatement query = connection.prepareStatement(
                            "SELECT event_id,recipient_oid FROM now_notice_outbox WHERE company_oid=? AND " + DUE
                                    + " ORDER BY next_at,event_id,recipient_oid");
                    query.setString(1, company);
                    query.setLong(2, now);
                    query.setMaxRows(limit);
                    return query;
                },
                (row, index) -> new Delivered(company, row.getString("recipient_oid"), row.getString("event_id")));
        int count = 0;
        for (Delivered target : pending) if (deliver(target, now)) count++;
        return count;
    }

    /** 상태와 시도 번호를 같은 트랜잭션에서 복사한다. 본문과 예외 내용은 보관하지 않는다. */
    private void recordAttempt(Delivered target, long now) {
        jdbc.update(
                "INSERT INTO now_notice_attempt(company_oid,event_id,recipient_oid,attempt_no,attempted_at,state) "
                        + "SELECT company_oid,event_id,recipient_oid,attempts,?,state FROM now_notice_outbox WHERE "
                        + KEY,
                now,
                target.company(),
                target.eventId(),
                target.recipient());
    }

    private boolean deliver(Delivered target, long now) {
        String company = target.company();
        String user = target.recipient();
        String id = target.eventId();
        try {
            boolean delivered = Boolean.TRUE.equals(independent.execute(tx -> {
                List<String> levels = jdbc.query(
                        "SELECT importance FROM now_notice_outbox WHERE " + KEY + " AND " + DUE + " FOR UPDATE",
                        (row, index) -> row.getString(1),
                        company,
                        id,
                        user,
                        now);
                if (levels.isEmpty()) return false;
                String state;
                if (!noticeAudience.eligible(company, user, id)) state = "INELIGIBLE";
                else if (!requiredFor(company, user, id)) state = "OBSOLETE";
                else if (muted(company, user, Level.valueOf(levels.getFirst()))) state = "MUTED";
                else state = "DELIVERED";
                boolean visible = "DELIVERED".equals(state);
                int changed = jdbc.update(
                        "UPDATE now_notice_outbox SET state=?,attempts=attempts+1,delivered_at=? WHERE " + KEY + " AND "
                                + DUE,
                        state,
                        visible ? now : null,
                        company,
                        id,
                        user,
                        now);
                if (changed == 1) {
                    recordAttempt(target, now);
                }
                return changed == 1 && visible;
            }));
            if (delivered) {
                try {
                    applicationEventPublisher.publishEvent(target);
                } catch (RuntimeException failure) {
                    LOG.log(System.Logger.Level.WARNING, "실시간 알림 신호 실패. 전달한 항목은 알림함에 보존됩니다.", failure);
                }
            }
            return delivered;
        } catch (RuntimeException failed) {
            LOG.log(System.Logger.Level.WARNING, "알림 처리 실패. 대기 중인 항목을 재시도합니다.", failed);
            try {
                independent.executeWithoutResult(tx -> {
                    int changed = jdbc.update(
                            "UPDATE now_notice_outbox SET state=CASE WHEN attempts>=4 THEN 'FAILED' ELSE 'RETRY' END,attempts=attempts+1,next_at=? WHERE "
                                    + KEY + " AND " + DUE,
                            Math.min(now, Long.MAX_VALUE - 60000L) + 60000L,
                            company,
                            id,
                            user,
                            now);
                    if (changed == 1) {
                        recordAttempt(target, now);
                    }
                });
            } catch (RuntimeException unavailable) {
                LOG.log(System.Logger.Level.ERROR, "재시도 기록 실패. 미처리 항목을 유지합니다.", unavailable);
            }
            return false;
        }
    }

    private static void checkLimit(int limit) {
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("조회 건수는 1~500입니다.");
    }

    @Override
    public List<Message> inbox(String company, String recipient, int limit) {
        checkOwner(company, recipient);
        checkLimit(limit);
        List<Message> rows = jdbc.query(
                connection -> {
                    java.sql.PreparedStatement query = connection.prepareStatement("""
                SELECT event_id,importance,title,body,due_at FROM now_notice_outbox
                WHERE company_oid=? AND recipient_oid=? AND state='DELIVERED' ORDER BY delivered_at DESC,event_id
                """);
                    query.setString(1, company);
                    query.setString(2, recipient);
                    query.setMaxRows(limit);
                    return query;
                },
                (row, index) -> new Message(
                        company,
                        row.getString(1),
                        Level.valueOf(row.getString(2)),
                        row.getString(3),
                        row.getString(4),
                        row.getLong(5)));
        return rows.stream()
                .filter(row -> noticeAudience.eligible(company, recipient, row.eventId()))
                .filter(row -> requiredFor(company, recipient, row.eventId()))
                .toList();
    }

    private boolean requiredFor(String company, String recipient, String eventId) {
        return rules.stream().allMatch(rule -> rule.stillRequired(company, recipient, eventId));
    }

    private boolean muted(String company, String recipient, Level level) {
        return (level == Level.NORMAL || level == Level.OPTIONAL)
                && jdbc.queryForObject(
                                "SELECT COUNT(*) FROM now_notice_muted WHERE " + MUTED,
                                Integer.class,
                                company,
                                recipient,
                                level.name())
                        > 0;
    }

    @Override
    public Map<Level, Boolean> preferences(String company, String recipient) {
        checkOwner(company, recipient);
        Map<Level, Boolean> values = new EnumMap<>(Level.class);
        for (Level level : Level.values()) values.put(level, !muted(company, recipient, level));
        return Map.copyOf(values);
    }

    @Override
    public void preference(String company, String recipient, Level level, boolean enabled) {
        checkOwner(company, recipient);
        Objects.requireNonNull(level);
        if (!enabled && (level == Level.CRITICAL || level == Level.REQUIRED)) {
            throw new IllegalArgumentException("필수 알림은 해제할 수 없습니다.");
        }
        required.executeWithoutResult(tx -> {
            if (enabled) jdbc.update("DELETE FROM now_notice_muted WHERE " + MUTED, company, recipient, level.name());
            else if (!muted(company, recipient, level))
                jdbc.update(
                        "INSERT INTO now_notice_muted(company_oid,recipient_oid,importance) VALUES(?,?,?)",
                        company,
                        recipient,
                        level.name());
        });
    }
}
