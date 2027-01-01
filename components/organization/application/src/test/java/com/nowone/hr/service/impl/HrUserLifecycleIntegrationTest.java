package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.jpa.HrUserMetaJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity;
import com.nowone.hr.persistence.jpa.repository.HrUserMetaJPARepository;
import com.nowone.hr.service.HrContactPolicy;
import com.nowone.hr.service.HrContactVerification;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrUserService;
import com.nowone.hr.service.HrUserStatusService;
import com.nowone.hr.service.validator.HrUserMetaValidator;
import com.nowone.hr.service.validator.HrUserValidator;
import com.nowone.share.inter.ShareCodeInterService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.modelmapper.ModelMapper;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 운영 데이터와 분리된 H2에서 사용자 변경 후 별도 트랜잭션으로 저장 결과를 확인한다. */
class HrUserLifecycleIntegrationTest extends HrGroupUserIntegrationSupport {

    /** 두 관리자가 같은 원본을 읽고 먼저 이름을 저장하면 뒤늦은 무버전 휴직이 이름을 되돌릴 수 없다. */
    @Test
    void preservesConcurrentRename() {
        DefaultHrProfileService profiles = new DefaultHrProfileService(
                users, usersService, new MockEnvironment(), Optional.empty(), Optional.empty());
        CmUserInfo actor = CmUserInfo.builder().oid("admin").compOid("A").build();
        HrUser.DTO request = HrUser.DTO
                .builder()
                .oid("u1")
                .userName("u1")
                .userId("u1")
                .userStatus("LEAVE")
                .build();
        HrUser.DTO original = tx(() -> users.get("u1", false));
        try (ExecutorService writer = Executors.newSingleThreadExecutor()) {
            CmException conflict = assertThrows(
                    CmException.class,
                    () -> tx(() -> {
                        // 현재 영속성 컨텍스트에 이전 행을 남긴 채 별도 트랜잭션이 먼저 커밋한다.
                        assertEquals("u1", users.get("u1", false).getUserName());
                        java.util.concurrent.CompletableFuture.supplyAsync(
                                        () -> tx(() -> usersService.edit(HrUser.DTO
                                                .builder()
                                                .oid("u1")
                                                .userName("new")
                                                .build())),
                                        writer)
                                .orTimeout(10, TimeUnit.SECONDS)
                                .join();
                        return profiles.change(actor, request, true);
                    }));
            assertEquals("UPDATE_CONFLICT", conflict.getErrorId());
        }
        HrUser.DTO versioned =
                request.toBuilder().updateTime(original.getUpdateTime()).build();
        assertThrows(CmException.class, () -> tx(() -> profiles.change(actor, versioned, true)));
        HrUser.DTO saved = tx(() -> users.get("u1", false));
        assertTrue(saved.getUpdateTime() > original.getUpdateTime());
        assertEquals("new", saved.getUserName());
        assertEquals("ACTIVE", saved.getUserStatus());
        assertEquals(
                "LEAVE",
                tx(() -> profiles.change(
                                actor, request.toBuilder().userName("new").build(), true))
                        .getUserStatus());
    }

    /** 참조가 없는 실제 사용자도 삭제를 거부하고 퇴사 처리 없이 그대로 남겨야 한다. */
    @Test
    void rejectsDeletionOfExistingUser() {
        HrUser.DTO target = HrUser.DTO.builder().oid("u1").updateUser("admin").build();

        assertThrows(CmException.class, () -> tx(() -> usersService.remove(target)));

        assertEquals("ACTIVE", tx(() -> users.get("u1", false)).getUserStatus());
    }

    /** 서비스 밖에서 DTO 삭제를 직접 호출해도 사용자 행을 보존한다. */
    @Test
    void rejectsRepositoryDeletion() {
        HrUser.DTO target = HrUser.DTO.builder().oid("u2").build();
        assertThrows(CmException.class, () -> tx(() -> users.remove(target)));
        assertThrows(CmException.class, () -> tx(() -> users.remove("u2")));
        assertEquals("ACTIVE", tx(() -> users.get("u2", false)).getUserStatus());
    }

    /** 소속·메타·합성 로그인 참조가 있는 삭제도 거부하고 세 참조를 모두 보존한다. */
    @Test
    void preservesReferencesOnRejectedDeletion() {
        tx(() -> service.add(membership("dept", "A", "Y", 0, 0)));
        tx(() -> {
            HrUserMetaEntity meta = new HrUserMetaEntity();
            meta.setOid("meta");
            meta.setUserOid("u1");
            meta.setMetaType("NOTE");
            meta.setMetaName("note");
            meta.setMetaValue("keep");
            em.persist(meta);
            // 로그인 모듈의 DB 없이 이 테스트의 H2에만 사용자 OID 참조를 둔다.
            em.createNativeQuery("create table test_login_reference (user_oid varchar(50) primary key)")
                    .executeUpdate();
            em.createNativeQuery("insert into test_login_reference values ('u1')")
                    .executeUpdate();
            return null;
        });

        HrUser.DTO target = HrUser.DTO.builder().oid("u1").build();
        assertThrows(CmException.class, () -> tx(() -> usersService.remove(target)));
        assertEquals("ACTIVE", tx(() -> users.get("u1", false)).getUserStatus());
        assertEquals(1L, active("Y"));
        assertEquals("keep", tx(() -> em.find(HrUserMetaEntity.class, "meta").getMetaValue()));
        assertEquals(
                "u1",
                tx(() -> em.createNativeQuery("select user_oid from test_login_reference")
                        .getSingleResult()));
    }

