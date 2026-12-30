package com.nowone.web.mvc.spring.event;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.service.HrGroupService;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.share.inter.impl.DefaultShareEventHistoryInterService;
import com.nowone.web.mvc.spring.config.AsyncConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.HrHistoryConfig;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionTemplate;

class RegisteredEventListenerHrFailureTest {

    /** 등록된 HR 네 종류가 모두 실패해도 업무는 커밋되며, 실패 건만 한 번 재전달하면 종류별 한 건이 남는다. */
    @Test
    void detectsWorkerFailuresAndReplaysFailedEventsOnce() throws InterruptedException {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
                HrHistoryConfig.class, AsyncConfig.class, FailureObserver.class)) {
            FailureObserver observer = context.getBean(FailureObserver.class);
            ShareEventHistoryInterService history = context.getBean(ShareEventHistoryInterService.class);
            DefaultShareEventHistoryInterService delegate = context.getBean(DefaultShareEventHistoryInterService.class);
            AtomicBoolean unavailable = new AtomicBoolean(true);
            doAnswer(call -> {
                        if (unavailable.get()) {
                            throw new IllegalStateException("격리 이력 저장 장애");
                        }
                        delegate.addEvent(call.getArgument(0));
                        return null;
                    })
                    .when(history)
                    .addEvent(any());

            HrGroup.DTO group = HrGroup.DTO.builder().oid("vg").groupType("VG").build();
            when(context.getBean(HrGroupService.class).get("vg")).thenReturn(group);
            List<AbstractEvent<?>> events = events();
            TransactionTemplate transaction = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
            SpringEventPublisher publisher = context.getBean(SpringEventPublisher.class);
            JdbcTemplate jdbc = new JdbcTemplate(context.getBean(DataSource.class));
            // 격리 DB의 표식으로 비동기 실패 이후에도 발행 트랜잭션의 결과가 남는지 확인한다.
            jdbc.execute("create table hr_commit_marker (id integer primary key)");
            CmRequestContext request = new CmRequestContext("failed", "session", "A");
            ScopedValue.where(CmScopedHelper.CTX, request)
                    .run(() -> transaction.executeWithoutResult(status -> {
                        jdbc.update("insert into hr_commit_marker values (1)");
                        events.forEach(publisher::publish);
                    }));

            assertThat(observer.failed.await(15, SECONDS)).isTrue();
            assertThat(observer.errors)
                    .hasSize(4)
                    .allSatisfy(error -> assertThat(error)
                            .isInstanceOf(IllegalStateException.class)
                            .hasMessage("격리 이력 저장 장애"));
            assertThat(observer.workers).allMatch(name -> name.startsWith("CmAsync-"));
            assertThat(jdbc.queryForObject("select count(*) from hr_commit_marker", Integer.class))
                    .isOne();
            assertThat(jdbc.queryForObject("select count(*) from now_share_history", Integer.class))
                    .isZero();
            verify(history, times(4)).addEvent(any());
            checkCaches(context, 1);

            // 재전달은 시험이 명시적으로 수행한다. 기존 네 리스너에 자동 재처리를 추가하지 않는다.
            unavailable.set(false);
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("replay", "session", "A"))
                    .run(() -> transaction.executeWithoutResult(status -> events.forEach(publisher::publish)));
            transaction.executeWithoutResult(status -> {
                events.forEach(publisher::publish);
                status.setRollbackOnly();
            });
            ThreadPoolExecutor pool = context.getBean("taskExecutor", ThreadPoolTaskExecutor.class)
                    .getThreadPoolExecutor();
            pool.shutdown();
            assertThat(pool.awaitTermination(15, SECONDS)).isTrue();
            assertThat(observer.errors).hasSize(4);
            verify(history, times(8)).addEvent(any());
            checkCaches(context, 2);
            assertThat(jdbc.queryForList("select target_type from now_share_history", String.class))
                    .containsExactlyInAnyOrder("HrUser", "HrUserMeta", "HrGroup", "HrGroupMeta");
        }
    }

    private List<AbstractEvent<?>> events() {
        Map<String, Object> company = Map.of("compOid", "A");
        return List.of(
                new HrUser.Event(
                        HrUser.Event.EDIT,
                        HrUser.DTO.builder().oid("user").userId("login").build()),
                new HrUserMeta.Event(
                        HrUserMeta.Event.ADD,
                        HrUserMeta.DTO.builder().oid("meta").userOid("owner").build()),
                new HrGroup.Event(
                        HrGroup.Event.ADD,
                        HrGroup.DTO.builder().oid("dept").groupType("DEPT").build(),
                        null,
                        company),
                new HrGroupMeta.Event(
                        HrGroupMeta.Event.ADD,
                        HrGroupMeta.DTO
                                .builder()
                                .oid("group-meta")
                                .groupOid("vg")
                                .build(),
                        null,
                        company));
    }

    private void checkCaches(AnnotationConfigApplicationContext context, int count) {
        CmCache<?> users = context.getBean("hrUserSolidCache", CmCache.class);
        CmCache<?> groups = context.getBean("stringSolidCache", CmCache.class);
        verify(users, times(count)).remove("user");
        verify(users, times(count)).remove("owner");
        verify(context.getBean("idToOidCache", CmCache.class), times(count)).remove("USER:login");
        verify(groups, times(count)).remove("HR_DEPT_LIST:A");
        verify(groups, times(count)).remove("HR_VUGROUP_LIST:A");
        verify(groups, never()).remove("HR_DEPT_LIST:B");
        verify(groups, never()).remove("HR_VUGROUP_LIST:B");
    }

    /** 운영 실행기로 전달된 void 콜백 예외를 시험에서 수집한다. */
    static class FailureObserver implements AsyncConfigurer {
        final CountDownLatch failed = new CountDownLatch(4);
        final Queue<Throwable> errors = new ConcurrentLinkedQueue<>();
        final Queue<String> workers = new ConcurrentLinkedQueue<>();

        @Override
        public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
            return (error, method, params) -> {
                errors.add(error);
                workers.add(Thread.currentThread().getName());
                failed.countDown();
            };
        }
    }
}
