package com.nowone.notice;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeCenter.Level;
import com.nowone.cm.service.NoticeCenter.Message;
import com.nowone.cm.service.NoticeTemplates.*;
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
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class JpaNoticeCenterTest {
    private final JdbcDataSource source = new JdbcDataSource();
    private final List<Object> live = new CopyOnWriteArrayList<>();
    private NoticeJpaFixture fixture;
    private TransactionTemplate transaction;
    private final JdbcTemplate db = new JdbcTemplate(source);

    /** 테스트마다 별도의 스키마에 배포용 테이블을 생성한다. */
    @BeforeEach
    void setup() {
        source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        new ResourceDatabasePopulator(
                        new ClassPathResource("db/notice/notice.sql"), new ClassPathResource("db/notice/lock-rows.sql"))
                .execute(source);
        fixture = new NoticeJpaFixture(source);
        transaction = new TransactionTemplate(fixture.manager);
    }

    /** 시험별 영속성 컨텍스트를 종료해 다른 회사 시험에 객체가 재사용되지 않도록 한다. */
    @org.junit.jupiter.api.AfterEach
    void close() {
        if (fixture != null) fixture.close();
    }

    private NoticeCenter center(NoticeAudience audience) {
        return new DefaultNoticeCenter(fixture.repository, fixture.manager, audience, live::add, List.of());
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
                fixture.templates, center, audience, defaults, Optional.of((company, action) -> true));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "A", "A"))
                .run(() -> {
                    assertEquals(
                            Integer.valueOf(1),
                            transaction.execute(tx -> templates.save("A", ko, new Text("첫째", "{name}"))));
                    templates.test("A", ko, values, "u1");
                    assertEquals("첫째", center.inbox("A", "u1", 10).getFirst().title());
                    assertTrue(center.inbox("A", "u2", 10).isEmpty());
                    assertEquals(
                            Integer.valueOf(2),
                            transaction.execute(tx -> templates.save("A", ko, new Text("둘째", "{name}"))));
                    templates.send("A", ko, values, "event", Level.NORMAL, List.of("u2"));
                    assertEquals(Integer.valueOf(3), transaction.execute(tx -> templates.restore("A", ko, 1)));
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
                    DefaultNoticeTemplates denied =
                            new DefaultNoticeTemplates(fixture.templates, center, audience, defaults, Optional.empty());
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
            tx.flush(); // JPA 쓰기를 실제 DB에서 확인한 뒤 같은 업무 트랜잭션을 롤백한다.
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

    private NoticeCenter at(long time) {
        NoticeAudience audience = new NoticeAudience() {
            @Override
            public boolean eligible(String company, String user, String event) {
                return true;
            }

            @Override
            public Optional<String> supervisor(String company, String user, String event) {
                return Optional.of("boss");
            }
        };
        return new DefaultNoticeCenter(
                fixture.repository,
                fixture.manager,
                audience,
                live::add,
                List.of(),
                java.time.Clock.fixed(java.time.Instant.ofEpochMilli(time), java.time.ZoneOffset.UTC));
    }

    /** 읽음과 확인은 독립적이고 기한과 같은 시각까지 기한 내 확인이다. 중복 요청은 최초 시각과 신호를 보존한다. */
    @Test
    void receiptBoundary() {
        NoticeCenter center = at(10);
        center.enqueue(message("evt", Level.NORMAL, 0).requiringConfirmation(20L), List.of("u"));
        assertEquals(
                new NoticeCenter.Receipt(true, 20L, null, null, null),
                center.inbox("company", "u", 1).getFirst().receipt());
        NoticeCenter.Receipt opened = center.markRead("company", "u", "evt");
        assertEquals(new NoticeCenter.Receipt(true, 20L, 10L, null, null), opened);
        assertEquals(opened, at(11).markRead("company", "u", "evt"));
        assertEquals(0, center.reportOverdue("company", 20, 1));
        NoticeCenter.Receipt ack = at(20).confirm("company", "u", "evt");
        assertEquals(Boolean.TRUE, ack.onTime());
        assertEquals(ack, at(21).confirm("company", "u", "evt"));
        assertEquals(3, live.size());
        assertEquals(0, center.reportOverdue("company", 21, 1));
        assertEquals("DELIVERED", db.queryForObject("select state from now_notice_outbox", String.class));
        assertTrue(center.pending("company", "u", "", 1).isEmpty());
        center.enqueue(message("late", Level.NORMAL, 0).requiringConfirmation(20L), List.of("u"));
        assertEquals(Boolean.FALSE, at(21).confirm("company", "u", "late").onTime());
        assertEquals(0, center.reportOverdue("company", 22, 1));
    }

    /** 기한이 없는 알림, 미전달 건, 권한을 잃은 사용자와 타 회사는 보고·확인 대상에서 제외한다. */
    @Test
    void protectsReceipts() {
        NoticeCenter center = at(10);
        center.enqueue(message("plain", Level.NORMAL, 0), List.of("u"));
        center.enqueue(message("later", Level.NORMAL, 100).requiringConfirmation(20L), List.of("u"));
        center.enqueue(message("open", Level.NORMAL, 0).requiringConfirmation(null), List.of("u"));
        assertThrows(SecurityException.class, () -> center.confirm("company", "u", "plain"));
        assertThrows(SecurityException.class, () -> center.markRead("company", "u", "later"));
        assertThrows(SecurityException.class, () -> center.confirm("company", "u", "later"));
        assertEquals(0, center.reportOverdue("company", 30, 10));
        center.enqueue(message("private", Level.NORMAL, 0).requiringConfirmation(20L), List.of("u"));
        NoticeCenter revoked = center((company, user, event) -> false);
        assertTrue(revoked.pending("company", "u", "", 1).isEmpty());
        assertThrows(SecurityException.class, () -> revoked.confirm("company", "u", "private"));
        assertThrows(SecurityException.class, () -> revoked.markRead("company", "u", "private"));
        assertThrows(SecurityException.class, () -> center.confirm("company", "other", "private"));
        assertThrows(SecurityException.class, () -> center.markRead("other", "u", "private"));
        assertEquals(0, center((company, user, event) -> true).reportOverdue("company", 30, 1));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "other", "other"))
                .run(() -> {
                    assertThrows(SecurityException.class, () -> center.pending("company", "u", "", 1));
                    assertThrows(SecurityException.class, () -> center.confirm("company", "u", "private"));
                    assertThrows(SecurityException.class, () -> center.preference("company", "u", Level.NORMAL, false));
                });
        transaction.executeWithoutResult(tx -> {
            center.confirm("company", "u", "private");
            tx.setRollbackOnly();
        });
        assertEquals(3, live.size());
        assertTrue(center.preferences("company", "u").get(Level.NORMAL));
        assertEquals(
                0,
                db.queryForObject(
                        "select count(*) from now_notice_outbox where read_at is not null or ack_at is not null or escalated_at is not null",
                        Integer.class));
    }

    /** 최근 목록에서 밀려난 요청도 확인 대기 목록에서 누락 없이 이어 볼 수 있다. */
    @Test
    void pagesPending() {
        for (int i = 0; i < 52; i++)
            at(10 + i).enqueue(message("item" + (100 + i), Level.NORMAL, 0).requiringConfirmation(null), List.of("u"));
        NoticeCenter center = at(100);
        assertFalse(center.inbox("company", "u", 50).stream()
                .anyMatch(m -> m.eventId().equals("item100")));
        List<Message> first = center.pending("company", "u", "", 50);
        assertEquals(50, first.size());
        assertEquals("item100", first.getFirst().eventId());
        String after = first.getLast().eventId();
        assertNull(center.confirm("company", "u", after).onTime());
        assertEquals(
                List.of("item150", "item151"),
                center.pending("company", "u", after, 50).stream()
                        .map(Message::eventId)
                        .toList());
    }

    /** 읽기만 한 건을 두 작업자가 동시에 보고해도 한 건만 등록하며 이후의 확인도 보고 이력을 지우지 않는다. */
    @Test
    void competingReports() throws Exception {
        NoticeCenter center = at(10);
        center.enqueue(message("evt", Level.NORMAL, 0).requiringConfirmation(20L), List.of("u"));
        center.markRead("company", "u", "evt");
        assertEquals(0, center.reportOverdue("company", 20, 1));
        CyclicBarrier gate = new CyclicBarrier(2);
        try (java.util.concurrent.ExecutorService pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> run = () -> {
                gate.await(10, TimeUnit.SECONDS);
                return at(21).reportOverdue("company", 21, 1);
            };
            Future<Integer> first = pool.submit(run);
            Future<Integer> second = pool.submit(run);
            assertEquals(1, first.get(15, TimeUnit.SECONDS) + second.get(15, TimeUnit.SECONDS));
        }
        assertEquals(0, center.reportOverdue("company", 22, 1));
        assertEquals(new NoticeCenter.Receipt(true, 20L, 10L, 23L, 21L), at(23).confirm("company", "u", "evt"));
        List<Message> reports = center.inbox("company", "boss", 10);
        assertEquals(1, reports.size());
        assertFalse(reports.getFirst().receipt().ackRequired());
        assertFalse(reports.getFirst().body().contains("본문"));
    }

    /** 확인과 보고가 경합하면 먼저 잠근 쪽을 따르며 보고 시각과 실제 등록 건수는 항상 일치한다. */
    @Test
    void confirmDuringReport() throws Exception {
        NoticeCenter center = at(21);
        center.enqueue(message("evt", Level.NORMAL, 0).requiringConfirmation(20L), List.of("u"));
        CyclicBarrier gate = new CyclicBarrier(2);
        try (java.util.concurrent.ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> report = pool.submit(() -> {
                gate.await(10, TimeUnit.SECONDS);
                return center.reportOverdue("company", 21, 1);
            });
            Future<NoticeCenter.Receipt> ack = pool.submit(() -> {
                gate.await(10, TimeUnit.SECONDS);
                return center.confirm("company", "u", "evt");
            });
            NoticeCenter.Receipt saved = ack.get(15, TimeUnit.SECONDS);
            int count = report.get(15, TimeUnit.SECONDS);
            assertEquals(saved, center.inbox("company", "u", 1).getFirst().receipt());
            assertEquals(21L, saved.ackAt());
            assertEquals(count == 0 ? null : Long.valueOf(21), saved.escalatedAt());
            assertEquals(count, center.inbox("company", "boss", 10).size());
            assertEquals(0, center.reportOverdue("company", 22, 1));
        }
    }
}