    /** 기존 직원의 구분만 시스템으로 변경해 입사·대표 부서 검사를 우회할 수 없다. */
    @Test
    void rejectsDivisionChange() {
        HrUser.DTO changed = HrUser.DTO
                .builder()
                .oid("u1")
                .division("SYSTEM")
                .updateUser("manager")
                .build();
        assertThrows(CmException.class, () -> tx(() -> usersService.edit(changed)));
        assertEquals("EMPLOYEE", tx(() -> users.get("u1", false)).getDivision());
    }

    /** 휴직자의 이름만 변경하면서 ENABLED를 보내도 상태와 사용 가능 여부는 유지한다. */
    @Test
    void rejectsItemStatusOverride() {
        tx(() -> {
            HrUserEntity user = em.find(HrUserEntity.class, "u1");
            user.setUserStatus("LEAVE");
            user.setItemStatus("DISABLED");
            return null;
        });
        tx(() -> usersService.edit(HrUser.DTO
                .builder()
                .oid("u1")
                .userName("renamed")
                .itemStatus("ENABLED")
                .updateUser("manager")
                .build()));
        HrUser.DTO stored = tx(() -> users.get("u1", false));
        assertEquals("renamed", stored.getUserName());
        assertEquals("LEAVE", stored.getUserStatus());
        assertEquals("DISABLED", stored.getItemStatus());
    }

    /** 재입사 시 기존 퇴사 이력을 보존하고 새 OID로 입사 절차를 시작한다. */
    @Test
    void preservesOutUserOnRehire() {
        tx(() -> {
            HrUserEntity old = em.find(HrUserEntity.class, "u1");
            old.setUserStatus("OUT");
            old.setItemStatus("DISABLED");
            return null;
        });
        HrUser.DTO fresh = tx(() -> usersService.add(HrUser.DTO
                .builder()
                .userId("fresh")
                .userName("new")
                .division("EMPLOYEE")
                .build()));
        assertNotEquals("u1", fresh.getOid());
        assertEquals("INIT", tx(() -> users.get(fresh.getOid(), false)).getUserStatus());
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
    }

    /** 휴직은 사용을 중단하고 대표를 유지하며, 같은 직원이 복직하면 사용을 재개한다. */
    @Test
    void leaveAndReturn() {
        tx(() -> service.add(membership("dept", "A", "Y", 0, 0)));
        tx(() -> service.add(membership("extra", "B", "N", 100, 200)));
        HrUser.DTO leave = HrUser.DTO
                .builder()
                .oid("u1")
                .userStatus("LEAVE")
                .updateUser("admin")
                .build();
        HrUser.DTO saved = userService.edit(leave);
        assertEquals("DISABLED", saved.getItemStatus());
        assertFalse(saved.isUse());
        assertEquals(1L, active("Y"));
        assertEquals(1L, active("N"));
        HrUser.DTO back =
                userService.edit(leave.toBuilder().userStatus("ACTIVE").build());
        assertEquals("ENABLED", back.getItemStatus());
        assertTrue(back.isUse());
        assertEquals("A", tx(() -> service.get("dept")).getGroupOid());
    }

    @EnableTransactionManagement
    static class TransactionConfig {}

    private AnnotationConfigApplicationContext context;
    private HrUserStatusService statusService;
    private HrUserService userService;
    private Runnable afterMetaRemoval = () -> {};

