package com.nowone.notice;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeCenter.Level;
import com.nowone.cm.service.NoticeCenter.Message;
import com.nowone.cm.service.NoticeTemplates.*;
import com.nowone.notice.jdbc.JdbcNoticeRepository;
import com.nowone.notice.jdbc.JdbcNoticeTemplateRepository;
import com.nowone.notice.service.DefaultNoticeCenter;
import com.nowone.notice.service.DefaultNoticeTemplates;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
    private final List<Object> live = new CopyOnWriteArrayList<>();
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
        return new DefaultNoticeCenter(new JdbcNoticeRepository(source), manager, audience, live::add, List.of());
    }

    private Message message(String id, Level level, long due) {
        return new Message("company", id, level, "제목", "본문", due);
    }

    /** 같은 이벤트를 두 회사와 세 언어·채널 조합에 보내 우선순위, 단일 시험 수신자와 복원 이후 발송을 확인한다. */
    @Test
    void templateVersions() {
        NoticeAudience audience = (company, user, event) -> !"foreign".equals(user);
        NoticeCenter center = center(audience);
        Key ko = new Key("order", "ko", "inbox");
        Key en = new Key("order", "en", "inbox");
        Key mobile = new Key("order", "ko", "mobile");
        List<Defaults> defaults = List.of(
                new Defaults(ko, new Text("기본", "{name}"), false),
                new Defaults(ko, new Text("솔루션", "{name}"), true),
                new Defaults(en, new Text("Order", "{name}"), false),
                new Defaults(mobile, new Text("모바일", "{name}"), false));
        Map<String, String> values = Map.of("name", "$1");
        DefaultNoticeTemplates templates = new DefaultNoticeTemplates(
                new JdbcNoticeTemplateRepository(source),
                center,
                audience,
                defaults,
                Optional.of((company, action) -> true));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "A", "A"))
                .run(() -> {
                    assertEquals(1, templates.save("A", ko, new Text("첫째", "{name}")));
                    templates.test("A", ko, values, "u1");
                    assertEquals("첫째", center.inbox("A", "u1", 10).getFirst().title());
                    assertTrue(center.inbox("A", "u2", 10).isEmpty());
                    assertEquals(2, templates.save("A", ko, new Text("둘째", "{name}")));
                    templates.send("A", ko, values, "event", Level.NORMAL, List.of("u2"));
                    assertEquals(3, templates.restore("A", ko, 1));
                    templates.send("A", ko, values, "next", Level.NORMAL, List.of("u2"));
                    templates.send("A", en, values, "event", Level.NORMAL, List.of("u2"));
                    templates.send("A", mobile, values, "event", Level.NORMAL, List.of("u2"));
                    List<Message> messages = center.inbox("A", "u2", 10);
                    assertEquals(
                            List.of("Order", "둘째", "모바일", "첫째"),
                            messages.stream().map(Message::title).sorted().toList());
                    assertTrue(messages.stream().allMatch(m -> "$1".equals(m.body())));
                    assertThrows(SecurityException.class, () -> templates.restore("B", ko, 1));
                    assertThrows(SecurityException.class, () -> templates.test("A", ko, values, "foreign"));
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> templates.save("A", ko, new Text("bad", "{unknown}")));
                    assertThrows(IllegalArgumentException.class, () -> templates.test("A", ko, Map.of(), "u2"));
                    DefaultNoticeTemplates denied = new DefaultNoticeTemplates(
                            new JdbcNoticeTemplateRepository(source), center, audience, defaults, Optional.empty());
                    assertThrows(SecurityException.class, () -> denied.save("A", ko, new Text("금지", "{name}")));
                    assertThrows(SecurityException.class, () -> denied.test("A", ko, values, "u1"));
                    assertEquals(3, db.queryForObject("select count(*) from now_notice_template", Integer.class));
                    assertEquals(5, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
                });
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "B", "B"))
                .run(() -> {
                    templates.send("B", ko, values, "event", Level.NORMAL, List.of("u2"));
                    assertEquals("솔루션", center.inbox("B", "u2", 10).getFirst().title());
                    assertThrows(IllegalArgumentException.class, () -> templates.restore("B", ko, 1));
                });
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

    /** 반대 순서의 수신자 목록을 동시에 등록해도 업무 두 건은 모두 커밋하고 알림은 수신자마다 한 번만 전달한다. */
    @Test
    void concurrentRegistrationPreservesBothTransactions() throws Exception {
        db.execute("create table business_item(id integer primary key)");
        NoticeCenter center = center((company, user, event) -> true);
        Message shared = message("duplicate", Level.NORMAL, 0);
        CyclicBarrier gate = new CyclicBarrier(2);
        try (java.util.concurrent.ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<?>> writes = new java.util.ArrayList<>();
            for (int id : List.of(1, 2)) {
                writes.add(pool.submit(() -> transaction.executeWithoutResult(tx -> {
                    db.update("insert into business_item values (?)", id);
                    try {
                        gate.await(10, TimeUnit.SECONDS);
                    } catch (Exception failure) {
                        throw new AssertionError(failure);
                    }
                    center.enqueue(shared, id == 1 ? List.of("u1", "u2") : List.of("u2", "u1"));
                })));
            }
            for (Future<?> write : writes) write.get(15, TimeUnit.SECONDS);
        }
        assertEquals(2, db.queryForObject("select count(*) from business_item", Integer.class));
        assertEquals(2, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
        assertEquals(2, db.queryForObject("select count(*) from now_notice_attempt", Integer.class));
        assertEquals(2, live.size());
        assertEquals(1, center.inbox("company", "u1", 10).size());
        assertEquals(1, center.inbox("company", "u2", 10).size());
    }

    /** 반복 장애 시 매번 60초 경계를 지키고 다섯 번째 실패부터는 다시 실행하지 않는다. */
    @Test
    void retryLimitAndBoundary() {
        NoticeCenter center = center((company, user, event) -> {
            throw new IllegalStateException("장애");
        });
        long due = 4102444800000L;
        center.enqueue(message("retry", Level.REQUIRED, due), List.of("u1"));
        for (int i = 1; i <= 5; i++) {
            center.deliverDue("company", due - 1, 10);
            assertEquals(i - 1, db.queryForObject("select attempts from now_notice_outbox", Integer.class));
            center.deliverDue("company", due, 10);
            assertEquals(i, db.queryForObject("select attempts from now_notice_outbox", Integer.class));
            due += 60000;
        }
        center.deliverDue("company", due, 10);
        assertEquals("FAILED", db.queryForObject("select state from now_notice_outbox", String.class));
        assertEquals(5, db.queryForObject("select count(*) from now_notice_attempt", Integer.class));
        assertTrue(live.isEmpty());
    }

    /** 같은 예약 건을 두 서버가 동시에 처리해도 한 번만 전달하며 다른 회사의 같은 키는 남겨 둔다. */
    @Test
    void competingWorkersDeliverOnlyOnce() throws Exception {
        long due = 4102444800000L;
        NoticeCenter first = center((company, user, event) -> true);
        NoticeCenter second = center((company, user, event) -> true);
        first.enqueue(message("scheduled", Level.NORMAL, due), List.of("user"));
        first.enqueue(new Message("other", "scheduled", Level.NORMAL, "별도", "본문", due), List.of("user"));
        CyclicBarrier gate = new CyclicBarrier(2);
        try (java.util.concurrent.ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> counts = new java.util.ArrayList<>();
            for (NoticeCenter worker : List.of(first, second)) {
                counts.add(pool.submit(() -> {
                    gate.await(10, TimeUnit.SECONDS);
                    return worker.deliverDue("company", due, 10);
                }));
            }
            assertEquals(
                    1,
                    counts.getFirst().get(15, TimeUnit.SECONDS)
                            + counts.getLast().get(15, TimeUnit.SECONDS));
        }
        assertEquals(List.of(new NoticeCenter.Delivered("company", "user", "scheduled")), live);
        assertEquals(1, db.queryForObject("select count(*) from now_notice_attempt", Integer.class));
        assertEquals(
                "PENDING",
                db.queryForObject("select state from now_notice_outbox where company_oid='other'", String.class));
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
