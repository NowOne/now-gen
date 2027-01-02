package com.nowone.approval.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.approval.inter.*;
import com.nowone.approval.inter.ApprovalAdministration.*;
import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.approval.persistence.ApprovalRepository.Work;
import com.nowone.approval.persistence.jpa.*;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver;
import com.nowone.cm.tenant.SchemaMultiTenantConnectionProvider;
import com.nowone.notice.persistence.jpa.*;
import com.nowone.notice.service.DefaultNoticeCenter;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

class ApprovalIntegrationTest {
    @EnableTransactionManagement
    static class Transactions {}

    private AnnotationConfigApplicationContext context;
    private EntityManagerFactory factory;
    private ApprovalService service;
    private final ScopedValue<String> user = ScopedValue.newInstance();
    private final Document second = new Document() {
        @Override
        public String name() {
            return "SECOND";
        }
    };
    private final Document doc = new Document();
    private ApprovalJobs jobs;
    private NoticeCenter center;
    private java.sql.Connection keeper;

    static class Time extends Clock {
        long now = 10000L;

        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        public Instant instant() {
            return Instant.ofEpochMilli(now);
        }
    }

    final Time time = new Time();

    static class Document implements Action<String> {
        boolean managed, forbidden;

        public ApprovalPlan defaults(String company) {
            if (managed && forbidden) throw new AssertionError("권한 검사 전에 설정을 읽었습니다.");
            return managed ? plan : null;
        }

        final AtomicInteger applied = new AtomicInteger();
        ApprovalPlan plan = ApprovalPlan.single("bob");
        final Map<String, Set<String>> members = new HashMap<>();
        final Set<String> denied = new HashSet<>();
        final List<Signal> signals = new ArrayList<>();
        final List<Job> started = new ArrayList<>();
        final AtomicInteger reversals = new AtomicInteger();
        final Map<String, String> proposals = new ConcurrentHashMap<>();
        boolean fail, callback, stale, restricted, conditional = true, requestAllowed = true, noticeFailure;
        Long ackDueAt;

        @Override
        public Long noticeAckDueAt(String company, Reference request, int step) {
            return ackDueAt;
        }

        public ApprovalPlan plan(String company, Reference r) {
            return plan;
        }

        public boolean current(String company, Reference r) {
            return !stale;
        }

        public boolean required(String company, Reference r, Requirement requirement) {
            return conditional;
        }

        public boolean mayRequest(String company, Reference r) {
            return requestAllowed;
        }

        public boolean readable(CmUserInfo actor, Reference r) {
            return !restricted;
        }

        public Set<String> resolve(String company, Reference r, Candidate source) {
            return source.kind() == Kind.USER ? Set.of(source.key()) : members.getOrDefault(source.key(), Set.of());
        }

        public String evidence(Reference r, Evidence level) {
            return level.name() + "-proof";
        }

        public Preview preview(CmUserInfo actor, Reference r) {
            return new Preview("문서", "승인 전 내용", "/document/" + r.oid());
        }

        public boolean satisfied(Reference r, int step, Status result, Ballot ballot) {
            return result == Status.REJECTED
                    ? ballot.rejections().contains("carol")
                    : ballot.approvals().contains("bob");
        }

        public void notify(String company, Signal signal) {
            if (noticeFailure) throw new IllegalStateException();
            signals.add(signal);
        }

        public void compensate(String company, Reference r, String key) {
            reversals.incrementAndGet();
        }

        public String execute(String company, Job job) {
            started.add(job);
            if (callback) return null;
            return Action.super.execute(company, job);
        }

        public String name() {
            return "DOCUMENT";
        }

        public void checkScope(String company, String schema) {
            if (forbidden
                    || !("A".equals(company) && "PUBLIC".equals(schema) || "B".equals(company) && "B".equals(schema)))
                throw new SecurityException();
        }

        public Subject prepare(CmUserInfo actor, String oid, String input) {
            proposals.put(oid, input);
            return new Subject(input, "v1", "bob");
        }

        public boolean matches(String oid, String input) {
            return input.equals(proposals.get(oid));
        }

        public boolean canReview(String company, String reviewer) {
            return !denied.contains(reviewer);
        }

        Runnable write = () -> {};

        public void apply(String company, String requester, String oid, Subject subject) {
            write.run();
            if (fail) throw new IllegalStateException("비공개 내용");
            applied.incrementAndGet();
        }
    }