    /** 업무 호출의 바깥에 테스트 트랜잭션을 두지 않고 실제 서비스의 트랜잭션 경계를 사용한다. */
    @BeforeEach
    void wireServices() {
        IdGenerator ids = () -> UUID.randomUUID().toString();
        HrUserMetaJPAdapterRepository metaRows = new HrUserMetaJPAdapterRepository(
                new JpaRepositoryFactory(em).getRepository(HrUserMetaJPARepository.class), em, new ModelMapper(), ids);
        DefaultHrUserMetaService metas =
                new DefaultHrUserMetaService(
                        ids, metaRows, publisher, new HrUserMetaValidator(mock(HrGroupRepository.class))) {
                    @Override
                    public HrUserMeta.DTO remove(HrUserMeta.DTO dto) {
                        HrUserMeta.DTO removed = super.remove(dto);
                        em.flush();
                        afterMetaRemoval.run();
                        return removed;
                    }
                };
        HrGroupService groups = mock(HrGroupService.class);
        when(groups.get("A"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("A")
                        .groupType("DEPT")
                        .itemStatus("ENABLED")
                        .build());
        when(groups.get("B"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("B")
                        .groupType("DEPT")
                        .itemStatus("ENABLED")
                        .build());
        context = new AnnotationConfigApplicationContext();
        context.register(TransactionConfig.class, DefaultHrUserStatusService.class);
        context.registerBean(JpaTransactionManager.class, () -> new JpaTransactionManager(factory));
        context.registerBean(DefaultHrUserService.class, () -> usersService);
        context.getBeanFactory().registerSingleton("users", users);
        context.getBeanFactory().registerSingleton("groups", groups);
        context.getBeanFactory().registerSingleton("memberships", service);
        context.getBeanFactory().registerSingleton("metadata", metas);
        context.getBeanFactory().registerSingleton("publisher", publisher);
        context.refresh();
        statusService = context.getBean(HrUserStatusService.class);
        userService = context.getBean(HrUserService.class);
        assertTrue(AopUtils.isAopProxy(statusService));
        assertTrue(AopUtils.isAopProxy(userService));
    }

    @AfterEach
    void closeServices() {
        context.close();
    }

    private void prepareAdmission() {
        tx(() -> {
            HrUserEntity user = em.find(HrUserEntity.class, "u1");
            user.setUserStatus("INIT");
            user.setItemStatus("DISABLED");
            user.setInsertUser("creator");
            createMeta("plan", HrConst.UserMeta.PLANNED_DEPT, "ENABLED");
            createMeta("prior", HrConst.UserMeta.PLANNED_DEPT, "DISABLED");
            createMeta("note", "NOTE", "ENABLED");
            return null;
        });
    }

    private void createMeta(String oid, String type, String flag) {
        HrUserMetaEntity meta = new HrUserMetaEntity();
        meta.setOid(oid);
        meta.setUserOid("u1");
        meta.setMetaType(type);
        meta.setMetaName(oid);
        meta.setMetaValue("A");
        meta.setItemStatus(flag);
        em.persist(meta);
    }

    /** 활성 예정 부서만 적용·정리하고 감사 필드와 이전 상태를 커밋 결과와 대조한다. */
    @Test
    void commitsAdmissionOnce() {
        prepareAdmission();
        HrUser.DTO admitted = statusService.confirmAdmission("u1", null, "admin");
        statusService.confirmAdmission("u1", "A", "retry");
        HrUser.DTO stored = tx(() -> users.get("u1", false));
        assertEquals("ACTIVE", stored.getUserStatus());
        assertEquals("ENABLED", stored.getItemStatus());
        assertEquals("A", stored.getDeptOid());
        assertEquals("creator", stored.getInsertUser());
        assertEquals("admin", stored.getUpdateUser());
        assertEquals(stored.getUpdateTime(), admitted.getUpdateTime());
        assertEquals(1L, active("Y"));
        // 재시도해도 처음 확정한 처리자와 예정 부서의 원본 값이 남는다.
        HrUserMetaEntity plan = tx(() -> em.find(HrUserMetaEntity.class, "plan"));
        assertEquals("plan", plan.getOid());
        assertEquals("u1", plan.getUserOid());
        assertEquals(HrConst.UserMeta.PLANNED_DEPT, plan.getMetaType());
        assertEquals("A", plan.getMetaValue());
        assertEquals("DISABLED", plan.getItemStatus());
        assertEquals("admin", plan.getUpdateUser());
        assertEquals(
                "DISABLED", tx(() -> em.find(HrUserMetaEntity.class, "prior").getItemStatus()));
        HrUserMetaEntity note = tx(() -> em.find(HrUserMetaEntity.class, "note"));
        assertEquals("NOTE", note.getMetaType());
        assertEquals("ENABLED", note.getItemStatus());
        assertEquals(1, userEvents.size());
        HrUser.Event change = userEvents.getFirst();
        assertEquals("INIT", change.getBeforeDTO().getUserStatus());
        assertEquals("ACTIVE", change.getDto().getUserStatus());
        assertEquals("admin", change.getDto().getUpdateUser());
        assertEquals(stored.getUpdateTime(), change.getDto().getUpdateTime());
    }

    /** 사용자 갱신이 실행된 후 대표 저장에 실패하더라도 예정 상태를 보존한다. */
    @Test
    void rollsBackRepresentativeFailure() {
        prepareAdmission();
        beforeInsert = () -> {
            assertEquals("ACTIVE", users.get("u1", false).getUserStatus());
            throw new IllegalStateException("대표 저장 중단");
        };
        assertThrows(IllegalStateException.class, () -> statusService.confirmAdmission("u1", "A", "admin"));
        assertAdmissionRestored();
    }

    /** 메타 비활성화를 DB에 반영한 직후 중단해도 입사 변경 전체가 취소된다. */
    @Test
    void rollsBackMetaFailure() {
        prepareAdmission();
        afterMetaRemoval = () -> {
            assertEquals("DISABLED", em.find(HrUserMetaEntity.class, "plan").getItemStatus());
            throw new IllegalStateException("메타 정리 중단");
        };
        assertThrows(IllegalStateException.class, () -> statusService.confirmAdmission("u1", "A", "admin"));
        assertAdmissionRestored();
    }

    private void assertAdmissionRestored() {
        HrUser.DTO stored = tx(() -> users.get("u1", false));
        assertEquals("INIT", stored.getUserStatus());
        assertEquals("DISABLED", stored.getItemStatus());
        assertNull(stored.getDeptOid());
        assertEquals(0L, active("Y"));
        HrUserMetaEntity plan = tx(() -> em.find(HrUserMetaEntity.class, "plan"));
        assertEquals("A", plan.getMetaValue());
        assertEquals("ENABLED", plan.getItemStatus());
        assertEquals(0, userEvents.size());
        assertEquals(0, committed.size());
    }

    /** 동시에 시작한 두 입사 확정은 하나의 대표와 한 번의 변경만 남긴다. */
    @Test
    void concurrentAdmissions() throws Exception {
        prepareAdmission();
        CyclicBarrier barrier = new CyclicBarrier(2);
        java.util.concurrent.Callable<HrUser.DTO> admit = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            return statusService.confirmAdmission("u1", "A", "admin");
        };
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<HrUser.DTO> first = pool.submit(admit);
            Future<HrUser.DTO> second = pool.submit(admit);
            assertEquals("ACTIVE", first.get(15, TimeUnit.SECONDS).getUserStatus());
            assertEquals("ACTIVE", second.get(15, TimeUnit.SECONDS).getUserStatus());
        }
        assertEquals(1L, active("Y"));
        assertEquals(1, userEvents.size());
    }

