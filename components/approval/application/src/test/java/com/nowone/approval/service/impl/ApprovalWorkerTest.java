package com.nowone.approval.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.approval.inter.ApprovalJobs;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cm.service.NoticeCenter;
import java.util.*;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class ApprovalWorkerTest {
    final ApprovalJobs jobs = mock(ApprovalJobs.class);
    /** 기본 비활성 상태에서 작업을 등록하지 않고 잘못된 매핑은 시작 시 거부한다. */
    @Test
    void disabledAndInvalid() {
        ScheduledTaskRegistrar tasks = new ScheduledTaskRegistrar();
        new ApprovalWorker(jobs, Optional.empty(), Optional.empty(), false, "", 100, 5000, false).configureTasks(tasks);
        assertFalse(tasks.hasTasks());
        for (String config : List.of("", "A=X,A=Y", "A=X,B=x", "A=__NO_SCHEMA__", "A=X,"))
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ApprovalWorker(jobs, Optional.empty(), Optional.empty(), true, config, 50, 5000, false));
        verifyNoInteractions(jobs);
    }
    /** 회사 한 곳의 장애 이후에도 다른 회사는 독립된 요청 문맥과 지정 처리량으로 점검한다. */
    @Test
    void separatesTenants() {
        List<String> calls = new ArrayList<>();
        when(jobs.run(15)).thenAnswer(i -> {
            calls.add(CmScopedHelper.ctx().getCompOid() + "="
                    + CmScopedHelper.ctx().getSchemaId());
            if (calls.size() == 1) throw new IllegalStateException();
            return 0;
        });
        ApprovalWorker worker =
                new ApprovalWorker(jobs, Optional.empty(), Optional.empty(), true, "A=X,B=Y", 15, 5000, false);
        ScheduledTaskRegistrar tasks = new ScheduledTaskRegistrar();
        worker.configureTasks(tasks);
        assertEquals(1, tasks.getFixedDelayTaskList().size());
        tasks.getFixedDelayTaskList().getFirst().getRunnable().run();
        assertEquals(List.of("A=X", "B=Y"), calls);
        assertFalse(CmScopedHelper.CTX.isBound());
    }
    /** 한 회사의 결재 처리가 실패해도 같은 회사 문맥에서 알림을 재전송하고 원래 오류를 관리자 예약에 전달한다. */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void retriesNoticesOnJobFailure(boolean simultaneousFailure) {
        JobScheduler.Managed scheduler = mock(JobScheduler.Managed.class);
        NoticeCenter center = mock(NoticeCenter.class);
        List<BiConsumer<String, Map<String, Integer>>> callbacks = new ArrayList<>();
        when(scheduler.register(any(), any())).thenAnswer(i -> {
            callbacks.add(i.getArgument(1));
            return true;
        });
        IllegalStateException failure = new IllegalStateException("approval");
        IllegalStateException delivery = new IllegalStateException("delivery");
        when(jobs.run(2)).thenThrow(failure);
        when(center.deliverDue(eq("A"), anyLong(), eq(2))).thenAnswer(i -> {
            assertEquals("X", CmScopedHelper.ctx().getSchemaId());
            assertEquals("A", CmScopedHelper.ctx().getCompOid());
            if (simultaneousFailure) throw delivery;
            return 1;
        });
        new ApprovalWorker(jobs, Optional.of(center), Optional.of(scheduler), true, "A=X", 2, 5000, true);
        assertSame(
                failure,
                assertThrows(
                        IllegalStateException.class, () -> callbacks.getFirst().accept("A", Map.of("limit", 2))));
        verify(center).deliverDue(eq("A"), anyLong(), eq(2));
        assertEquals(simultaneousFailure ? List.of(delivery) : List.of(), Arrays.asList(failure.getSuppressed()));
        assertFalse(CmScopedHelper.CTX.isBound());
    }

    /** 실제 연결 스키마를 확인할 수 없는 회사에는 실패 후에도 알림을 전송하지 않는다. */
    @Test
    void blocksDeliveryWithoutVerifiedScope() {
        NoticeCenter center = mock(NoticeCenter.class);
        when(jobs.run(2)).thenThrow(new IllegalStateException());
        doThrow(new SecurityException()).when(jobs).verifyScope();
        new ApprovalWorker(jobs, Optional.of(center), Optional.empty(), true, "A=X", 2, 5000, false).run();
        verify(jobs).verifyScope();
        verifyNoInteractions(center);
        assertFalse(CmScopedHelper.CTX.isBound());
    }

    /** 관리자 예약으로 위임한 경우 기본 작업을 이중 등록하지 않고 타사 호출과 초과 인수를 차단한다. */
    @Test
    void managed() {
        JobScheduler.Managed scheduler = mock(JobScheduler.Managed.class);
        List<BiConsumer<String, Map<String, Integer>>> callbacks = new ArrayList<>();
        when(scheduler.register(any(), any())).thenAnswer(i -> {
            callbacks.add(i.getArgument(1));
            return true;
        });
        ApprovalWorker worker =
                new ApprovalWorker(jobs, Optional.empty(), Optional.of(scheduler), true, "A=X", 12, 5000, true);
        ScheduledTaskRegistrar tasks = new ScheduledTaskRegistrar();
        worker.configureTasks(tasks);
        assertFalse(tasks.hasTasks());
        callbacks.getFirst().accept("A", Map.of("limit", 4));
        assertThrows(IllegalArgumentException.class, () -> callbacks.getFirst().accept("B", Map.of("limit", 4)));
        assertThrows(IllegalArgumentException.class, () -> callbacks.getFirst().accept("A", Map.of("limit", 13)));
        verify(jobs).run(4);
        verifyNoMoreInteractions(jobs);
    }
}
