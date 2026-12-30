package com.nowone.am.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.event.AmRoleSubjectEventListener;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.hr.inter.HrGroupInterService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmRoleSubjectServiceTest {

    @Mock
    private AmRoleSubjectRepository repository;

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private HrGroupInterService hrGroupInterService;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private EventHistoryService eventHistoryService;

    private DefaultAmRoleSubjectService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmRoleSubjectService(idGenerator, repository, hrGroupInterService, eventPublisher);
    }

    @Test
    void add_shouldSetDefaultTime_whenTimeFieldsAreNull() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .build();
        AmRoleSubject.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenReturn(saved);

        service.add(input);

        ArgumentCaptor<AmRoleSubject.DTO> captor = ArgumentCaptor.forClass(AmRoleSubject.DTO.class);
        verify(repository).add(captor.capture());
        AmRoleSubject.DTO passed = captor.getValue();

        assertThat(passed.getStartTime()).isEqualTo(CmConst.Date.START_TIME);
        assertThat(passed.getEndTime()).isEqualTo(CmConst.Date.END_TIME);
    }

    @Test
    void add_shouldNormalizeEndTime_whenEndTimeIsZero() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .startTime(100L)
                .endTime(0L)
                .build();
        AmRoleSubject.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenReturn(saved);

        service.add(input);

        ArgumentCaptor<AmRoleSubject.DTO> captor = ArgumentCaptor.forClass(AmRoleSubject.DTO.class);
        verify(repository).add(captor.capture());
        AmRoleSubject.DTO passed = captor.getValue();

        assertThat(passed.getEndTime()).isEqualTo(CmConst.Date.END_TIME);
    }

    @Test
    void add_shouldThrowException_whenStartTimeAfterEndTime() {
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .startTime(200L)
                .endTime(100L)
                .build();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.add(input);
        });

        assertThat(exception.getMessage()).contains("startTime cannot be greater than endTime");
    }

    /** 이름만 수정할 때 두 시각을 생략하면 저장소에 기존 유효기간을 덮어쓸 값을 보내지 않는다. */
    @Test
    void edit_shouldPreservePeriod_whenBothTimesAreOmitted() {
        AmRoleSubject.DTO existing = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .startTime(100L)
                .endTime(200L)
                .build();
        AmRoleSubject.DTO update =
                AmRoleSubject.DTO.builder().oid("rs-1").subjectName("수정된 이름").build();
        when(repository.get("rs-1")).thenReturn(existing);
        when(repository.edit(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenReturn(existing.toBuilder().subjectName("수정된 이름").build());

        AmRoleSubject.DTO result = service.edit(update);

        ArgumentCaptor<AmRoleSubject.DTO> captor = ArgumentCaptor.forClass(AmRoleSubject.DTO.class);
        verify(repository).edit(captor.capture());
        assertThat(captor.getValue().getSubjectName()).isEqualTo("수정된 이름");
        assertThat(captor.getValue().getStartTime()).isNull();
        assertThat(captor.getValue().getEndTime()).isNull();
        assertThat(result.getStartTime()).isEqualTo(100L);
        assertThat(result.getEndTime()).isEqualTo(200L);
    }

    /** 기존 기간이 있는 역할에 종료 시각 0을 명시하면 즉시 시작과 무기한 종료 값으로 보정한다. */
    @Test
    void edit_shouldNormalizeTimeFields() {
        AmRoleSubject.DTO existing = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .startTime(100L)
                .endTime(200L)
                .build();
        AmRoleSubject.DTO update = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .endTime(0L)
                .build();
        when(repository.get("rs-1")).thenReturn(existing);
        when(repository.edit(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenAnswer(call -> call.getArgument(0));

        service.edit(update);

        ArgumentCaptor<AmRoleSubject.DTO> captor = ArgumentCaptor.forClass(AmRoleSubject.DTO.class);
        verify(repository).edit(captor.capture());
        AmRoleSubject.DTO passed = captor.getValue();

        assertThat(passed.getStartTime()).isEqualTo(CmConst.Date.START_TIME);
        assertThat(passed.getEndTime()).isEqualTo(CmConst.Date.END_TIME);
    }

    @Test
    void add_shouldThrowException_whenSubjectTypeIsNull() {
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectOid("user-1")
                .build();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.add(input);
        });

        assertThat(exception.getMessage()).contains("subjectType is required");
    }

    @Test
    void add_shouldThrowException_whenSubjectTypeIsEmpty() {
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("")
                .subjectOid("user-1")
                .build();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.add(input);
        });

        assertThat(exception.getMessage()).contains("subjectType is required");
    }

    @Test
    void add_shouldThrowException_whenSubjectTypeIsUnknown() {
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("TEAM")
                .subjectOid("user-1")
                .build();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            service.add(input);
        });

        assertThat(exception.getMessage()).contains("Unsupported subjectType");
    }

    @Test
    void add_shouldSucceed_whenSubjectTypeIsUser() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .build();
        AmRoleSubject.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenReturn(saved);

        AmRoleSubject.DTO result = service.add(input);

        assertThat(result).isNotNull();
    }

    @Test
    void add_shouldSucceed_whenSubjectTypeIsGroup() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("GROUP")
                .subjectOid("group-1")
                .build();
        AmRoleSubject.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenReturn(saved);

        AmRoleSubject.DTO result = service.add(input);

        assertThat(result).isNotNull();
    }

    /** 사용자에게 역할을 부여하면 저장 후 발행된 이벤트로 해당 사용자의 권한 캐시를 무효화한다. */
    @Test
    void add_shouldInvalidateAllAuthorityCaches() {
        AmRoleSubject.DTO input = AmRoleSubject.DTO
                .builder()
                .roleOid("role-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .build();
        when(idGenerator.id()).thenReturn("rs-1");
        when(repository.add(org.mockito.ArgumentMatchers.any(AmRoleSubject.DTO.class)))
                .thenAnswer(call -> call.getArgument(0));

        service.add(input);

        ArgumentCaptor<AmRoleSubject.Event> event = ArgumentCaptor.forClass(AmRoleSubject.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertThat(event.getValue().getEventType()).isEqualTo(AmRoleSubject.Event.ADD);
        AmRoleSubjectEventListener listener =
                new AmRoleSubjectEventListener(eventHistoryService, amCacheInvalidationService, service);
        listener.on(event.getValue());
        verify(amCacheInvalidationService).invalidateAllAuthorityCachesByUserOids(List.of("user-1"));
    }
}
