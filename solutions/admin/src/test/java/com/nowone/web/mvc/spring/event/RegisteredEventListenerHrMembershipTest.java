package com.nowone.web.mvc.spring.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.event.HrGroupUserEventListener;
import com.nowone.hr.service.event.HrGroupUserHistoryStore;
import com.nowone.hr.service.impl.DefaultHrGroupUserService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.share.inter.impl.DefaultShareEventHistoryInterService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.HrHistoryConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.SynchronousAsyncConfig;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** HR 입력은 고정하고, 업무 서비스의 커밋부터 Share의 실제 저장·조회까지 연결한다. */
class RegisteredEventListenerHrMembershipTest {

    private AnnotationConfigApplicationContext context;
    private HrGroupUserService service;
    private HrGroupUserRepository repository;
    private ShareEventHistoryInterService history;
    private JdbcTemplate jdbc;
    private TransactionTemplate transaction;

    @BeforeEach
    void open() {
        context = new AnnotationConfigApplicationContext(
                HrHistoryConfig.class, SynchronousAsyncConfig.class, DefaultHrGroupUserService.class);
        assertThat(context.getBeansOfType(HrGroupUserEventListener.class)).containsOnlyKeys("hrGroupUserEventListener");
        service = context.getBean(HrGroupUserService.class);
        assertThat(AopUtils.isAopProxy(service)).isTrue();
        assertThat(AopUtils.isAopProxy(context.getBean(HrGroupUserHistoryStore.class)))
                .isTrue();
        repository = context.getBean(HrGroupUserRepository.class);
        when(repository.edit(any(HrGroupUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        history = context.getBean(ShareEventHistoryInterService.class);
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        transaction = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
    }

    @AfterEach
    void close() {
        context.close();
    }

    /** 서비스 없이 직접 발행해도 업무 트랜잭션을 커밋한 한 건만 소속 리스너가 기록한다. */
    @Test
    void recordsOnlyCommittedSpringEvent() {
        HrGroupUser.DTO before = relation("future", "N", 300L);
        HrGroupUser.Event event = new HrGroupUser.Event(
                HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED,
                before.toBuilder().itemStatus("DISABLED").build(),
                before,
                Map.of("actorUserOid", "actor", "outTime", 200L));

        context.publishEvent(event);
        transaction.executeWithoutResult(status -> {
            context.publishEvent(event);
            status.setRollbackOnly();
        });
        assertThat(count()).isZero();

        transaction.executeWithoutResult(status -> {
            context.publishEvent(event);
            assertThat(count()).isZero();
        });
        assertThat(count()).isOne();
        assertThat(read(HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED).getTargetKey1())
                .isEqualTo("future");
    }

    /** 같은 OUT 안의 대표 해제와 예약은 각각 다른 요청 순번·버전으로 저장되고 종류별로 조회된다. */
    @Test
    void recordsBothChangesAfterCommit() {
        when(repository.findRepresentativeForUpdate("u")).thenReturn(relation("dept", "Y", 100L));
        reserve();
        CmRequestContext request = new CmRequestContext("req", "session", "company");
        ScopedValue.where(CmScopedHelper.CTX, request)
                .run(() -> transaction.executeWithoutResult(status -> {
                    service.cleanupForOut("u", 200L, "actor");
                    assertThat(count()).isZero();
                }));

        assertThat(count()).isEqualTo(2);
        ShareHistory.DTO department = read(HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE);
        assertThat(department.getTargetKey1()).isEqualTo("group");
        assertThat(department.getTargetKey2()).isNull();
        assertThat(department.getHistAfter()).contains("OUT");
        assertThat(department.getRequestSeq()).isEqualTo(1);
        assertThat(department.getTargetVersion()).isEqualTo(1);
        ShareHistory.DTO reservation = read(HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED);
        assertThat(reservation.getTargetKey1()).isEqualTo("future");
        assertThat(reservation.getTargetKey2()).isEqualTo("group");
        assertThat(reservation.getHistAfter()).contains("DISABLED");
        assertThat(reservation.getRequestSeq()).isEqualTo(2);
        assertThat(reservation.getTargetVersion()).isEqualTo(2);
        assertThat(reservation.getRequestId()).isEqualTo("req");
        assertThat(reservation.getOid()).isNotEqualTo(department.getOid());
    }

    /** 실제 발행 후 업무 트랜잭션을 취소하면 대표 해제와 예약 무효화 이력 모두 0건이다. */
    @Test
    void recordsNothingOnRollback() {
        when(repository.findRepresentativeForUpdate("u")).thenReturn(relation("dept", "Y", 100L));
        reserve();
        transaction.executeWithoutResult(status -> {
            service.cleanupForOut("u", 200L, "actor");
            status.setRollbackOnly();
        });
        assertThat(count()).isZero();
    }

    /** 첫 저장이 실패하면 새 트랜잭션으로 재시도해 실제 예약 이력 한 건만 남긴다. */
    @Test
    void retriesFailedInsert() {
        reserve();
        DefaultShareEventHistoryInterService delegate = context.getBean(DefaultShareEventHistoryInterService.class);
        doThrow(new IllegalStateException("저장 중단"))
                .doAnswer(call -> {
                    delegate.addEvent(call.getArgument(0));
                    return null;
                })
                .when(history)
                .addEvent(any());
        service.cleanupForOut("u", 200L, "actor");

        verify(history, times(2)).addEvent(any());
        assertThat(count()).isOne();
        assertThat(read(HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED).getTargetVersion())
                .isEqualTo(1);
    }

    /** 실제 커밋 직후 연결 오류와 첫 확인 조회 장애가 겹쳐도 같은 기본 키 재시도로 중복을 방지한다. */
    @Test
    void survivesLostCommitResponse() {
        reserve();
        DefaultShareEventHistoryInterService delegate = context.getBean(DefaultShareEventHistoryInterService.class);
        doAnswer(call -> {
                    delegate.addEvent(call.getArgument(0));
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            throw new IllegalStateException("커밋 응답 유실");
                        }
                    });
                    return null;
                })
                .when(history)
                .addEvent(any());
        doThrow(new IllegalStateException("첫 확인 불가"))
                .doAnswer(call -> delegate.listEvent(call.getArgument(0), call.getArgument(1), call.getArgument(2)))
                .when(history)
                .listEvent(any(), any(), any());

        service.cleanupForOut("u", 200L, "actor");

        verify(history, times(2)).addEvent(any());
        assertThat(count()).isOne();
        assertThat(read(HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED).getTargetVersion())
                .isEqualTo(1);
    }

    private void reserve() {
        when(repository.findActiveAdditionalForUpdate("u")).thenReturn(List.of(relation("future", "N", 300L)));
    }

    private HrGroupUser.DTO relation(String oid, String orgYn, Long start) {
        return HrGroupUser.DTO
                .builder()
                .oid(oid)
                .orgYn(orgYn)
                .groupOid("group")
                .userOid("u")
                .itemStatus("ENABLED")
                .startTime(start)
                .endTime(500L)
                .build();
    }

    private ShareHistory.DTO read(String action) {
        List<ShareHistory.DTO> rows = history.listEvent("HrGroupUser", "u", action);
        assertThat(rows).hasSize(1);
        ShareHistory.DTO row = rows.getFirst();
        assertThat(row.getActionType()).isEqualTo(action);
        assertThat(row.getTargetOid()).isEqualTo("u");
        assertThat(row.getActorUserOid()).isEqualTo("actor");
        assertThat(row.getHistChecksum()).isNotBlank();
        return row;
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from now_share_history", Integer.class);
    }
}