    /** 직원 복직에는 활성 대표가 필요하며 협력자는 대표 없이도 복직할 수 있다. */
    @Test
    void checksReturnByDivision() {
        HrUser.DTO leave = HrUser.DTO
                .builder()
                .oid("u1")
                .userStatus("LEAVE")
                .updateUser("admin")
                .build();
        userService.edit(leave);
        userService.edit(leave.toBuilder().userId("u1").userName("u1").build());
        assertEquals(1, userEvents.size());
        HrUser.DTO resume = leave.toBuilder().userStatus("ACTIVE").build();
        assertThrows(CmException.class, () -> userService.edit(resume));
        tx(() -> service.add(membership("dept", "A", "Y", 0, 0)));
        tx(() -> {
            em.find(com.nowone.hr.persistence.jpa.entity.HrGroupEntity.class, "A")
                    .setItemStatus("DISABLED");
            return null;
        });
        assertThrows(CmException.class, () -> userService.edit(resume));
        tx(() -> {
            em.find(HrUserEntity.class, "u2").setDivision("CONTRACTOR");
            return null;
        });
        userService.edit(leave.toBuilder().oid("u2").build());
        assertEquals(
                "ACTIVE", userService.edit(resume.toBuilder().oid("u2").build()).getUserStatus());
    }

    /** 일반 수정으로 퇴사해도 대표를 무효화하고 부서와 사용 가능 여부를 함께 해제한다. */
    @Test
    void endsMembershipOnOut() {
        prepareAdmission();
        statusService.confirmAdmission("u1", "A", "admin");
        HrUser.DTO out = userService.edit(outRequest());
        assertEquals("DISABLED", out.getItemStatus());
        assertNull(out.getDeptOid());
        assertEquals(0L, active("Y"));
        assertEquals(0L, active("N"));
        assertEquals(1, committed.size());
        String representative = committed.getFirst().getDto().getOid();
        assertEquals("DISABLED", tx(() -> service.get(representative)).getItemStatus());
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
        statusService.resign("u1", "repeat");
        assertEquals(2, userEvents.size());
        assertEquals("hr", tx(() -> users.get("u1", false)).getUpdateUser());
    }

    private HrUser.DTO outRequest() {
        return HrUser.DTO.builder().oid("u1").userStatus("OUT").updateUser("hr").build();
    }

    /** 선행 트랜잭션이 이미 퇴사한 사용자에게 일반 소속을 다시 등록할 수 없다. */
    @Test
    void rejectsJoiningAfterOut() {
        tx(() -> {
            HrUserEntity user = em.find(HrUserEntity.class, "u1");
            user.setUserStatus("OUT");
            user.setItemStatus("DISABLED");
            return null;
        });
        assertThrows(CmException.class, () -> tx(() -> service.add(membership("late", "A", "N", 1, 0))));
        assertEquals(0L, active("N"));
    }

    /** 퇴사자의 사용자 ID는 원래 이력에 남아 있으므로 재입사 때 중복 사용할 수 없다. */
    @Test
    void rejectsReusedIdentity() {
        statusService.resign("u1", "hr");
        HrUser.DTO rehire = HrUser.DTO
                .builder()
                .division("EMPLOYEE")
                .userId("u1")
                .userName("new")
                .build();
        assertThrows(CmException.class, () -> userService.add(rehire));
        assertThrows(
                CmException.class,
                () -> userService.add(rehire.toBuilder().oid("u1").userId("new").build()));
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
    }

    /** 현재·과거·예약·비활성 관계를 구분하고 유효한 구간만 같은 퇴사 시각으로 종료한다. */
    @Test
    void resignPreservesHistory() {
        long future = CmConst.Date.END_TIME - 1000;
        tx(() -> {
            service.add(membership("old", "A", "N", 1, 100));
            service.add(membership("current", "A", "N", 100, future));
            service.add(membership("future", "A", "N", future, 0));
            service.add(membership("open", "B", "N", 1, 0));
            service.add(membership("disabled", "B", "N", 1, 500).toBuilder()
                    .itemStatus("DISABLED")
                    .build());
            return null;
        });
        long start = DateUtil.currentTime();
        statusService.resign("u1", "hr");
        long end = DateUtil.currentTime();
        HrGroupUser.DTO current = tx(() -> service.get("current"));
        assertTrue(start <= current.getEndTime() && current.getEndTime() <= end);
        assertEquals(current.getEndTime(), tx(() -> service.get("open")).getEndTime());
        assertEquals("ENABLED", current.getItemStatus());
        assertEquals("hr", current.getUpdateUser());
        assertEquals(100L, tx(() -> service.get("old")).getEndTime());
        assertEquals(500L, tx(() -> service.get("disabled")).getEndTime());
        assertEquals("DISABLED", tx(() -> service.get("future")).getItemStatus());
        assertEquals(future, tx(() -> service.get("future")).getStartTime());
        assertEquals(1, userEvents.size());
        assertEquals("ACTIVE", userEvents.getFirst().getBeforeDTO().getUserStatus());
        assertEquals("OUT", userEvents.getFirst().getDto().getUserStatus());
        assertEquals("hr", userEvents.getFirst().getDto().getUpdateUser());
        assertEquals(1, committed.size());
        userService.edit(outRequest());
        assertEquals(1, userEvents.size());
        assertEquals(1, committed.size());
    }

