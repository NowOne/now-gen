package com.nowone.notice.jdbc;

import com.nowone.cm.service.NoticeCenter.*;
import com.nowone.notice.persistence.NoticeRepository;
import java.sql.Savepoint;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcNoticeRepository implements NoticeRepository {
    private static final String KEY = "company_oid=? AND event_id=? AND recipient_oid=?";
    private static final String DUE = "state IN ('PENDING','RETRY') AND next_at<=?";
    private static final String MUTED = "company_oid=? AND recipient_oid=? AND importance=?";
    private final JdbcTemplate jdbcTemplate;

    public JdbcNoticeRepository(DataSource dataSource) {
        jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public void enqueue(Message message, String recipient) {
        insertOnce(
                """
            INSERT INTO now_notice_outbox(company_oid,event_id,recipient_oid,importance,title,body,due_at,next_at,attempts,state)
            VALUES(?,?,?,?,?,?,?,?,0,'PENDING')
            """,
                message.company(),
                message.eventId(),
                recipient,
                message.level().name(),
                message.title(),
                message.body(),
                message.dueAt(),
                message.dueAt());
    }

    // 동시 등록은 기본키로 판정한다. 중복 오류가 업무 전체를 중단시키지 않도록 이 INSERT만 되돌린다.
    private void insertOnce(String sql, Object... args) {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            Savepoint before = connection.setSavepoint();
            try {
                jdbcTemplate.update(sql, args);
            } catch (DuplicateKeyException duplicate) {
                connection.rollback(before);
            } finally {
                connection.releaseSavepoint(before);
            }
            return null;
        });
    }

    @Override
    public List<Delivered> due(String company, long now, int limit) {
        return jdbcTemplate.query(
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
    }

    @Override
    public Optional<Pending> lockDue(Delivered target, long now) {
        return jdbcTemplate
                .query(
                        "SELECT importance,attempts FROM now_notice_outbox WHERE " + KEY + " AND " + DUE
                                + " FOR UPDATE",
                        (row, index) -> new Pending(Level.valueOf(row.getString(1)), row.getInt(2)),
                        target.company(),
                        target.eventId(),
                        target.recipient(),
                        now)
                .stream()
                .findFirst();
    }

    @Override
    public void record(Delivered target, long now, State state, long nextAt) {
        int changed = jdbcTemplate.update(
                "UPDATE now_notice_outbox SET state=?,attempts=attempts+1,delivered_at=?,next_at=? WHERE " + KEY
                        + " AND " + DUE,
                state.name(),
                state == State.DELIVERED ? now : null,
                nextAt,
                target.company(),
                target.eventId(),
                target.recipient(),
                now);
        if (changed != 1) throw new IllegalStateException("알림 처리 대상이 변경되었습니다.");
        jdbcTemplate.update(
                "INSERT INTO now_notice_attempt(company_oid,event_id,recipient_oid,attempt_no,attempted_at,state) "
                        + "SELECT company_oid,event_id,recipient_oid,attempts,?,state FROM now_notice_outbox WHERE "
                        + KEY,
                now,
                target.company(),
                target.eventId(),
                target.recipient());
    }

    @Override
    public List<Message> inbox(String company, String recipient, int limit) {
        return jdbcTemplate.query(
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
    }

    @Override
    public boolean muted(String company, String recipient, Level level) {
        return jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM now_notice_muted WHERE " + MUTED,
                        Integer.class,
                        company,
                        recipient,
                        level.name())
                > 0;
    }

    @Override
    public void setMuted(String company, String recipient, Level level, boolean muted) {
        if (muted)
            insertOnce(
                    "INSERT INTO now_notice_muted(company_oid,recipient_oid,importance) VALUES(?,?,?)",
                    company,
                    recipient,
                    level.name());
        else jdbcTemplate.update("DELETE FROM now_notice_muted WHERE " + MUTED, company, recipient, level.name());
    }
}
