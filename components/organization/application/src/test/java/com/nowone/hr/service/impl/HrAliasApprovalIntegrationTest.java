package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.nowone.approval.inter.ApprovalAdministration;
import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.approval.persistence.jpa.*;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver;
import com.nowone.cm.tenant.SchemaMultiTenantConnectionProvider;
import com.nowone.hr.approval.HrProfileChangeEntity;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrProfileService;
import jakarta.servlet.ServletException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;
import org.springframework.core.env.MapPropertySource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockServletContext;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

class HrAliasApprovalIntegrationTest extends HrGroupUserIntegrationSupport {
    static final String PATH = "/adm/api/hr/profile/alias-approvals";
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private java.sql.Connection keeper;

    @Override
    Configuration database() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:approval_" + UUID.randomUUID() + ";INIT=CREATE SCHEMA IF NOT EXISTS A\\;SET SCHEMA A",
                "sa",
                "");
        try {
            keeper = dataSource.getConnection();
        } catch (java.sql.SQLException failure) {
            throw new IllegalStateException(failure);
        }
        Configuration configuration = super.database();
        configuration
                .getProperties()
                .put(
                        AvailableSettings.MULTI_TENANT_CONNECTION_PROVIDER,
                        new SchemaMultiTenantConnectionProvider(dataSource));
        configuration
                .getProperties()
                .put(
                        AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
                        new SchemaCurrentTenantIdentifierResolver("A", Map.of()));
        return configuration
                .addAnnotatedClass(ApprovalEntity.class)
                .addAnnotatedClass(ApprovalStepEntity.class)
                .addAnnotatedClass(ApprovalReviewerEntity.class)
                .addAnnotatedClass(ApprovalDecisionEntity.class)
                .addAnnotatedClass(ApprovalHistoryEntity.class)
                .addAnnotatedClass(ApprovalExecutionEntity.class)
                .addAnnotatedClass(ApprovalRuleEntity.class)
                .addAnnotatedClass(com.nowone.hr.approval.HrFieldChangeEntity.class)
                .addAnnotatedClass(HrProfileChangeEntity.class);
    }

    @EnableTransactionManagement
    @EnableWebMvc
    static class Web {}

    private void actor(String oid) {
        when(login.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid(oid).userId(oid).compOid("A").build());
    }
    /** 회사 A의 본인 별칭 변경과 지정 결재자만 허용하는 웹 환경을 구성한다. */
    @BeforeEach
    void setupApproval() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(Web.class, DefaultHrProfileService.class);
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "approval",
                        Map.of(
                                "ssx.profile.A.userAlias.approval",
                                "true",
                                "ssx.profile.A.userAlias.schema",
                                "A",
                                "ssx.profile.A.userAlias.reviewer",
                                "u2",
                                "ssx.profile.B.userAlias.approval",
                                "true",
                                "ssx.profile.B.userAlias.schema",
                                "B",
                                "ssx.profile.B.userAlias.reviewer",
                                "u2")));
        context.addBeanFactoryPostProcessor(beans -> {
            beans.registerSingleton("securityLoggedInfoService", login);
            beans.registerSingleton("defaultAmAccessChecker", access);
            beans.registerSingleton("hrUserRepository", users);
            beans.registerSingleton("hrUserService", usersService);
            beans.registerSingleton("entityManager", em);
            beans.registerSingleton(
                    "idGenerator", (IdGenerator) () -> UUID.randomUUID().toString());
            beans.registerSingleton("transactionManager", new JpaTransactionManager(factory));
        });
        context.scan("com.nowone.approval", "com.nowone.hr.approval");
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        actor("u1");
        when(access.check("u2", "/adm/hr-dept-user")).thenReturn(true);
    }
    /** 웹 컨텍스트가 다음 회사의 시험과 섞이지 않게 닫는다. */
    @AfterEach
    void closeApproval() throws java.sql.SQLException {
        keeper.close();
        context.close();
    }

    private static final String YES = """
            {"status":"APPROVED","version":0,"key":"vote1"}
            """;
    private static final String NO = """
            {"status":"REJECTED","version":0,"key":"vote2","reason":"확인 필요"}
            """;

    private MockHttpServletRequestBuilder submit(String alias) {
        return post(PATH).contentType("application/json").content("""
            {"alias":"%s","key":"req1"}
            """.formatted(alias));
    }

    private MockHttpServletRequestBuilder vote(String id, String body) {
        return post(PATH + "/" + id + "/decision")
                .contentType("application/json")
                .content(body);
    }

    private ScopedValue.Carrier company(String name) {
        return ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("test", null, name, name));
    }

    /** 실제 결재와 HR 메타 저장소에서 신청, 반려, 승인, 오래된 버전과 논리 폐기를 대조한다. */
    @Test
    void fieldChange() throws Exception {
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "fields",
                        Map.of(
                                "ssx.fields.A.schema",
                                "A",
                                "ssx.fields.A.administrator",
                                "u1",
                                "ssx.fields.A.reviewer",
                                "u2",
                                "ssx.fields.A.user.X_LIMIT.managed",
                                "true",
                                "ssx.fields.A.user.X_LIMIT.type",
                                "TEXT")));
        when(access.check("u1", "/adm/hr-dept-user")).thenReturn(true);
        company("A").call(() -> {
            tx(() -> {
                com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity row =
                        new com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity();
                row.setOid("field");
                row.setUserOid("u1");
                row.setMetaType("X_LIMIT");
                row.setMetaName("한도");
                row.setMetaValue("12");
                row.setItemStatus("ENABLED");
                em.persist(row);
                return null;
            });
            ApprovalService service = context.getBean(ApprovalService.class);
            com.nowone.hr.approval.HrFieldAction action = context.getBean(com.nowone.hr.approval.HrFieldAction.class);
            HrFields fields = new HrFields(context.getEnvironment(), java.util.Optional.of(login));
            fields.definitions(action);
            com.nowone.hr.approval.HrFieldAction.Change input =
                    new com.nowone.hr.approval.HrFieldAction.Change("user", "X_LIMIT", 0, "INTEGER");
            assertThrows(
                    CmException.class,
                    () -> service.request(
                            action,
                            "deny",
                            new com.nowone.hr.approval.HrFieldAction.Change("user", "X_OTHER", 0, "TEXT")));
            assertThrows(
                    CmException.class,
                    () -> service.request(
                            action,
                            "bad",
                            new com.nowone.hr.approval.HrFieldAction.Change("user", "X_LIMIT", 0, "BOOLEAN")));
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource("addition", Map.of("ssx.fields.A.group.X_FLOOR.managed", "true")));
            Receipt addition = service.request(
                    action, "add", new com.nowone.hr.approval.HrFieldAction.Change("group", "X_FLOOR", 0, "INTEGER"));
            assertThrows(CmException.class, () -> fields.check("group", null, "X_FLOOR", "1"));
            actor("u2");
            service.decide(action, addition.oid(), new Decision(0, Status.APPROVED, null, "addYes"));
            actor("u1");
            fields.check("group", null, "X_FLOOR", "1");
            Receipt first = service.request(action, "first", input);
            fields.check("user", null, "X_LIMIT", "old");
            actor("u2");
            org.junit.jupiter.api.Assertions.assertTrue(service.detail(action, first.oid())
                    .item()
                    .preview()
                    .preview()
                    .contains("저장값 1건"));
            service.decide(action, first.oid(), new Decision(0, Status.REJECTED, "보류", "no"));
            actor("u1");
            fields.check("user", null, "X_LIMIT", "old");
            Receipt next = service.request(action, "second", input);
            actor("u2");
            service.decide(action, next.oid(), new Decision(0, Status.APPROVED, null, "yes"));
            actor("u1");
            fields.check("user", null, "X_LIMIT", "12");
            assertThrows(CmException.class, () -> fields.check("user", null, "X_LIMIT", "old"));
            assertThrows(CmException.class, () -> service.request(action, "stale", input));
            Receipt remove = service.request(
                    action, "remove", new com.nowone.hr.approval.HrFieldAction.Change("user", "X_LIMIT", 1, "DELETED"));
            fields.check("user", null, "X_LIMIT", "12");
            actor("u2");
            service.decide(action, remove.oid(), new Decision(0, Status.APPROVED, null, "done"));
            actor("u1");
            assertThrows(CmException.class, () -> fields.check("user", null, "X_LIMIT", "12"));
            assertEquals(
                    "12",
                    tx(() -> em.find(com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity.class, "field")
                            .getMetaValue()));
            return null;
        });
    }

    private String request() throws Exception {
        String json = mvc.perform(submit("new"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return new ObjectMapper().readTree(json).get("oid").asString();
    }

    private String alias() {
        return tx(() -> users.get("u1", false)).getUserAlias();
    }

    private void pending(String id) throws Exception {
        mvc.perform(get(PATH + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
        assertNull(alias());
    }

    /** 기존 HR 신청을 공통 결재함에서 조회·승인하고 원본 변경과 업무별 결재선 등록을 확인한다. */
    @Test
    void commonInbox() throws Exception {
        company("A").call(() -> {
            assertTrue(context.getBean(com.nowone.hr.service.HrProfileService.class)
                    .current(login.loginUser())
                    .aliasApproval());
            String oid = request();
            actor("u2");
            when(access.check("u2", "/adm/approval-settings")).thenReturn(true);
            ApprovalAdministration admin = context.getBean(ApprovalAdministration.class);
            assertEquals("HR.PROFILE.CHANGE", admin.settings().getFirst().action());
            ApprovalService service = context.getBean(ApprovalService.class);
            Item item = service.inbox(Box.WAITING, 0, 10).getFirst();
            assertEquals(oid, item.receipt().oid());
            assertEquals("프로필 별칭 변경", item.preview().summary());
            assertNull(item.preview().preview());
            Action<?> action = context.getBean(com.nowone.hr.approval.HrAliasAction.class);
            assertEquals("new", service.detail(action, oid).item().preview().preview());
            service.decide(action, oid, new Decision(0, Status.APPROVED, null, "common"));
            assertEquals("new", alias());
            return null;
        });
    }

    /** 승인 제공자가 없는 설치에서는 승인 필수 별칭의 직접 수정을 거절한다. */
    @Test
    void requiredWithoutProvider() {
        DefaultHrProfileService standalone = new DefaultHrProfileService(
                users, usersService, context.getEnvironment(), Optional.empty(), Optional.empty());
        company("A").run(() -> {
            HrUser.DTO change = HrUser.DTO.builder().oid("u1").userAlias("new").build();
            assertThrows(CmException.class, () -> tx(() -> standalone.change(login.loginUser(), change, false)));
            assertNull(alias());
        });
    }

    /** 결정 권한이 없는 후보에게 제출하면 임시로 작성한 변경안과 원장 양쪽에 잔여 데이터가 없다. */
    @Test
    void refusesUnqualifiedReviewer() throws Exception {
        when(access.check("u2", "/adm/hr-dept-user")).thenReturn(false);
        company("A").call(() -> {
            mvc.perform(submit("new"))
                    .andExpect(status().isForbidden())
                    .andExpect(content().string(""));
            assertEquals(
                    0L,
                    tx(() -> em.createQuery("select count(a) from ApprovalEntity a", Long.class)
                            .getSingleResult()));
            assertEquals(
                    0L,
                    tx(() -> em.createQuery("select count(a) from HrProfileChangeEntity a", Long.class)
                            .getSingleResult()));
            assertNull(alias());
            return null;
        });
    }

    /** 운영과 같은 회사별 스키마에서 일곱 테이블을 만들고 회사 구분 컬럼과 원장의 결정 컬럼을 두지 않는다. */
    @Test
    void separatesApprovalTables() {
        tx(() -> {
            em.unwrap(org.hibernate.Session.class).doWork(connection -> {
                java.sql.DatabaseMetaData meta = connection.getMetaData();
                for (String table : List.of(
                        "NOW_APPROVAL_REQUEST",
                        "NOW_APPROVAL_STEP",
                        "NOW_APPROVAL_REVIEWER",
                        "NOW_APPROVAL_DECISION",
                        "NOW_APPROVAL_HISTORY",
                        "NOW_APPROVAL_EXECUTION",
                        "NOW_HR_PROFILE_CHANGE")) {
                    java.util.Set<String> columns = new java.util.HashSet<>();
                    try (java.sql.ResultSet rows = meta.getColumns(null, connection.getSchema(), table, null)) {
                        while (rows.next()) columns.add(rows.getString("COLUMN_NAME"));
                    }
                    assertTrue(columns.contains("OID"), table);
                    assertFalse(columns.contains("COMP_OID") || columns.contains("COMPANY_OID"), table);
                    if (table.equals("NOW_APPROVAL_REQUEST")) {
                        assertFalse(columns.contains("REVIEWER_OID") || columns.contains("DECISION_KEY"));
                    } else if (table.startsWith("NOW_APPROVAL_")) {
                        try (java.sql.ResultSet keys = meta.getImportedKeys(null, connection.getSchema(), table)) {
                            assertTrue(keys.next(), table);
                        }
                    }
                }
            });
            return null;
        });
    }

    private void assertLedger(List<String> events) {
        tx(() -> {
            assertEquals(
                    events,
                    em.createQuery("select h.eventType from ApprovalHistoryEntity h order by h.eventNo", String.class)
                            .getResultList());
            assertEquals(
                    List.of("u2"),
                    em.createQuery("select r.userOid from ApprovalReviewerEntity r where r.step.stepNo=1", String.class)
                            .getResultList());
            assertEquals(
                    events.size() == 1 ? List.of() : List.of("u2"),
                    em.createQuery("select d.actor from ApprovalDecisionEntity d", String.class)
                            .getResultList());
            boolean applied = events.contains("APPLIED");
            assertEquals(
                    applied ? List.of("SUCCEEDED") : List.of(),
                    em.createQuery("select e.status from ApprovalExecutionEntity e", String.class)
                            .getResultList());
            assertEquals(
                    applied ? 1L : 0L,
                    em.createQuery(
                                    "select count(p) from HrProfileChangeEntity p where p.fieldName='userAlias' and p.appliedAt is not null",
                                    Long.class)
                            .getSingleResult());
            return null;
        });
    }

    /** 로그인 문맥과 달리 이미 열린 연결이 다른 스키마를 가리키면 저장소에서 조회 전 거절한다. */
    @Test
    void rejectsMismatchedConnection() {
        company("A")
                .run(() -> assertThrows(
                        CmException.class,
                        () -> tx(() -> {
                            context.getBean(ApprovalRepository.class).requireSchema("B");
                            return null;
                        })));
    }

    /** 승인 전 운영 별칭을 보존하고 동일 신청과 결정의 재전송은 한 번만 반영한다. */
    @Test
    void requestKeepsOriginal() throws Exception {
        company("A").call(() -> {
            String id = request();
            assertEquals(id, request());
            mvc.perform(submit("other")).andExpect(status().isForbidden());
            pending(id);
            actor("u2");
            mvc.perform(get(PATH + "/" + id))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andExpect(jsonPath("$.alias").value("new"))
                    .andExpect(jsonPath("$.requester").value("u1"));
            mvc.perform(vote(id, YES))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("APPROVED"));
            assertEquals("new", alias());
            Long version = tx(() -> users.get("u1", false)).getUpdateTime();
            mvc.perform(vote(id, YES)).andExpect(status().isOk());
            mvc.perform(vote(id, NO)).andExpect(status().isForbidden());
            assertEquals(version, tx(() -> users.get("u1", false)).getUpdateTime());
            assertLedger(List.of("REQUESTED", "APPROVED", "APPLIED"));
            return null;
        });
    }
    /** 본인 결정과 직접 수정, 별칭 이외의 필드 혼입, 권한 회수 후 결정은 모두 거부한다. */
    @Test
    void rejectsBypass() throws Exception {
        company("A").call(() -> {
            String id = request();
            mvc.perform(vote(id, YES)).andExpect(status().isForbidden());
            mvc.perform(post(PATH).contentType("application/json").content("""
              {"alias":"new","key":"other","company":"B","userName":"changed"}
              """)).andExpect(status().isBadRequest());
            assertThrows(
                    CmException.class,
                    () -> context.getBean(HrProfileService.class)
                            .change(
                                    login.loginUser(),
                                    HrUser.DTO
                                            .builder()
                                            .oid("u1")
                                            .userAlias("new")
                                            .build(),
                                    false));
            actor("u2");
            when(access.check("u2", "/adm/hr-dept-user")).thenReturn(false);
            mvc.perform(vote(id, YES)).andExpect(status().isForbidden());
            mvc.perform(get(PATH + "/" + id))
                    .andExpect(status().isForbidden())
                    .andExpect(content().string(""));
            actor("u1");
            pending(id);
            return null;
        });
    }
    /** 서로 다른 회사의 같은 사용자 OID로 조회·결정하거나 잘못된 스키마로 신청할 수 없다. */
    @Test
    void isolatesCompany() throws Exception {
        // 두 회사에 같은 사용자 OID를 넣되 결재 이전의 원본으로 B 스키마를 독립 구성한다.
        try (java.sql.Statement statement = keeper.createStatement()) {
            statement.execute("create schema B");
            List<String> tables = new java.util.ArrayList<>();
            try (java.sql.ResultSet rs = keeper.getMetaData().getTables(null, "A", "NOW_%", new String[] {"TABLE"})) {
                while (rs.next()) tables.add(rs.getString("TABLE_NAME"));
            }
            for (String table : tables) statement.execute("create table B." + table + " as select * from A." + table);
        }
        String id = company("A").call(this::request);
        when(login.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("u2").userId("u2").compOid("B").build());
        company("B").call(() -> {
            mvc.perform(get(PATH + "/" + id))
                    .andExpect(status().isForbidden())
                    .andExpect(content().string(""));
            mvc.perform(vote(id, YES)).andExpect(status().isForbidden());
            return null;
        });
        when(login.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("u1").userId("u1").compOid("B").build());
        String second = company("B").call(this::request);
        assertNotEquals(id, second);
        when(login.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("u2").userId("u2").compOid("B").build());
        company("B").call(() -> {
            mvc.perform(vote(second, YES)).andExpect(status().isOk());
            assertEquals("new", alias());
            return null;
        });
        actor("u1");
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("x", null, "A", "B"))
                .call(() -> {
                    mvc.perform(submit("new")).andExpect(status().isForbidden());
                    return null;
                });
        company("A").call(() -> {
            pending(id);
            return null;
        });
    }
    /** 사유 없는 반려는 거부하고 정식 반려는 이력만 남기며 승인으로 뒤집을 수 없다. */
    @Test
    void rejectionLeavesProfileUnchanged() throws Exception {
        company("A").call(() -> {
            String id = request();
            actor("u2");
            mvc.perform(vote(id, NO.replace("확인 필요", " "))).andExpect(status().isForbidden());
            pending(id);
            mvc.perform(vote(id, NO))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("REJECTED"));
            mvc.perform(vote(id, YES)).andExpect(status().isForbidden());
            assertLedger(List.of("REQUESTED", "REJECTED"));
            assertNull(alias());
            assertEquals(
                    "확인 필요",
                    tx(() -> em.createQuery("select a.reason from ApprovalDecisionEntity a", String.class)
                            .getSingleResult()));
            return null;
        });
    }
    /** 실제 HR 쓰기 뒤 예외가 나면 원장과 별칭을 함께 복구하고 같은 결정을 다시 시도할 수 있다. */
    @Test
    void rollsBackTogether() throws Exception {
        company("A").call(() -> {
            String id = request();
            actor("u2");
            afterUserEdit = () -> {
                throw new IllegalStateException("저장 오류");
            };
            ServletException failure = assertThrows(ServletException.class, () -> mvc.perform(vote(id, YES)));
            assertEquals("저장 오류", failure.getCause().getMessage());
            pending(id);
            assertLedger(List.of("REQUESTED"));
            afterUserEdit = () -> {};
            mvc.perform(vote(id, YES)).andExpect(status().isOk());
            assertEquals("new", alias());
            return null;
        });
    }
    /** 신청 후 원본이 변경되면 과거 승인으로 새 프로필을 덮어쓸 수 없다. */
    @Test
    void rejectsStaleProfile() throws Exception {
        company("A").call(() -> {
            String id = request();
            tx(() -> usersService.edit(
                    HrUser.DTO.builder().oid("u1").userName("changed").build()));
            actor("u2");
            mvc.perform(vote(id, YES)).andExpect(status().isForbidden());
            pending(id);
            assertEquals("changed", tx(() -> users.get("u1", false)).getUserName());
            return null;
        });
    }
    /** 같은 요청의 승인과 반려가 경쟁할 때 커밋된 유일한 결정에 맞게 업무 원본을 유지한다. */
    @Test
    void concurrentDecisions() throws Exception {
        String id = company("A").call(this::request);
        actor("u2");
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> yes = pool.submit(() -> race(id, YES, barrier));
            Future<Integer> no = pool.submit(() -> race(id, NO, barrier));
            int approved = yes.get(20, TimeUnit.SECONDS);
            int rejected = no.get(20, TimeUnit.SECONDS);
            assertEquals(List.of(200, 403), List.of(Math.min(approved, rejected), Math.max(approved, rejected)));
            assertEquals(approved == 200 ? "new" : null, alias());
            assertLedger(
                    approved == 200 ? List.of("REQUESTED", "APPROVED", "APPLIED") : List.of("REQUESTED", "REJECTED"));
        }
    }

    private int race(String id, String body, CyclicBarrier barrier) throws Exception {
        barrier.await(10, TimeUnit.SECONDS);
        return company("A")
                .call(() ->
                        mvc.perform(vote(id, body)).andReturn().getResponse().getStatus());
    }
}
