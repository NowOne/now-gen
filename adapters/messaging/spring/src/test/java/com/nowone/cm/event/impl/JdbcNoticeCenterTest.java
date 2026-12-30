package com.nowone.cm.event.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeCenter.Level;
import com.nowone.cm.service.NoticeCenter.Message;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class JdbcNoticeCenterTest {
    private final JdbcDataSource source = new JdbcDataSource();
    private final List<Object> live = new ArrayList<>();
    private final DataSourceTransactionManager manager = new DataSourceTransactionManager(source);
    private final TransactionTemplate transaction = new TransactionTemplate(manager);
    private final JdbcTemplate db = new JdbcTemplate(source);

    /** 테스트마다 별도의 스키마에 배포용 테이블을 생성한다. */
    @BeforeEach
    void setup() {
        source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        new ResourceDatabasePopulator(new ClassPathResource("db/notice/notice.sql")).execute(source);
    }

    private NoticeCenter center(NoticeAudience audience) {
        return new JdbcNoticeCenter(source, manager, audience, live::add);
    }

    private Message message(String id, Level level, long due) {
        return new Message("company", id, level, "제목", "본문", due);
    }

    /** 실제 업무 트랜잭션을 롤백하면 알림과 실시간 이벤트가 전혀 남지 않는다. */
    @Test
    void rollbackDoesNotDeliver() {
        NoticeCenter center = center((company, user, event) -> true);
        transaction.executeWithoutResult(tx -> {
            center.enqueue(message("event", Level.NORMAL, 0), List.of("u1"));
            assertEquals(1, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
            assertTrue(live.isEmpty());
            tx.setRollbackOnly();
        });
        assertEquals(0, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
        assertEquals(0, center.deliverDue("company", 1000, 10));
        assertTrue(live.isEmpty());
    }

    /** 재접속 시 예약 직전에는 미전달이며 도달 후 인박스와 실시간 통지는 수신자마다 한 번만 생성된다. */
    @Test
    void restartAndDuplicateDeliveryAreIsolated() {
        NoticeCenter first = center((company, user, event) -> !user.equals("lost"));
        Message scheduled = message("event", Level.REQUIRED, Long.MAX_VALUE - 1);
        first.enqueue(scheduled, List.of("u1", "u1", "lost", "u2"));
        NoticeCenter restarted = center((company, user, event) -> !user.equals("lost"));
        assertEquals(0, restarted.deliverDue("company", Long.MAX_VALUE - 2, 10));
        assertEquals(2, restarted.deliverDue("company", Long.MAX_VALUE - 1, 10));
        restarted.enqueue(scheduled, List.of("u1", "u2"));
        assertEquals(0, restarted.deliverDue("company", Long.MAX_VALUE - 1, 10));
        assertEquals(2, live.size());
        assertEquals(1, restarted.inbox("company", "u1", 10).size());
        assertEquals(1, restarted.inbox("company", "u2", 10).size());
        assertTrue(restarted.inbox("company", "lost", 10).isEmpty());
        assertTrue(restarted.inbox("other", "u1", 10).isEmpty());
    }

    /** 일반·선택 알림은 수신 거부를 적용하고 필수 알림은 사용자가 끌 수 없다. */
    @Test
    void mandatoryLevelsCannotBeDisabled() {
        NoticeCenter center = center((company, user, event) -> true);
        for (Level level : Level.values()) {
            if (level == Level.CRITICAL || level == Level.REQUIRED) {
                assertThrows(IllegalArgumentException.class, () -> center.preference("company", "u1", level, false));
            } else {
                center.preference("company", "u1", level, false);
            }
            center.enqueue(message(level.name(), level, 0), List.of("u1"));
        }
        assertEquals(2, live.size());
        assertEquals(2, center.inbox("company", "u1", 10).size());
        assertFalse(center.preferences("company", "u1").get(Level.NORMAL));
        assertFalse(center.preferences("company", "u1").get(Level.OPTIONAL));
        assertTrue(center.preferences("company", "u2").get(Level.NORMAL));
        assertTrue(center.preferences("other", "u1").get(Level.NORMAL));
        center.preference("company", "u1", Level.NORMAL, true);
        assertTrue(center.preferences("company", "u1").get(Level.NORMAL));
    }

    /** 권한 서비스의 일시 장애 후 재시도에서 수신 자격이 사라지면 발송하지 않고 생략 사유를 남긴다. */
    @Test
    void retryRechecksAuthorityAndRecordsReason() {
        AtomicInteger checks = new AtomicInteger();
        NoticeCenter center = center((company, user, event) -> {
            if (checks.incrementAndGet() == 1) throw new IllegalStateException("unavailable");
            return false;
        });
        center.enqueue(message("evt", Level.CRITICAL, 0), List.of("u1"));
        assertEquals("RETRY", db.queryForObject("select state from now_notice_outbox", String.class));
        center.deliverDue("company", System.currentTimeMillis() + 120000, 10);
        assertEquals("INELIGIBLE", db.queryForObject("select state from now_notice_outbox", String.class));
        assertEquals(2, checks.get());
        assertEquals(
                List.of("RETRY", "INELIGIBLE"),
                db.queryForList(
                        "select state from now_notice_attempt where company_oid='company' and event_id='evt' and recipient_oid='u1' order by attempt_no",
                        String.class));
        assertTrue(live.isEmpty());
    }
}
