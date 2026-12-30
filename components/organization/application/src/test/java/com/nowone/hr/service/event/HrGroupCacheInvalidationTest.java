package com.nowone.hr.service.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.impl.DefaultHrGroupService;
import com.nowone.hr.service.validator.HrGroupValidator;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class HrGroupCacheInvalidationTest {
    @Mock
    private HrGroupService groups;

    @Mock
    private CmSolidCache<String> cache;

    @Mock
    private ShareEventHistoryInterService history;

    /** 회사 A가 등록한 부서는 요청 종료 후에도 A 목록만 지우고 DTO에 들어온 다른 회사는 건드리지 않는다. */
    @Test
    void invalidatesAddedGroupForPublishingCompany() {
        HrGroup.DTO dto = HrGroup.DTO
                .builder()
                .oid("dept")
                .groupType("DEPT")
                .compOid("wrong")
                .build();
        HrGroup.Event event = new HrGroup.Event(HrGroup.Event.ADD, dto, null, Map.of("compOid", "A"));

        new HrGroupEventListener(groups, cache, history).on(event);

        verify(cache).remove("HR_DEPT_LIST:A");
        verifyNoMoreInteractions(cache);
    }

    /** 회사 A의 부서를 가상그룹으로 변경하면 변경 전후 두 유형만 한 번씩 삭제한다. */
    @Test
    void invalidatesBothGroupTypesInOneCompany() {
        HrGroup.DTO before =
                HrGroup.DTO.builder().oid("group").groupType("DEPT").build();
        HrGroup.DTO after = HrGroup.DTO.builder().oid("group").groupType("VG").build();

        new HrGroupEventListener(groups, cache, history)
                .on(new HrGroup.Event(HrGroup.Event.EDIT, after, before, Map.of("compOid", "A")));

        verify(cache).remove("HR_DEPT_LIST:A");
        verify(cache).remove("HR_VUGROUP_LIST:A");
        verifyNoMoreInteractions(cache);
    }

    /** 요청 회사가 없는 이벤트는 DTO에 회사가 있어도 캐시를 삭제하지 않는다. */
    @Test
    void skipsInvalidationWithoutPublishingCompany() {
        HrGroup.DTO dto =
                HrGroup.DTO.builder().oid("dept").groupType("DEPT").compOid("B").build();

        new HrGroupEventListener(groups, cache, history).on(new HrGroup.Event(HrGroup.Event.ADD, dto));

        verifyNoInteractions(cache);
    }

    /** 등록을 롤백하면 캐시를 유지하고 커밋하면 요청 스코프 종료 후에도 발행 회사의 목록만 지운다. */
    @Test
    void invalidatesOnlyAfterSuccessfulCommit() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            // 비동기 실행기는 제외하고 Spring 트랜잭션 이벤트의 실행 시점만 검증한다.
            context.registerBean(TransactionalEventListenerFactory.class);
            context.registerBean(HrGroupEventListener.class, () -> new HrGroupEventListener(groups, cache, history));
            context.refresh();
            HrGroupService service = registrationService(context);
            DriverManagerDataSource source =
                    new DriverManagerDataSource("jdbc:h2:mem:hr_cache_" + UUID.randomUUID(), "sa", "");
            TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(source));
            Runnable publish = () -> ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                    .run(() -> service.add(HrGroup.DTO
                            .builder()
                            .groupType("VG")
                            .groupId("root")
                            .groupName("Root")
                            .itemStatus("ENABLED")
                            .build()));

            // 두 회사가 공유하는 테스트 캐시에서 실제 remove와 기본 getOrLoad를 연결한다.
            Map<String, String> entries =
                    new HashMap<>(Map.of("HR_VUGROUP_LIST:A", "A-old", "HR_VUGROUP_LIST:B", "B-old"));
            doAnswer(call -> entries.remove(call.getArgument(0, String.class)))
                    .when(cache)
                    .remove(anyString());
            when(cache.get(anyString()))
                    .thenAnswer(call -> Optional.ofNullable(entries.get(call.getArgument(0, String.class))));
            doAnswer(call -> entries.put(call.getArgument(0, String.class), call.getArgument(1, String.class)))
                    .when(cache)
                    .put(anyString(), anyString());
            doCallRealMethod().when(cache).getOrLoad(anyString(), any());

            transactions.executeWithoutResult(status -> {
                publish.run();
                status.setRollbackOnly();
            });
            verifyNoInteractions(cache);
            transactions.executeWithoutResult(status -> {
                publish.run();
                verifyNoInteractions(cache);
            });

            verify(cache).remove("HR_VUGROUP_LIST:A");
            verifyNoMoreInteractions(cache);
            assertEquals(Optional.of("A-new"), cache.getOrLoad("HR_VUGROUP_LIST:A", key -> Optional.of("A-new")));
            assertEquals(Optional.of("B-old"), cache.getOrLoad("HR_VUGROUP_LIST:B", key -> Optional.of("B-new")));
            assertEquals(Map.of("HR_VUGROUP_LIST:A", "A-new", "HR_VUGROUP_LIST:B", "B-old"), entries);
        }
    }

    /** 저장소만 대체해 실제 등록 서비스에서 만든 이벤트를 Spring으로 전달한다. */
    private HrGroupService registrationService(AnnotationConfigApplicationContext context) {
        HrGroupRepository repository = mock(HrGroupRepository.class);
        when(repository.add(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));
        EventPublisher publisher = new EventPublisher() {
            @Override
            public <E extends AbstractEvent<?>> void publish(E event) {
                context.publishEvent(event);
            }
        };
        return new DefaultHrGroupService(
                () -> "generated",
                repository,
                publisher,
                new HrGroupValidator(repository, mock(HrGroupUserRepository.class)));
    }
}
