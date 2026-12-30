package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.graphql.controller.HrGroupMutationGqlController;
import com.nowone.hr.graphql.service.impl.DefaultHrGroupGqlService;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.jpa.HrGroupJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupJPARepository;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.impl.DefaultHrGroupService;
import com.nowone.hr.service.validator.HrGroupValidator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import java.util.function.Supplier;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.support.TransactionTemplate;

/** 관리자 서버를 기동하지 않고 그룹 변경 컨트롤러부터 실제 H2 행까지 감사 정보 전달을 확인한다. */
class HrGroupAuditIntegrationTest {
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final EventPublisher events = mock(EventPublisher.class);
    private final CmRequestContext request = new CmRequestContext("req", "session", "company");
    private EntityManagerFactory factory;
    private EntityManager em;
    private TransactionTemplate transactions;
    private HrGroupMutationGqlController controller;

    /** 각 사례를 새 메모리 DB로 격리하고 등록과 이름 수정에 필요한 실제 서비스와 JPA 저장소를 연결한다. */
    @BeforeEach
    void setUp() {
        factory = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:group_audit_" + UUID.randomUUID())
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(HrGroupEntity.class)
                .buildSessionFactory();
        transactions = new TransactionTemplate(new JpaTransactionManager(factory));
        em = SharedEntityManagerCreator.createSharedEntityManager(factory);
        IdGenerator ids = () -> UUID.randomUUID().toString();
        HrGroupJPARepository jpa = new JpaRepositoryFactory(em).getRepository(HrGroupJPARepository.class);
        HrGroupJPAdapterRepository groups =
                new HrGroupJPAdapterRepository(jpa, em, new ModelMapper(), ids, "", "", "", "");
        HrGroupValidator validator = new HrGroupValidator(groups, mock(HrGroupUserRepository.class));
        DefaultHrGroupService service = new DefaultHrGroupService(ids, groups, events, validator);
        DefaultHrGroupGqlService graphql = new DefaultHrGroupGqlService(service, mock(HrGroupUserService.class));
        controller = new HrGroupMutationGqlController(graphql, logged);
    }

    @AfterEach
    void closeDatabase() {
        if (factory != null) {
            factory.close();
        }
    }

    /** A가 만든 부서와 가상그룹을 B가 수정할 때 C를 지정하거나 생략해도 최초 등록 정보와 소유자는 유지된다. */
    @ParameterizedTest
    @CsvSource({"DEPT,C", "DEPT,", "VG,C", "VG,"})
    void persistsLoginActors(String type, String supplied) {
        login("A");
        tx(() -> controller.add(input("group", type, "기획", supplied), null));
        HrGroupEntity added = read("group");
        assertNotNull(added);
        assertEquals("A", added.getInsertUser());
        assertEquals("A", added.getUpdateUser());
        assertEquals("기획", added.getGroupName());
        assertTrue(added.getInsertTime() > 2L);
        assertTrue(added.getUpdateTime() > 2L);

        login("B");
        tx(() -> controller.edit(input("group", type, "전략", supplied), null));
        HrGroupEntity edited = read("group");
        assertEquals(added.getOid(), edited.getOid());
        assertEquals(type, edited.getGroupType());
        assertEquals("전략", edited.getGroupName());
        assertEquals("owner", edited.getOwnerOid());
        assertEquals("A", edited.getInsertUser());
        assertEquals(added.getInsertTime(), edited.getInsertTime());
        assertEquals("B", edited.getUpdateUser());
        assertTrue(edited.getUpdateTime() > 2L);

        ArgumentCaptor<HrGroup.Event> changes = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(events, times(2)).publish(changes.capture());
        assertEquals(HrGroup.Event.ADD, changes.getAllValues().getFirst().getEventType());
        assertEquals(HrGroup.Event.EDIT, changes.getAllValues().getLast().getEventType());
    }

    /** 유효한 처리자가 없으면 C를 보낸 요청도 새 행을 생성하거나 기존 그룹과 감사 정보를 바꾸거나 이벤트를 발행할 수 없다. */
    @ParameterizedTest
    @ValueSource(strings = {"DEPT", "VG"})
    void rejectsWithoutWriting(String type) {
        login("A");
        tx(() -> controller.add(input("group", type, "기획", null), null));
        HrGroupEntity before = read("group");
        clearInvocations(events);

        when(logged.loginUser()).thenReturn(null);
        rejectChanges(type);
        login(null);
        rejectChanges(type);
        login("");
        rejectChanges(type);
        login("  ");
        rejectChanges(type);

        assertNull(read("new"));
        HrGroupEntity after = read("group");
        assertEquals(before.getGroupName(), after.getGroupName());
        assertEquals(before.getInsertUser(), after.getInsertUser());
        assertEquals(before.getInsertTime(), after.getInsertTime());
        assertEquals(before.getUpdateUser(), after.getUpdateUser());
        assertEquals(before.getUpdateTime(), after.getUpdateTime());
        verifyNoInteractions(events);
    }

    private void rejectChanges(String type) {
        CmException add =
                assertThrows(CmException.class, () -> tx(() -> controller.add(input("new", type, "신규", "C"), null)));
        CmException edit =
                assertThrows(CmException.class, () -> tx(() -> controller.edit(input("group", type, "전략", "C"), null)));
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), add.getErrorId());
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), edit.getErrorId());
    }

    private void login(String oid) {
        when(logged.loginUser()).thenReturn(CmUserInfo.builder().oid(oid).build());
    }

    private HrGroup.Input input(String oid, String type, String name, String supplied) {
        // 서버 시각과 혼동할 수 없는 값을 보내 같은 밀리초 안에 수정되더라도 요청값 사용을 검출한다.
        return HrGroup.Input.builder()
                .oid(oid)
                .groupId(oid)
                .groupType(type)
                .groupName(name)
                .ownerOid("owner")
                .insertUser(supplied)
                .insertTime(1L)
                .updateUser(supplied)
                .updateTime(2L)
                .build();
    }

    private HrGroupEntity read(String oid) {
        // 쓰기 트랜잭션이 종료된 후 새 영속성 컨텍스트에서 실제 행을 읽는다.
        return tx(() -> em.find(HrGroupEntity.class, oid));
    }

    private <T> T tx(Supplier<T> work) {
        return ScopedValue.where(CmScopedHelper.CTX, request).call(() -> transactions.execute(status -> work.get()));
    }
}