    /** 시작과 종료가 기준 시각과 같을 때 종료된 관계는 보존하고 시작하는 관계만 무효화한다. */
    @Test
    void distinguishesTouchingPeriods() {
        tx(() -> service.add(membership("ends", "A", "N", 100, 200)));
        tx(() -> service.add(membership("begins", "A", "N", 200, 300)));
        tx(() -> service.cleanupForOut("u1", 200L, "hr"));
        assertEquals("ENABLED", tx(() -> service.get("ends")).getItemStatus());
        HrGroupUser.DTO begins = tx(() -> service.get("begins"));
        assertEquals("DISABLED", begins.getItemStatus());
        assertEquals(200L, begins.getStartTime());
        assertEquals(300L, begins.getEndTime());
    }

    /** 사용자 저장 후 실패를 주입하여 이전에 갱신한 대표·일반·예약과 감사 이벤트까지 복구되는지 확인한다. */
    @Test
    void rollsBackOutAfterFlush() {
        prepareAdmission();
        statusService.confirmAdmission("u1", "A", "admin");
        long future = CmConst.Date.END_TIME - 1000;
        tx(() -> service.add(membership("current", "B", "N", 1, future)));
        tx(() -> service.add(membership("reserved", "B", "N", future, 0)));
        afterUserEdit = () -> {
            assertEquals("OUT", users.get("u1", false).getUserStatus());
            assertEquals(0L, active("Y"));
            assertTrue(service.get("current").getEndTime() < future);
            assertEquals("DISABLED", service.get("reserved").getItemStatus());
            throw new IllegalStateException("퇴사 저장 중단");
        };
        IllegalStateException failure =
                assertThrows(IllegalStateException.class, () -> statusService.resign("u1", "hr"));
        assertEquals("퇴사 저장 중단", failure.getMessage());
        HrUser.DTO user = tx(() -> users.get("u1", false));
        assertEquals("ACTIVE", user.getUserStatus());
        assertEquals("ENABLED", user.getItemStatus());
        assertEquals("A", user.getDeptOid());
        assertEquals(1L, active("Y"));
        assertEquals(2L, active("N"));
        assertEquals(future, tx(() -> service.get("current")).getEndTime());
        assertEquals("ENABLED", tx(() -> service.get("reserved")).getItemStatus());
        assertEquals(1, userEvents.size());
        assertEquals(0, committed.size());
    }

    /** 퇴사자에게 활성 대표·일반 소속을 추가하거나 이관·재활성화하는 우회 경로를 막는다. */
    @Test
    void blocksOtherMembershipPaths() {
        tx(() -> service.add(membership("disabled", "A", "N", 1, 0).toBuilder()
                .itemStatus("DISABLED")
                .build()));
        tx(() -> service.add(
                membership("other", "A", "N", 1, 0).toBuilder().userOid("u2").build()));
        statusService.resign("u1", "hr");
        assertThrows(CmException.class, () -> tx(() -> service.add(membership("dept", "A", "Y", 0, 0))));
        assertThrows(
                CmException.class,
                () -> tx(() -> service.edit(HrGroupUser.DTO
                        .builder()
                        .oid("disabled")
                        .itemStatus("ENABLED")
                        .build())));
        assertThrows(
                CmException.class,
                () -> tx(() -> service.edit(
                        HrGroupUser.DTO.builder().oid("other").userOid("u1").build())));
        assertThrows(
                CmException.class,
                () -> tx(() -> {
                    service.addAll(List.of(
                            membership("valid", "B", "N", 1, 0).toBuilder()
                                    .userOid("u2")
                                    .build(),
                            membership("late", "B", "N", 1, 0)));
                    return null;
                }));
        assertNull(tx(() -> service.get("valid")));
        assertEquals("u2", tx(() -> service.get("other")).getUserOid());
        assertEquals("DISABLED", tx(() -> service.get("disabled")).getItemStatus());
    }

    /** 가입이 먼저 잠그면 뒤따르는 퇴사가 신규 소속까지 종료한다. */
    @Test
    void joinThenOut() throws Exception {
        runInOrder(() -> service.add(membership("added", "A", "N", 1, 0)), () -> statusService.resign("u1", "hr"));
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
        assertTrue(tx(() -> service.get("added")).getEndTime() <= DateUtil.currentTime());
    }

    /** 가입 트랜잭션에 기존 ACTIVE가 캐시돼도 먼저 커밋한 퇴사 상태로 검증한다. */
    @Test
    void outThenJoin() throws Exception {
        runInOrder(
                () -> statusService.resign("u1", "hr"),
                () -> assertThrows(CmException.class, () -> service.add(membership("late", "A", "N", 1, 0))));
        assertEquals(0L, active("N"));
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
    }