    /** 업무 모듈을 설치하지 않고 실제 JPA 저장소와 트랜잭션 프록시만 조립한다. */
    @BeforeEach
    void open(TestInfo info) throws Exception {
        DriverManagerDataSource ds =
                new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";LOCK_TIMEOUT=10000", "sa", "");
        keeper = ds.getConnection();
        Configuration cfg = new Configuration();
        cfg.getProperties()
                .put(AvailableSettings.MULTI_TENANT_CONNECTION_PROVIDER, new SchemaMultiTenantConnectionProvider(ds));
        cfg.getProperties()
                .put(
                        AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
                        new SchemaCurrentTenantIdentifierResolver("PUBLIC", Map.of()));
        if (info.getTags().contains("notice"))
            cfg.addAnnotatedClass(NoticeOutboxEntity.class)
                    .addAnnotatedClass(NoticeAttemptEntity.class)
                    .addAnnotatedClass(NoticeMutedEntity.class)
                    .addAnnotatedClass(NoticeTemplateEntity.class)
                    .addAnnotatedClass(NoticeLockEntity.class);
        factory = cfg.setProperty("hibernate.generate_statistics", "true")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(ApprovalRuleEntity.class)
                .addAnnotatedClass(ApprovalEntity.class)
                .addAnnotatedClass(ApprovalStepEntity.class)
                .addAnnotatedClass(ApprovalReviewerEntity.class)
                .addAnnotatedClass(ApprovalDecisionEntity.class)
                .addAnnotatedClass(ApprovalHistoryEntity.class)
                .addAnnotatedClass(ApprovalExecutionEntity.class)
                .buildSessionFactory();
        context = new AnnotationConfigApplicationContext();
        context.register(Transactions.class, JpaApprovalRepository.class, DefaultApprovalService.class);
        context.registerBean(EntityManager.class, () -> SharedEntityManagerCreator.createSharedEntityManager(factory));
        JpaTransactionManager manager = new JpaTransactionManager(factory);
        if (info.getTags().contains("notice")) {
            manager.setJpaDialect(new HibernateJpaDialect());
            manager.setDataSource(ds);
            new ResourceDatabasePopulator(new ClassPathResource("db/notice/lock-rows.sql")).execute(ds);
            center = new DefaultNoticeCenter(
                    new JpaNoticeRepository(
                            SharedEntityManagerCreator.createSharedEntityManager(factory), new DefaultIdGenerator()),
                    manager,
                    (company, recipient, event) -> true,
                    context,
                    List.of());
            context.registerBean(NoticeCenter.class, () -> center);
        }
        context.registerBean(JpaTransactionManager.class, () -> manager);
        context.registerBean(IdGenerator.class, () -> () -> UUID.randomUUID().toString());
        context.registerBean(
                "securityLoggedInfoService",
                LoggedInfoService.class,
                () -> () -> CmUserInfo.builder()
                        .oid(user.get())
                        .compOid(CmScopedHelper.ctx().getCompOid())
                        .build());
        context.registerBean(Clock.class, () -> time);
        context.registerBean(
                com.nowone.cm.service.CmAccessChecker.class,
                () -> (id, path) -> id.equals("admin") && path.equals("/adm/approval-settings"));
        context.registerBean("second", Document.class, () -> second);
        context.registerBean(Document.class, () -> doc);
        context.refresh();
        jobs = context.getBean(ApprovalJobs.class);
        service = context.getBean(ApprovalService.class);
    }
    /** 테스트마다 고립된 DB를 폐쇄해 이전 결정이 다음 시험에 섞이지 않게 한다. */
    @AfterEach
    void close() throws Exception {
        context.close();
        factory.close();
        keeper.close();
    }

    private ScopedValue.Carrier as(String oid) {
        return ScopedValue.where(user, oid)
                .where(CmScopedHelper.CTX, new CmRequestContext("test", null, "A", "PUBLIC"));
    }

    private Receipt submit(String key) throws Exception {
        return as("author").call(() -> service.request(doc, key, "doc"));
    }

    private Receipt vote(String user, Receipt r, boolean yes) throws Exception {
        return as(user).call(() -> service.decide(
                doc,
                r.oid(),
                new Decision(
                        r.version(),
                        yes ? Status.APPROVED : Status.REJECTED,
                        yes ? null : "반려",
                        "vote" + r.version())));
    }

    private Detail detail(Receipt r) throws Exception {
        return as("author").call(() -> service.detail(doc, r.oid()));
    }

    private int tick() throws Exception {
        return as("system").call(() -> jobs.run(10));
    }

    private Step step(Quorum quorum, int count, Rejection rejection, int threshold) {
        return new Step(
                List.of(Candidate.user("bob"), Candidate.user("carol"), Candidate.user("dan")),
                quorum,
                count,
                rejection,
                threshold,
                Set.of("carol"),
                0,
                null,
                null);
    }

    private ApprovalPlan plan(Mode mode, Step... steps) {
        return new ApprovalPlan(
                "1",
                Requirement.REQUIRED,
                Set.of(),
                Requirement.REQUIRED,
                List.of(steps),
                mode,
                mode == Mode.SCHEDULED ? time.now + 100 : 0,
                Evidence.REFERENCE,
                "",
                true);
    }

    private Receipt approve(Mode mode) throws Exception {
        doc.plan = plan(mode, Step.one("bob"));
        return vote("bob", submit("key"), true);
    }

    private Execution execute(Receipt r) throws Exception {
        return as("author").call(() -> service.execute(doc, r.oid(), r.version()));
    }
    /** 재전송 키를 바꾸더라도 같은 대상의 미결 요청을 두 개 만들 수 없다. */
    @Test
    void preventsDuplicate() {
        as("author").run(() -> {
            service.request(doc, "first", "doc");
            assertThrows(CmException.class, () -> service.request(doc, "second", "doc"));
        });
    }

    /** 순차 단계 안에서 동일 사용자의 재전송과 중복 후보가 전원 충족 수를 늘리지 않는다. */
    @Test
    void sequentialAndParallel() throws Exception {
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(
                                Candidate.user("bob"),
                                Candidate.user("bob"),
                                Candidate.user("carol"),
                                Candidate.user("author")),
                        Quorum.ALL,
                        0,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        0,
                        null,
                        null),
                Step.one("dan"));
        Receipt r = submit("first");
        assertEquals(r, submit("first"));
        assertThrows(CmException.class, () -> vote("author", r, true));
        assertThrows(CmException.class, () -> vote("dan", r, true));
        assertThrows(CmException.class, () -> as("author").run(() -> service.checkEditable(doc, "doc", "")));
        Receipt first = vote("bob", r, true);
        assertEquals(first, vote("bob", r, true));
        assertThrows(CmException.class, () -> vote("bob", first, true));
        assertThrows(CmException.class, () -> vote("carol", r, true));
        Receipt second = vote("carol", first, true);
        assertEquals(2, detail(second).item().step());
        assertEquals(0, doc.applied.get());
        assertEquals(Status.APPROVED, vote("dan", second, true).status());
        assertEquals(1, doc.applied.get());
        as("author").run(() -> service.checkEditable(doc, "doc", ""));
    }
    /** 한 명·전원·지정 인원·비율·사용자 정의 조건을 각각 경계 표수에서만 확정한다. */
    @ParameterizedTest
    @EnumSource(value = Quorum.class, names = "GROUP", mode = EnumSource.Mode.EXCLUDE)
    void thresholds(Quorum rule) throws Exception {
        doc.plan = plan(Mode.IMMEDIATE, step(rule, rule == Quorum.PERCENT ? 66 : 2, Rejection.IMPOSSIBLE, 1));
        Receipt r = vote("bob", submit("key"), true);
        if (rule != Quorum.ONE && rule != Quorum.CUSTOM) {
            assertEquals(Status.PENDING, r.status());
            r = vote("carol", r, true);
        }
        if (rule == Quorum.ALL) {
            assertEquals(Status.PENDING, r.status());
            r = vote("dan", r, true);
        }
        assertEquals(Status.APPROVED, r.status());
    }
    /** 역할과 그룹·관리자를 신청 시 해석하고 결정 시 소속 및 이전 결재자의 권한을 다시 검사한다. */
    @Test
    void checksGroupsAndAuthority() throws Exception {
        doc.members.put("lead", Set.of("bob", "dan"));
        doc.members.put("team", Set.of("carol"));
        doc.members.put("manager", Set.of("eve"));
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(
                                new Candidate(Kind.ROLE, "lead"),
                                new Candidate(Kind.GROUP, "team"),
                                new Candidate(Kind.MANAGER, "manager")),
                        Quorum.GROUP,
                        0,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        0,
                        null,
                        null));
        Receipt a = vote("bob", submit("key"), true);
        doc.members.put("team", Set.of("new"));
        assertThrows(CmException.class, () -> vote("carol", a, true));
        assertThrows(CmException.class, () -> vote("new", a, true));
        doc.members.put("team", Set.of("carol"));
        Receipt b = vote("carol", a, true);
        assertEquals(Status.PENDING, b.status());
        doc.denied.add("bob");
        assertThrows(CmException.class, () -> vote("eve", b, true));
        doc.denied.clear();
        assertEquals(Status.APPROVED, vote("eve", b, true).status());
    }
    /** 반려 기준별로 필요한 반대 표수를 적용하고 새 신청에는 예전 표를 이월하지 않는다. */
    @ParameterizedTest
    @EnumSource(Rejection.class)
    void rejectsAndRestarts(Rejection rule) throws Exception {
        doc.plan = plan(Mode.IMMEDIATE, step(Quorum.COUNT, 2, rule, 2));
        Receipt first = submit("1");
        assertThrows(
                CmException.class,
                () -> as("bob")
                        .run(() -> service.decide(doc, first.oid(), new Decision(0, Status.REJECTED, " ", "x"))));
        Receipt r = vote("bob", first, true);
        r = vote("carol", r, false);
        if (rule == Rejection.IMPOSSIBLE || rule == Rejection.COUNT) {
            assertEquals(Status.PENDING, r.status());
            r = vote("dan", r, false);
        }
        assertEquals(Status.REJECTED, r.status());
        Receipt fresh = submit("2");
        assertNotEquals(first.oid(), fresh.oid());
        assertEquals(Status.PENDING, vote("dan", fresh, true).status());
        assertEquals(0, doc.applied.get());
    }
    /** 상위 필수 승인은 허용 목록에 NONE이 있어도 해제할 수 없다. 독립 필드에는 각각 한 신청만 허용한다. */
    @Test
    void restrictsOverridesAndFields() throws Exception {
        doc.plan = new ApprovalPlan(
                "a",
                Requirement.MANDATORY,
                Set.of(Requirement.NONE),
                Requirement.NONE,
                List.of(),
                Mode.IMMEDIATE,
                0,
                Evidence.REFERENCE,
                "",
                true);
        assertThrows(CmException.class, () -> submit("1"));
        for (String field : List.of("title", "body")) {
            doc.plan = new ApprovalPlan(
                    "a",
                    Requirement.REQUIRED,
                    Set.of(),
                    Requirement.REQUIRED,
                    List.of(Step.one("bob")),
                    Mode.IMMEDIATE,
                    0,
                    Evidence.REFERENCE,
                    field,
                    true);
            assertEquals(Status.PENDING, submit(field).status());
            assertThrows(CmException.class, () -> submit("again"));
        }
        as("author").run(() -> service.checkEditable(doc, "doc", "other"));
        assertThrows(CmException.class, () -> as("author").run(() -> service.checkEditable(doc, "doc", "title")));
        doc.plan = ApprovalPlan.single("bob");
        assertThrows(CmException.class, () -> submit("whole"));
    }
    /** 상위에서 허용한 면제·조건부·사용자 정의 동작은 신청 권한과 원본 확인을 거쳐 반영한다. */
    @ParameterizedTest
    @EnumSource(
            value = Requirement.class,
            names = {"NONE", "CONDITIONAL", "CUSTOM"})
    void permitsConfiguredBypass(Requirement selected) throws Exception {
        doc.conditional = false;
        doc.plan = new ApprovalPlan(
                "a",
                Requirement.REQUIRED,
                Set.of(selected),
                selected,
                List.of(),
                Mode.IMMEDIATE,
                0,
                Evidence.REFERENCE,
                "",
                true);
        assertEquals(Status.APPROVED, submit("x").status());
        assertEquals(1, doc.applied.get());
    }
    /** 같은 변경 단위에 동시 신청하면 한 건만 커밋된다. */
    @Test
    void concurrentRequests() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Receipt>> results = new ArrayList<>();
            for (String key : List.of("first", "second"))
                results.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    return submit(key);
                }));
            int success = 0;
            for (Future<Receipt> result : results) {
                try {
                    assertEquals(
                            Status.PENDING, result.get(15, TimeUnit.SECONDS).status());
                    success++;
                } catch (ExecutionException ex) {
                    assertTrue(
                            ex.getCause() instanceof CmException
                                    || ex.getCause() instanceof org.hibernate.exception.ConstraintViolationException,
                            ex.toString());
                }
            }
            assertEquals(1, success);
            assertEquals(
                    1,
                    as("author").call(() -> service.inbox(Box.SUBMITTED, 0, 10)).size());
        }
    }
    /** 회사별 실제 스키마에 같은 키를 넣고 타사 요청 상세와 결정을 거절한다. */
    @Test
    void isolatedSchemas() throws Exception {
        try (java.sql.Statement st = keeper.createStatement()) {
            st.execute("create schema B");
            for (String table : List.of("REQUEST", "STEP", "REVIEWER", "DECISION", "HISTORY", "EXECUTION", "RULE"))
                st.execute("create table B.now_approval_" + table + " as select * from PUBLIC.now_approval_" + table);
        }
        Receipt original = submit("same");
        doc.managed = true;
        ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
        as("admin")
                .run(() -> admin.update(
                        new Change("DOCUMENT", "1", 0, new Rule(Requirement.REQUIRED, List.of(Step.one("carol"))))));
        ScopedValue.where(user, "admin")
                .where(CmScopedHelper.CTX, new CmRequestContext("test", null, "B", "B"))
                .run(() -> assertNull(admin.settings().getFirst().latest()));
        ScopedValue.where(user, "author")
                .where(CmScopedHelper.CTX, new CmRequestContext("test", null, "B", "B"))
                .call(() -> {
                    assertThrows(CmException.class, () -> service.detail(doc, original.oid()));
                    assertTrue(service.inbox(Box.SUBMITTED, 0, 10).isEmpty());
                    Receipt second = service.request(doc, "same", "doc");
                    assertNotEquals(original.oid(), second.oid());
                    return null;
                });
        ScopedValue.where(user, "bob")
                .where(CmScopedHelper.CTX, new CmRequestContext("test", null, "B", "B"))
                .run(() -> assertThrows(
                        CmException.class,
                        () -> service.decide(doc, original.oid(), new Decision(0, Status.APPROVED, null, "x"))));
        assertEquals(Status.PENDING, detail(original).item().receipt().status());
    }

    /** 즉시 반영이 실패하면 결정·절차 이력과 적용 시도를 하나의 트랜잭션에서 취소한다. */
    @Test
    void rollsBackAtomic() throws Exception {
        try (java.sql.Statement statement = keeper.createStatement()) {
            statement.execute("create table document_test (version_no int not null)");
            statement.execute("insert into document_test values (1)");
        }
        EntityManager entityManager = context.getBean(EntityManager.class);
        doc.write = () -> entityManager
                .createNativeQuery("update document_test set version_no=version_no+1")
                .executeUpdate();
        Receipt r = submit("key");
        doc.fail = true;
        assertThrows(IllegalStateException.class, () -> vote("bob", r, true));
        Detail d = detail(r);
        assertEquals(r, d.item().receipt());
        assertEquals(1, documentVersion());
        assertTrue(d.attempts().isEmpty());
        assertEquals(1, d.history().size());
        doc.fail = false;
        vote("bob", r, true);
        assertEquals(2, documentVersion());
        assertEquals(Execution.SUCCEEDED, detail(r).item().execution());
    }

    private int documentVersion() throws java.sql.SQLException {
        try (java.sql.Statement statement = keeper.createStatement();
                java.sql.ResultSet row = statement.executeQuery("select version_no from document_test")) {
            assertTrue(row.next());
            return row.getInt(1);
        }
    }
    /** 예약 시각 전 실행과 실행 대기 중 재신청을 막고 시각 도달 후 한 번만 적용한다. */
    @Test
    void scheduledOnce() throws Exception {
        Receipt r = approve(Mode.SCHEDULED);
        assertEquals(0, tick());
        assertThrows(CmException.class, () -> execute(r));
        assertThrows(CmException.class, () -> submit("different"));
        time.now += 100;
        assertEquals(1, tick());
        assertEquals(0, tick());
        assertEquals(1, doc.applied.get());
        assertEquals(Execution.SUCCEEDED, detail(r).item().execution());
        assertEquals(Status.PENDING, submit("after").status());
    }
    /** 지연 반영 실패는 승인 결과를 잃지 않는다. 실행 키를 재사용하고 재시도 결과만 새로 남긴다. */
    @Test
    void retriesWithoutVotingAgain() throws Exception {
        Receipt r = approve(Mode.ASYNC);
        doc.fail = true;
        tick();
        Detail failed = detail(r);
        assertEquals(Execution.FAILED, failed.item().execution());
        assertEquals(Status.APPROVED, failed.item().receipt().status());
        assertEquals("APPLY_FAILED", failed.attempts().getFirst().error());
        assertFalse(failed.toString().contains("비공개 내용"));
        assertEquals(0, tick());
        doc.fail = false;
        assertEquals(Execution.SUCCEEDED, execute(failed.item().receipt()));
        assertEquals(Execution.SUCCEEDED, execute(failed.item().receipt()));
        assertEquals(2, doc.started.size());
        assertEquals(
                doc.started.getFirst().executionKey(), doc.started.getLast().executionKey());
        assertNotEquals(doc.started.getFirst().attempt(), doc.started.getLast().attempt());
        assertEquals(1, doc.applied.get());
    }
    /** 사용자 정의 외부 연동은 시도 식별자가 일치할 때만 완료하고 재전송으로 이력을 늘리지 않는다. */
    @Test
    void acceptsOnlyCurrentCallback() throws Exception {
        doc.callback = true;
        Receipt r = approve(Mode.CUSTOM);
        tick();
        assertEquals(Execution.RUNNING, detail(r).item().execution());
        Job job = doc.started.getFirst();
        as("system").run(() -> {
            assertThrows(CmException.class, () -> jobs.recordResult(doc, r.oid(), "other", true, "ok"));
            assertThrows(
                    CmException.class, () -> jobs.recordResult(new Document(), r.oid(), job.attempt(), true, "ok"));
            assertEquals(Execution.SUCCEEDED, jobs.recordResult(doc, r.oid(), job.attempt(), true, "ok"));
            assertEquals(Execution.SUCCEEDED, jobs.recordResult(doc, r.oid(), job.attempt(), true, "ok"));
            assertThrows(CmException.class, () -> jobs.recordResult(doc, r.oid(), job.attempt(), false, "FAIL"));
        });
        assertEquals(
                1,
                detail(r).history().stream()
                        .filter(e -> e.type().equals("APPLIED"))
                        .count());
    }
    /** 장시간 결과가 없는 실행은 실패로 전환하고 이전 시도의 늦은 응답을 거부한다. */
    @Test
    void recoversTimedOutAttempt() throws Exception {
        doc.callback = true;
        Receipt r = approve(Mode.ASYNC);
        tick();
        time.now += 300001;
        tick();
        Detail failed = detail(r);
        assertEquals("TIMEOUT", failed.attempts().getFirst().error());
        doc.callback = false;
        assertEquals(Execution.SUCCEEDED, execute(failed.item().receipt()));
        as("system")
                .run(() -> assertThrows(
                        CmException.class,
                        () -> jobs.recordResult(
                                doc, r.oid(), doc.started.getFirst().attempt(), true, "late")));
    }
    /** 신청 당시 설정을 남기고 결정자의 권한·원본 버전·상위 규칙·신청 권한 변경을 실행 직전에 거절한다. */
    @ParameterizedTest
    @ValueSource(strings = {"review", "version", "rule", "author"})
    void blocksChanges(String change) throws Exception {
        Receipt r = approve(Mode.ASYNC);
        switch (change) {
            case "review" -> doc.denied.add("bob");
            case "version" -> doc.stale = true;
            case "rule" ->
                doc.plan = new ApprovalPlan(
                        "2",
                        Requirement.MANDATORY,
                        Set.of(),
                        Requirement.MANDATORY,
                        List.of(Step.one("bob")),
                        Mode.ASYNC,
                        0,
                        Evidence.REFERENCE,
                        "",
                        true);
            default -> doc.requestAllowed = false;
        }
        tick();
        Detail d = detail(r);
        assertEquals("1", d.ruleVersion());
        assertEquals(Execution.BLOCKED, d.item().execution());
        assertEquals(
                switch (change) {
                    case "version" -> "VERSION_CHANGED";
                    case "rule" -> "RULE_CHANGED";
                    default -> "ACCESS_REVOKED";
                },
                d.attempts().getFirst().error());
        assertEquals(0, doc.applied.get());
        assertEquals(0, tick());
    }
    /** 4가지 종료 명령은 주체·시점이 맞아야 하며 중복 호출로 실행·보상 횟수가 늘지 않는다. */
    @Test
    void distinctEndStates() throws Exception {
        Receipt r = submit("withdraw");
        as("bob").run(() -> assertThrows(CmException.class, () -> service.withdraw(doc, r.oid(), 0, "x")));
        as("author")
                .run(() -> assertEquals(
                        Status.WITHDRAWN, service.withdraw(doc, r.oid(), 0, "x").status()));
        doc.plan = plan(Mode.SCHEDULED, Step.one("bob"));
        Receipt a = vote("bob", submit("revoke"), true);
        as("bob")
                .run(() -> assertEquals(
                        Status.REVOKED,
                        service.revoke(doc, a.oid(), a.version(), "x").status()));
        Receipt b = vote("bob", submit("cancel"), true);
        as("author").run(() -> {
            service.cancel(doc, b.oid(), b.version(), "x");
            service.cancel(doc, b.oid(), b.version(), "x");
        });
        assertEquals(Execution.CANCELLED, detail(b).item().execution());
        time.now += 500;
        assertEquals(0, tick());
        Receipt c = approve(Mode.MANUAL);
        assertEquals(0, tick());
        as("bob").run(() -> assertThrows(CmException.class, () -> service.execute(doc, c.oid(), c.version())));
        assertEquals(Execution.SUCCEEDED, execute(c));
        Receipt applied = detail(c).item().receipt();
        as("author").run(() -> {
            assertThrows(CmException.class, () -> service.cancel(doc, c.oid(), applied.version(), "x"));
            service.compensate(doc, c.oid(), applied.version(), "x");
            service.compensate(doc, c.oid(), applied.version(), "x");
        });
        assertEquals(1, doc.reversals.get());
        assertEquals(Execution.COMPENSATED, detail(c).item().execution());
    }
    /** 기한을 넘겨도 자동 승인하지 않으며 알림·보고·재배정은 단계마다 한 번 처리한다. */
    @ParameterizedTest
    @EnumSource(Deadline.class)
    void deadlines(Deadline deadline) throws Exception {
        doc.members.put("author", Set.of("chief"));
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        100,
                        deadline,
                        Candidate.user("carol")));
        Receipt r = submit("key");
        assertEquals(0, tick());
        time.now += 100;
        assertThrows(CmException.class, () -> vote("bob", r, true));
        assertEquals(1, tick());
        assertEquals(0, tick());
        assertEquals(0, doc.applied.get());
        Detail d = detail(r);
        if (deadline == Deadline.EXPIRE) {
            assertEquals(Status.EXPIRED, d.item().receipt().status());
            assertTrue(doc.signals.isEmpty());
            return;
        }
        assertEquals(Status.PENDING, d.item().receipt().status());
        assertEquals(1, doc.signals.size());
        String recipient = switch (deadline) {
            case ESCALATE -> "chief";
            case REASSIGN -> "carol";
            default -> "bob";
        };
        assertEquals(Set.of(recipient), doc.signals.getFirst().recipients());
        if (deadline == Deadline.REASSIGN) {
            assertThrows(CmException.class, () -> vote("bob", d.item().receipt(), true));
            assertThrows(CmException.class, () -> as("bob").run(() -> service.detail(doc, r.oid())));
            assertEquals(
                    Status.APPROVED, vote("carol", d.item().receipt(), true).status());
        }
    }
    /** 통지 전송 실패 후 재처리하더라도 기한 도래 이력은 한 번만 남긴다. */
    @Test
    void retriesPendingNotice() throws Exception {
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        1,
                        Deadline.NOTIFY,
                        null));
        Receipt r = submit("key");
        time.now++;
        doc.noticeFailure = true;
        assertThrows(IllegalStateException.class, this::tick);
        doc.noticeFailure = false;
        tick();
        tick();
        assertEquals(1, doc.signals.size());
        assertEquals(
                1,
                detail(r).history().stream()
                        .filter(e -> e.type().equals("DUE_NOTIFY"))
                        .count());
    }
    /** 권한이 없는 사용자는 미리보기나 상세를 볼 수 없으며 증빙은 업무가 지정한 수준만 기록한다. */
    @ParameterizedTest
    @EnumSource(Evidence.class)
    void inboxAndEvidence(Evidence level) throws Exception {
        doc.plan = new ApprovalPlan(
                "3",
                Requirement.REQUIRED,
                Set.of(),
                Requirement.REQUIRED,
                List.of(Step.one("bob")),
                Mode.IMMEDIATE,
                0,
                level,
                "",
                true);
        Receipt r = submit("key");
        assertEquals(
                level == Evidence.REFERENCE ? null : level.name() + "-proof",
                detail(r).evidence());
        as("bob").run(() -> {
            List<Item> list = service.inbox(Box.WAITING, 0, 10);
            assertEquals(1, list.size());
            assertEquals("/document/" + r.oid(), list.getFirst().preview().link());
            assertTrue(service.inbox(Box.SUBMITTED, 0, 10).isEmpty());
        });
        as("other").run(() -> assertThrows(CmException.class, () -> service.detail(doc, r.oid())));
        vote("bob", r, true);
        as("bob").run(() -> {
            assertTrue(service.inbox(Box.WAITING, 0, 10).isEmpty());
            assertEquals(1, service.inbox(Box.PROCESSED, 0, 10).size());
            doc.restricted = true;
            assertTrue(service.inbox(Box.PROCESSED, 0, 10).isEmpty());
            assertThrows(CmException.class, () -> service.detail(doc, r.oid()));
        });
    }

    /** 등록한 두 업무를 함께 조회하고 열람권이 바뀌면 페이지를 채우기 전에 제외한다. */
    @Test
    void sharedInbox() throws Exception {
        Receipt r = submit("one");
        time.now++;
        Receipt later = as("author").call(() -> service.request(second, "one", "doc"));
        as("bob").run(() -> {
            assertEquals(
                    List.of(later, r),
                    service.inbox(Box.WAITING, 0, 10).stream()
                            .map(Item::receipt)
                            .toList());
            second.restricted = true;
            assertEquals(r, service.inbox(Box.WAITING, 0, 1).getFirst().receipt());
            assertThrows(CmException.class, () -> service.detail(second, later.oid()));
            assertTrue(service.inbox(Box.WAITING, 1, 1).isEmpty());
        });
    }
    /** 앞 단계가 반려되어 열린 적 없는 단계의 후보는 상세를 열람할 수 없다. */
    @Test
    void unopenedStage() throws Exception {
        doc.plan = plan(Mode.IMMEDIATE, Step.one("bob"), Step.one("dan"));
        Receipt r = vote("bob", submit("one"), false);
        as("dan").run(() -> assertThrows(CmException.class, () -> service.detail(doc, r.oid())));
    }
    /** 동시에 도착한 두 결재가 같은 버전의 원본을 두 번 반영하지 않는다. */
    @Test
    void concurrentDecisions() throws Exception {
        doc.plan = plan(Mode.IMMEDIATE, step(Quorum.ONE, 1, Rejection.ONE, 1));
        Receipt r = submit("one");
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Receipt>> results = new ArrayList<>();
            for (String voter : List.of("bob", "carol"))
                results.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    return vote(voter, r, true);
                }));
            int winners = 0;
            for (Future<Receipt> result : results) {
                try {
                    assertEquals(
                            Status.APPROVED, result.get(15, TimeUnit.SECONDS).status());
                    winners++;
                } catch (ExecutionException conflict) {
                    assertInstanceOf(CmException.class, conflict.getCause());
                }
            }
            assertEquals(1, winners);
            assertEquals(1, doc.applied.get());
        }
    }

    /** 승인함 요청 수가 늘어도 단계·배정·실행을 페이지 단위로 읽는다. */
    @Test
    void readsInboxInBatches() {
        as("author").run(() -> {
            for (int i = 0; i < 8; i++) service.request(doc, "key" + i, "doc" + i);
        });
        org.hibernate.stat.Statistics statistics =
                factory.unwrap(org.hibernate.SessionFactory.class).getStatistics();
        statistics.clear();
        as("bob").run(() -> assertEquals(8, service.inbox(Box.WAITING, 0, 10).size()));
        assertTrue(statistics.getPrepareStatementCount() <= 6, "목록 쿼리 수 " + statistics.getPrepareStatementCount());
    }

    /** 재배정 오류가 처리량 전체를 차지해도 후속 만료가 진행되고, 권한이 복구되면 재배정이 한 번만 성공한다. */
    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void failedReassignments(int limit) throws Exception {
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        1,
                        Deadline.REASSIGN,
                        Candidate.user("carol")));
        for (int n = 0; n < limit; n++) {
            String key = "reassign" + n;
            as("author").call(() -> service.request(doc, key, key));
        }
        doc.denied.add("carol");
        time.now += 5;
        second.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        1,
                        Deadline.EXPIRE,
                        null));
        Receipt later = as("author").call(() -> service.request(second, "later", "later"));
        time.now += 1000;
        assertThrows(CmException.class, () -> as("system").call(() -> jobs.run(limit)));
        time.now += 1000;
        if (limit == 1) assertEquals(1, as("system").call(() -> jobs.run(limit)));
        else assertThrows(CmException.class, () -> as("system").call(() -> jobs.run(limit)));
        assertEquals(
                Status.EXPIRED,
                as("author").call(() -> service.get(second, later.oid())).status());
        assertTrue(doc.signals.isEmpty());
        doc.denied.clear();
        time.now += 1000;
        assertEquals(limit, as("system").call(() -> jobs.run(limit)));
        assertEquals(0, tick());
        assertEquals(limit, doc.signals.size());
        assertTrue(doc.signals.stream().allMatch(s -> s.recipients().equals(Set.of("carol"))));
    }

    /** 늦게 끝난 작업자가 이미 재정렬된 일정이나 다른 버전의 요청을 다시 미루지 못한다. */
    @Test
    void staleFailureCannotPostponeWork() throws Exception {
        Receipt approved = approve(Mode.ASYNC);
        ApprovalRepository repository = context.getBean(ApprovalRepository.class);
        TransactionTemplate tx = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
        as("system").run(() -> {
            Work row = tx.execute(status -> repository.due(time.now, 1).getFirst());
            assertEquals(approved.oid(), row.oid());
            time.now += 10;
            tx.executeWithoutResult(status -> repository.defer(row, time.now));
            Work moved = tx.execute(status -> repository.due(time.now, 1).getFirst());
            assertEquals(time.now, moved.due());
            tx.executeWithoutResult(status -> repository.defer(row, time.now + 1000));
            Work stale = new Work(moved.action(), moved.oid(), moved.version() - 1, moved.due());
            tx.executeWithoutResult(status -> repository.defer(stale, time.now + 1000));
            assertEquals(moved, tx.execute(status -> repository.due(time.now, 1).getFirst()));
        });
        assertEquals(1, tick());
        assertEquals(Execution.SUCCEEDED, detail(approved).item().execution());
        assertEquals(1, doc.applied.get());
    }

    /** 그룹 결재에서는 대체자도 실제 소속에 해당하는 그룹만 충족한다. */
    @Test
    void replacementGroups() throws Exception {
        doc.members.put("review", Set.of("bob"));
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(new Candidate(Kind.GROUP, "review")),
                        Quorum.GROUP,
                        0,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        10,
                        Deadline.REASSIGN,
                        Candidate.user("carol")));
        Receipt request = submit("key");
        time.now += 10;
        assertThrows(CmException.class, this::tick);
        doc.members.put("review", Set.of("bob", "carol"));
        assertEquals(1, tick());
        Receipt current = detail(request).item().receipt();
        assertThrows(CmException.class, () -> vote("bob", current, true));
        assertEquals(Status.APPROVED, vote("carol", current, true).status());
    }

    private Receipt approveAfterNoticeFailure(Mode mode) throws Exception {
        doc.plan = plan(
                mode,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        1,
                        Deadline.NOTIFY,
                        null));
        Receipt request = submit("notice");
        time.now++;
        doc.noticeFailure = true;
        assertThrows(IllegalStateException.class, this::tick);
        doc.noticeFailure = false;
        return vote("bob", detail(request).item().receipt(), true);
    }

    /** 통지 실패 직후 승인한 수동·예약 건은 지난 통지를 한 번만 정리하고 실제 실행 시점까지 대기한다. */
    @ParameterizedTest
    @EnumSource(
            value = Mode.class,
            names = {"MANUAL", "SCHEDULED"})
    void skipsClosedNoticeBeforeExecution(Mode mode) throws Exception {
        Receipt approved = approveAfterNoticeFailure(mode);
        tick();
        assertEquals(0, tick());
        Detail state = detail(approved);
        assertEquals(Execution.PENDING, state.item().execution());
        assertEquals(
                1,
                state.history().stream()
                        .filter(event -> event.type().equals("NOTICE_SKIPPED"))
                        .count());
        assertTrue(doc.signals.isEmpty());
        assertEquals(0, doc.applied.get());
        if (mode == Mode.MANUAL) {
            assertEquals(Execution.SUCCEEDED, execute(approved));
        } else {
            time.now = doc.plan.scheduledAt() - 1;
            assertEquals(0, tick());
            time.now++;
            assertEquals(1, tick());
        }
        assertEquals(1, doc.applied.get());
        assertEquals(0, tick());
    }

    /** 한 번에 한 건씩 조회해도 수동 실행 대기 건의 통지 실패가 다음 업무의 자동 반영을 막지 않는다. */
    @Test
    void runsNextActionAfterNoticeRecovery() throws Exception {
        approveAfterNoticeFailure(Mode.MANUAL);
        time.now += 10;
        second.plan = plan(Mode.ASYNC, Step.one("bob"));
        Receipt next = as("author").call(() -> service.request(second, "next", "next"));
        as("bob").run(() -> service.decide(second, next.oid(), new Decision(0, Status.APPROVED, null, "vote")));
        as("system").run(() -> {
            jobs.run(1);
            jobs.run(1);
        });
        assertEquals(1, second.applied.get());
        assertEquals(0, doc.applied.get());
        assertEquals(0, tick());
    }

    /** 수동 결재 건의 처리 가능 명령은 신청자와 결재자가 서로 다르고 완료 후 사라진다. */
    @Test
    void inboxCommands() throws Exception {
        doc.plan = plan(Mode.MANUAL, Step.one("bob"));
        Receipt r = submit("inbox");
        assertEquals(List.of(Command.WITHDRAW), detail(r).commands());
        assertEquals(
                List.of(Command.APPROVE, Command.REJECT),
                as("bob").call(() -> service.detail(doc, r.oid())).commands());
        Receipt approved = vote("bob", r, true);
        assertEquals(List.of(Command.EXECUTE, Command.CANCEL), detail(r).commands());
        assertEquals(
                List.of(Command.REVOKE),
                as("bob").call(() -> service.detail(doc, r.oid())).commands());
        execute(approved);
        assertTrue(detail(r).commands().isEmpty());
        assertTrue(as("bob").call(() -> service.detail(doc, r.oid())).commands().isEmpty());
    }

    /** 관리 권한과 상위 승인 한도를 적용하고 변경 전 신청에는 원래 결재선을 유지한다. */
    @Test
    void managedLine() throws Exception {
        doc.managed = true;
        ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
        assertThrows(CmException.class, () -> as("author").call(admin::settings));
        Receipt initial = submit("initial");
        as("admin").run(() -> {
            assertEquals(1, admin.settings().size());
            assertThrows(
                    CmException.class,
                    () -> admin.update(new Change("DOCUMENT", "1", 0, new Rule(Requirement.NONE, List.of()))));
            Change change = new Change(
                    "DOCUMENT", "1", 0, new Rule(Requirement.REQUIRED, List.of(Step.one("carol"), Step.one("dan"))));
            assertEquals(1, admin.update(change).latest().number());
            assertThrows(ConcurrentModificationException.class, () -> admin.update(change));
        });
        assertThrows(CmException.class, () -> vote("carol", initial, true));
        assertThrows(CmException.class, () -> vote("bob", initial, true));
        as("author").run(() -> service.withdraw(doc, initial.oid(), 0, "다시 신청"));
        Receipt updated = submit("changed");
        assertThrows(CmException.class, () -> vote("bob", updated, true));
        Receipt first = vote("carol", updated, true);
        assertEquals(Status.APPROVED, vote("dan", first, true).status());
        as("admin").run(() -> {
            Settings reset = admin.update(new Change("DOCUMENT", "1", 1, null));
            assertEquals(2, reset.history().size());
            assertNull(reset.latest().rule());
        });
        assertEquals(Status.APPROVED, vote("bob", submit("reset"), true).status());
    }

    /** 접근 불가능한 업무는 기본값 조회 전 제외한다. */
    @Test
    void restrictedSettings() throws Exception {
        doc.managed = true;
        doc.forbidden = true;
        ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
        assertTrue(as("admin").call(admin::settings).isEmpty());
    }

    /** 상위 업무에서 허용한 생략만 반영하고 복원하면 다시 승인을 기다린다. */
    @Test
    void managedRequirement() throws Exception {
        doc.managed = true;
        doc.plan = new ApprovalPlan(
                "1",
                Requirement.REQUIRED,
                Set.of(Requirement.NONE),
                Requirement.REQUIRED,
                List.of(Step.one("bob")),
                Mode.IMMEDIATE,
                0,
                Evidence.REFERENCE,
                "",
                true);
        ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
        as("admin").run(() -> {
            Step excessive = step(Quorum.COUNT, 4, Rejection.ONE, 1);
            assertThrows(
                    CmException.class,
                    () -> admin.update(
                            new Change("DOCUMENT", "1", 0, new Rule(Requirement.REQUIRED, List.of(excessive)))));
            admin.update(new Change("DOCUMENT", "1", 0, new Rule(Requirement.NONE, List.of())));
        });
        assertEquals(Execution.SUCCEEDED, detail(submit("skip")).item().execution());
        as("admin").run(() -> admin.update(new Change("DOCUMENT", "1", 1, null)));
        assertEquals(Status.PENDING, submit("restored").status());
        assertEquals(1, doc.applied.get());
    }

    /** 운영 설정이 이전 기준을 가리킨 채 업무가 개정되면 실행을 보류하고 재시도를 멈춘다. */
    @Test
    void obsoleteSettings() throws Exception {
        doc.managed = true;
        ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
        as("admin")
                .run(() -> admin.update(
                        new Change("DOCUMENT", "1", 0, new Rule(Requirement.REQUIRED, List.of(Step.one("bob"))))));
        Receipt r = approve(Mode.ASYNC);
        doc.plan = new ApprovalPlan(
                "2",
                Requirement.MANDATORY,
                Set.of(),
                Requirement.MANDATORY,
                List.of(Step.one("bob")),
                Mode.ASYNC,
                0,
                Evidence.REFERENCE,
                "",
                true);
        tick();
        assertEquals(Execution.BLOCKED, detail(r).item().execution());
        assertEquals("RULE_CHANGED", detail(r).attempts().getFirst().error());
        assertEquals(0, doc.applied.get());
        assertEquals(0, tick());
    }

    /** Spring이 별도 스레드에서 회사 문맥을 구성하고 승인 건을 반영한 뒤 알림함에 전달한다. */
    @Test
    @Tag("notice")
    void scheduledDelivery() throws Exception {
        Receipt approved = approve(Mode.ASYNC);
        var registrar = new org.springframework.scheduling.config.ScheduledTaskRegistrar();
        new ApprovalWorker(jobs, Optional.of(center), Optional.empty(), true, "A=PUBLIC", 20, 1000, false)
                .configureTasks(registrar);
        try {
            registrar.afterPropertiesSet();
            long timeout = System.nanoTime() + 8_000_000_000L;
            while (System.nanoTime() < timeout
                    && center.inbox("A", "author", 20).size() < 2) Thread.sleep(50);
            assertEquals(Execution.SUCCEEDED, detail(approved).item().execution());
            assertEquals(1, doc.applied.get());
            assertEquals(2, center.inbox("A", "author", 20).size());
            assertEquals(1, center.inbox("A", "bob", 20).size());
        } finally {
            registrar.destroy();
        }
    }

    /** 배정 알림을 다른 사용자와 다른 회사에서 확인하면 기존 상태가 유지되고 담당자가 확인해도 결재는 대기한다. */
    @Test
    @Tag("notice")
    void acknowledgementDoesNotApprove() throws Exception {
        doc.ackDueAt = System.currentTimeMillis() + 60_000;
        Receipt request = submit("ack");
        NoticeCenter.Message item =
                as("bob").call(() -> center.pending("A", "bob", "", 10).getFirst());
        assertEquals(doc.ackDueAt, item.receipt().ackDueAt());
        assertNull(item.receipt().readAt());
        assertThrows(
                SecurityException.class, () -> as("carol").run(() -> center.confirm("A", "carol", item.eventId())));
        assertThrows(SecurityException.class, () -> as("bob").run(() -> center.markRead("B", "bob", item.eventId())));
        assertEquals(item, as("bob").call(() -> center.inbox("A", "bob", 10).getFirst()));
        as("bob").run(() -> {
            assertNull(center.markRead("A", "bob", item.eventId()).ackAt());
            assertNotNull(center.confirm("A", "bob", item.eventId()).ackAt());
            assertTrue(center.pending("A", "bob", "", 10).isEmpty());
        });
        assertEquals(request, detail(request).item().receipt());
        assertEquals(0, doc.applied.get());
        assertEquals(Status.APPROVED, vote("bob", request, true).status());
        assertEquals(1, doc.applied.get());
    }

    /** JPA 알림함에서 배정·기한·결과가 한 번씩 전달되고 자유 입력과 타사 정보가 노출되지 않는다. */
    @Test
    @Tag("notice")
    void commonNotifications() throws Exception {
        doc.plan = plan(
                Mode.IMMEDIATE,
                new Step(
                        List.of(Candidate.user("bob")),
                        Quorum.ONE,
                        1,
                        Rejection.ONE,
                        1,
                        Set.of(),
                        1,
                        Deadline.NOTIFY,
                        null));
        Receipt r = submit("notice");
        assertEquals(1, center.inbox("A", "bob", 20).size());
        submit("notice");
        time.now++;
        tick();
        tick();
        assertEquals(2, center.inbox("A", "bob", 20).size());
        assertTrue(center.inbox("B", "bob", 20).isEmpty());
        Receipt current = detail(r).item().receipt();
        as("bob")
                .run(() -> service.decide(
                        doc, r.oid(), new Decision(current.version(), Status.REJECTED, "private text", "no")));
        List<NoticeCenter.Message> inbox = center.inbox("A", "author", 20);
        assertEquals(1, inbox.size());
        assertTrue(inbox.getFirst().title().contains("반려"));
        assertFalse(inbox.getFirst().body().contains("private text"));
    }

    /** 원본 반영이 실패한 트랜잭션의 승인 알림도 남지 않는다. */
    @Test
    @Tag("notice")
    void noticeRollback() throws Exception {
        Receipt r = submit("rollback");
        doc.fail = true;
        assertThrows(IllegalStateException.class, () -> vote("bob", r, true));
        assertTrue(center.inbox("A", "author", 20).isEmpty());
        doc.fail = false;
        vote("bob", r, true);
        assertTrue(
                center.inbox("A", "author", 20).stream().anyMatch(m -> m.title().contains("반영")));
    }
}