    private void runInOrder(Runnable first, Runnable second) throws Exception {
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch read = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Boolean> firstResult = pool.submit(() -> tx(() -> {
                users.getForUpdate("u1");
                locked.countDown();
                await(read);
                first.run();
                return true;
            }));
            Future<Boolean> secondResult = pool.submit(() -> tx(() -> {
                await(locked);
                assertEquals("ACTIVE", users.get("u1", false).getUserStatus());
                read.countDown();
                second.run();
                return true;
            }));
            firstResult.get(15, TimeUnit.SECONDS);
            secondResult.get(15, TimeUnit.SECONDS);
        }
    }

    private void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    /** 휴직 재시도 시 같은 사용자와 처리자를 유지하고 연락처 입력만 바꿔 검증한다. */
    private HrUser.DTO.DTOBuilder<?, ?> leaveRequest() {
        return HrUser.DTO
                .builder()
                .oid("u1")
                .userId("u1")
                .userName("u1")
                .userStatus("LEAVE")
                .updateUser("actor");
    }

    /** 저장소 호출과 커밋 후 이벤트를 따로 세어 중복 쓰기와 중복 발행을 모두 확인한다. */
    private void assertSingleEdit(HrUser.DTO first, HrUser.DTO retry) {
        AtomicInteger saves = new AtomicInteger();
        afterUserEdit = saves::incrementAndGet;
        userService.edit(first);
        assertEquals("LEAVE", tx(() -> users.get("u1", false)).getUserStatus());
        assertEquals(1, saves.get());
        assertEquals(1, userEvents.size());

        userService.edit(retry);
        assertAll(() -> assertEquals(1, saves.get(), "저장"), () -> assertEquals(1, userEvents.size(), "커밋 이벤트"));
    }

    /** 클라이언트가 인증 표시를 전송해도 실제 발급 경로가 없는 새 연락처는 미인증으로만 저장한다. */
    @Test
    void ignoresUntrustedContactVerification() {
        HrUser.DTO result = userService.edit(leaveRequest()
                .userEmail("work@example.com")
                .handPhone("01000000000")
                .emailVfYn(CmConst.YES)
                .phoneVfYn(CmConst.YES)
                .build());
        assertEquals(CmConst.NO, result.getEmailVfYn());
        assertEquals(CmConst.NO, result.getPhoneVfYn());
        userService.edit(
                leaveRequest().emailVfYn(CmConst.YES).phoneVfYn(CmConst.YES).build());
        HrUser.DTO saved = tx(() -> users.get("u1", false));
        assertEquals(CmConst.NO, saved.getEmailVfYn());
        assertEquals(CmConst.NO, saved.getPhoneVfYn());
        assertEquals(1, userEvents.size());
    }

    /** 회사가 인증을 요구하면 직접 변경, 만료된 증명, 검증 성공을 실제 H2 저장 결과와 대조한다. */
    @Test
    void changesOnlyAfterContactProof() {
        userService.edit(
                leaveRequest().userStatus("ACTIVE").userEmail("old@example.com").build());
        HrContactVerification provider = mock(HrContactVerification.class);
        HrUserService checked = new DefaultHrUserService(
                () -> UUID.randomUUID().toString(),
                users,
                publisher,
                new HrUserValidator(),
                service,
                Optional.of(provider));
        MockEnvironment environment = new MockEnvironment().withProperty("ssx.profile.A.userEmail.required", "true");
        DefaultHrProfileService profiles =
                new DefaultHrProfileService(users, checked, environment, Optional.empty(), Optional.of(provider));
        CmUserInfo actor =
                CmUserInfo.builder().oid("u1").userId("u1").compOid("A").build();
        String next = "new@example.com";
        HrContactPolicy.Channel channel = HrContactPolicy.Channel.EMAIL;
        assertThrows(
                CmException.class,
                () -> tx(() -> profiles.change(
                        actor, HrUser.DTO.builder().oid("u1").userEmail(next).build(), false)));
        assertThrows(CmException.class, () -> tx(() -> profiles.confirm(actor, channel, next, "ticket", "expired")));
        assertEquals(
                "test:old@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
        when(provider.confirm("A", "u1", channel, next, "ticket", "valid")).thenReturn(true);
        when(provider.assess("u1", channel, next, false)).thenReturn(HrContactPolicy.Decision.VERIFIED);
        tx(() -> profiles.confirm(actor, channel, next, "ticket", "valid"));
        assertEquals(
                "test:new@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
        assertEquals(CmConst.YES, tx(() -> users.get("u1", false)).getEmailVfYn());
    }

    /** 인증된 값은 승인 수단이 없는 환경에서 직접 교체할 수 없다. 같은 요청의 휴직 변경도 남지 않는다. */
    @Test
    void protectsVerifiedContactUntilProof() {
        userService.edit(
                leaveRequest().userStatus("ACTIVE").userEmail("old@example.com").build());
        tx(() -> {
            em.find(HrUserEntity.class, "u1").setEmailVfYn(CmConst.YES);
            return null;
        });
        assertThrows(
                CmException.class,
                () -> userService.edit(leaveRequest()
                        .userEmail("new@example.com")
                        .emailVfYn(CmConst.YES)
                        .build()));
        assertEquals(
                "test:old@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
        assertEquals("ACTIVE", tx(() -> users.get("u1", false)).getUserStatus());
    }

    /** 휴직과 업무 메일 원문을 함께 재전송해도 첫 요청만 저장하고 이벤트를 발행한다. */
    @Test
    void retryWorkEmail() {
        HrUser.DTO request = leaveRequest().userEmail("work@example.com").build();
        assertSingleEdit(request, request);
    }

    /** 개인 메일 원문도 업무 메일과 별개로 비교해 휴직 재시도 시 다시 저장하지 않는다. */
    @Test
    void retryPersonalEmail() {
        HrUser.DTO request = leaveRequest().personalEmail("home@example.com").build();
        assertSingleEdit(request, request);
    }

    /** 휴대전화 원문을 포함한 동일 휴직 요청은 커밋 이벤트를 추가하지 않는다. */
    @Test
    void retryMobilePhone() {
        HrUser.DTO request = leaveRequest().handPhone("01000000000").build();
        assertSingleEdit(request, request);
    }

    /** 자택 전화 원문을 포함한 동일 휴직 요청은 첫 요청에서만 저장한다. */
    @Test
    void retryHomePhone() {
        HrUser.DTO request = leaveRequest().homePhone("0200000000").build();
        assertSingleEdit(request, request);
    }

    /** 연락처를 생략하고 휴직만 재요청하는 기존 동작도 저장과 이벤트를 한 번으로 유지한다. */
    @Test
    void retryStatusOnly() {
        HrUser.DTO request = leaveRequest().build();
        assertSingleEdit(request, request);
    }

    /** 조회 화면에 표시된 마스킹 값을 돌려보내도 원래 메일은 덮어쓰지 않는다. */
    @Test
    void retryMaskedWorkEmail() {
        HrUser.DTO first = leaveRequest().userEmail("work@example.com").build();
        HrUser.DTO retry = leaveRequest().userEmail("w**k@example.com").build();
        assertSingleEdit(first, retry);
        assertEquals(
                "test:work@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
    }

    /** 같은 마스크에 대응하는 두 원문은 실제 변경이므로 두 번째 값과 이벤트도 남겨야 한다. */
    @Test
    void retryWithDifferentEmailUnderSameMask() {
        AtomicInteger saves = new AtomicInteger();
        afterUserEdit = saves::incrementAndGet;
        HrUser.DTO first =
                userService.edit(leaveRequest().userEmail("work@example.com").build());
        HrUser.DTO second =
                userService.edit(leaveRequest().userEmail("walk@example.com").build());
        assertEquals("w**k@example.com", first.getUserEmail());
        assertEquals(first.getUserEmail(), second.getUserEmail());
        assertEquals(2, saves.get());
        assertEquals(2, userEvents.size());
        assertEquals(
                "test:walk@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
    }

    /** 대소문자·공백과 전화 구분 기호만 다른 입력은 저장 시 정규화한 값과 같다. */
    @Test
    void retryNormalizedContacts() {
        HrUser.DTO first = leaveRequest()
                .userEmail("work@example.com")
                .personalEmail("home@example.com")
                .handPhone("01000000000")
                .homePhone("0200000000")
                .build();
        HrUser.DTO retry = leaveRequest()
                .userEmail(" Work@example.com ")
                .personalEmail("HOME@example.com")
                .handPhone("010-0000-0000")
                .homePhone("02-0000-0000")
                .build();
        assertSingleEdit(first, retry);
    }

    /** 이메일의 대소문자·공백과 전화번호 구분 기호가 달라도 동등 검색은 해당 필드의 사용자만 반환한다. */
    @ParameterizedTest(name = "findsUserByNormalizedContact({index})")
    @CsvSource({
        "userEmail, ' Work@Example.com '",
        "personalEmail, HOME@example.com",
        "handPhone, 010-0000-0000",
        "homePhone, 02-0000-0000"
    })
    void findsUserByNormalizedContact(String column, String keyword) {
        userService.edit(HrUser.DTO
                .builder()
                .oid("u1")
                .userEmail("work@example.com")
                .personalEmail("home@example.com")
                .handPhone("01000000000")
                .homePhone("0200000000")
                .build());
        SearchParam query = SearchParam.builder().addColumn(column, keyword).build();

        assertEquals(
                List.of("u1"),
                tx(() ->
                        userService.list(query).stream().map(HrUser.DTO::getOid).toList()));
        SearchParam different =
                SearchParam.builder().addColumn(column, keyword + "1").build();
        assertEquals(List.of(), tx(() -> userService.list(different)));
    }

    /** 이름만 바뀌고 같은 메일을 재전송하면 이름과 이벤트는 갱신하되 기존 암호문은 보존한다. */
    @Test
    void retryEmailWithProfileChange() {
        HrUser.DTO request = leaveRequest().userEmail("work@example.com").build();
        userService.edit(request);
        // 테스트 암호화기는 같은 원문에 같은 값을 반환하므로 재암호화를 감지할 별도 표식을 둔다.
        tx(() -> {
            em.find(HrUserEntity.class, "u1").setUserEmailEnc("previous");
            return null;
        });
        userService.edit(request.toBuilder().userName("renamed").build());
        assertEquals("renamed", tx(() -> users.get("u1", false)).getUserName());
        assertEquals("previous", tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
        assertEquals(2, userEvents.size());
    }

    /** 휴직과 이름 정정을 함께 요청해도 변경한 이름은 보존하고 기존 연락처는 암호화하지 않는다. */
    @Test
    void changesProfileWithStatus() {
        tx(() -> {
            HrUserEntity user = em.find(HrUserEntity.class, "u1");
            user.setUserEmail("a***@example.test");
            user.setUserEmailEnc("original");
            return null;
        });
        HrUser.DTO change = HrUser.DTO
                .builder()
                .oid("u1")
                .userId("u1")
                .userName("changed")
                .userStatus("LEAVE")
                .userEmail("a***@example.test")
                .updateUser("hr")
                .build();
        HrUser.DTO saved = userService.edit(change);
        assertEquals("changed", saved.getUserName());
        assertEquals("DISABLED", saved.getItemStatus());
        assertEquals("original", tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
        userService.edit(change);
        assertEquals(1, userEvents.size());
    }

    /** 업무 메일과 개인 메일을 함께 고치거나 개인 메일만 고칠 때 각각의 입력 원본을 구분한다. */
    @Test
    void separatesEmailFields() {
        HrUser.DTO patch = HrUser.DTO
                .builder()
                .oid("u1")
                .updateUser("admin")
                .userEmail("work@example.com")
                .personalEmail("home@example.com")
                .build();
        userService.edit(patch);
        assertEquals(
                "test:home@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getPersonalEmailEnc()));
        userService.edit(patch.toBuilder()
                .userEmail(null)
                .personalEmail("new@example.com")
                .build());
        assertEquals(
                "test:new@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getPersonalEmailEnc()));
        assertEquals(
                "test:work@example.com",
                tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
    }

    /** 퇴사자의 ID를 수정해 원래 ID를 새 업무 사용자에게 재할당하는 우회를 막는다. */
    @Test
    void retainsOutIdentity() {
        statusService.resign("u1", "hr");
        assertThrows(
                CmException.class,
                () -> userService.edit(HrUser.DTO
                        .builder()
                        .oid("u1")
                        .userId("released")
                        .updateUser("admin")
                        .build()));
        assertEquals("u1", tx(() -> users.get("u1", false)).getUserId());
    }

    /** 다른 계정의 사용자 ID를 퇴사자와 동일하게 고칠 수도 없다. */
    @Test
    void preventsDuplicateOnEdit() {
        statusService.resign("u1", "hr");
        assertThrows(
                CmException.class,
                () -> userService.edit(HrUser.DTO
                        .builder()
                        .oid("u2")
                        .userId("u1")
                        .updateUser("admin")
                        .build()));
        assertEquals("u2", tx(() -> users.get("u2", false)).getUserId());
    }

    /** 유효한 예정 부서가 충돌하면 임의로 한 곳을 확정하거나 메타를 정리하지 않는다. */
    @Test
    void rejectsConflictingPlans() {
        prepareAdmission();
        tx(() -> {
            createMeta("second", HrConst.UserMeta.PLANNED_DEPT, "ENABLED");
            em.find(HrUserMetaEntity.class, "second").setMetaValue("B");
            return null;
        });
        assertThrows(CmException.class, () -> statusService.confirmAdmission("u1", null, "admin"));
        assertAdmissionRestored();
        assertEquals("B", tx(() -> em.find(HrUserMetaEntity.class, "second").getMetaValue()));
    }

    /** 시작 시각이 비어 있는 과거 소속도 종료가 확정된 경우 퇴사를 가로막지 않는다. */
    @Test
    void preservesEndedLegacyPeriod() {
        tx(() -> service.add(membership("legacy", "A", "N", 1, 100)));
        tx(() -> {
            em.find(com.nowone.hr.persistence.jpa.entity.HrGroupUserEntity.class, "legacy")
                    .setStartTime(null);
            return null;
        });
        statusService.resign("u1", "hr");
        assertEquals(100L, tx(() -> service.get("legacy")).getEndTime());
        assertNull(tx(() -> service.get("legacy")).getStartTime());
        assertEquals("OUT", tx(() -> users.get("u1", false)).getUserStatus());
    }

    /** 직위 OID와 상태 값을 별도로 저장한다. 비활성화 이후 유지 요청만 허용하고 다른 사용자의 신규 선택은 거부한다. */
    @Test
    void preservesOldPositionButRejectsStaleSelection() {
        ShareCodeInterService codes = mock(ShareCodeInterService.class);
        HrUserService checked = new DefaultHrUserService(
                () -> UUID.randomUUID().toString(),
                users,
                publisher,
                new HrUserValidator(),
                service,
                Optional.empty(),
                Optional.of(codes));
        HrUser.DTO input = HrUser.DTO
                .builder()
                .oid("u1")
                .positionOid("pos")
                .gradeOid("grade")
                .dutyOid("duty")
                .build();
        tx(() -> checked.edit(input));
        verify(codes).requireSelectable("POSITION", "pos");
        verify(codes).requireSelectable("GRADE", "grade");
        verify(codes).requireSelectable("DUTY", "duty");
        doThrow(new CmException(CmErrorCode.DATA_VALIDATE_ERROR)).when(codes).requireSelectable("POSITION", "pos");
        tx(() -> checked.edit(input.toBuilder().userName("다른 이름").build()));
        HrUser.DTO persisted = tx(() -> users.get("u1", false));
        assertEquals("다른 이름", persisted.getUserName());
        assertEquals("pos", persisted.getPositionOid());
        assertEquals("grade", persisted.getGradeOid());
        assertEquals("duty", persisted.getDutyOid());
        assertEquals("ACTIVE", persisted.getUserStatus());
        assertThrows(
                CmException.class,
                () -> tx(() -> checked.edit(input.toBuilder().oid("u2").build())));
        assertNull(tx(() -> users.get("u2", false)).getPositionOid());
    }

    /** 이메일·전화는 정규화한 동등 조건만 허용한다. 저장용 암호문과 검색용 해시 필드는 직접 비교하지 않는다. */
    @ParameterizedTest(name = "rejectsProtectedSearchColumns({index})")
    @CsvSource({"userEmail,LIKE_BOTH", "handPhone,NOT_EQUAL", "personalEmailEnc,EQUAL", "homePhoneHash,EQUAL"})
    void rejectsProtectedSearchColumns(String field, OpType operator) {
        SearchParam query = SearchParam.builder()
                .addColumn(field, "restricted@example.test", operator)
                .build();
        CmException denied = assertThrows(CmException.class, () -> tx(() -> userService.list(query)));
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), denied.getErrorId());
        assertFalse(String.valueOf(denied.getMessage()).contains("restricted@example.test"));
    }
}
