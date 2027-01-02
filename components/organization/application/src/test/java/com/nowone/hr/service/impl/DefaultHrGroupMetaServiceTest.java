package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.persistence.HrGroupMetaRepository;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.service.validator.HrGroupMetaValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupMetaServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrGroupMetaRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private HrGroupRepository hrGroupRepository;

    private DefaultHrGroupMetaService service;

    private CmValidator<ValidTarget<HrGroupMeta.DTO>> hrGroupMetaValidator =
            new HrGroupMetaValidator(hrGroupRepository);

    /** 그룹은 사용자와 별도로 등록하며, 부분 수정에서도 원래 유형을 검증한다. */
    @Test
    void allowedFields() {
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment()
                .withProperty("ssx.fields.c.schema", "s")
                .withProperty("ssx.fields.c.user.X_LIMIT.type", "INTEGER");
        com.nowone.cm.service.LoggedInfoService login = org.mockito.Mockito.mock();
        when(login.loginUser())
                .thenReturn(com.nowone.cm.dto.CmUserInfo.builder()
                        .oid("a")
                        .compOid("c")
                        .adminYn(true)
                        .build());
        service.fields(new HrFields(env, java.util.Optional.of(login)));
        HrGroupMeta.DTO row = HrGroupMeta.DTO
                .builder()
                .oid("g1")
                .groupOid("g")
                .metaType("X_LIMIT")
                .metaValue("8")
                .build();
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "c", "s"))
                .run(() -> {
                    assertThrows(com.nowone.cm.exception.CmException.class, () -> service.add(row));
                    env.setProperty("ssx.fields.c.group.X_LIMIT.type", "INTEGER");
                    when(repository.add(row)).thenReturn(row);
                    assertSame(row, service.add(row));
                    when(repository.get("g1")).thenReturn(row);
                    assertThrows(
                            com.nowone.cm.exception.CmException.class,
                            () -> service.edit(row.toBuilder()
                                    .metaType(null)
                                    .metaValue("wrong")
                                    .build()));
                    assertThrows(
                            com.nowone.cm.exception.CmException.class,
                            () -> service.edit(
                                    row.toBuilder().metaType("COMMON").build()));
                    verify(repository, never()).edit(any());
                });
    }

    @BeforeEach
    void setUp() {
        service = new DefaultHrGroupMetaService(idGenerator, repository, eventPublisher, hrGroupMetaValidator);
    }

    @Test
    void add_shouldGenerateOidAndPublishAddEvent() {
        HrGroupMeta.DTO input = HrGroupMeta.DTO
                .builder()
                .groupOid("dept-1")
                .metaName("location")
                .build();
        HrGroupMeta.DTO saved = input.toBuilder().oid("generated-meta").build();
        ArgumentCaptor<HrGroupMeta.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupMeta.DTO.class);
        ArgumentCaptor<HrGroupMeta.Event> eventCaptor = ArgumentCaptor.forClass(HrGroupMeta.Event.class);

        when(idGenerator.id()).thenReturn("generated-meta");
        when(repository.add(addCaptor.capture())).thenReturn(saved);

        HrGroupMeta.DTO result = service.add(input);

        assertSame(saved, result);
        assertEquals("generated-meta", addCaptor.getValue().getOid());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrGroupMeta.Event.ADD, eventCaptor.getValue().getEventType());
        assertSame(saved, eventCaptor.getValue().getDto());
        assertSame(addCaptor.getValue(), eventCaptor.getValue().getBeforeDTO());
    }

    @Test
    void edit_shouldPublishEditEventWithBeforeSnapshot() {
        HrGroupMeta.DTO before = HrGroupMeta.DTO
                .builder()
                .oid("meta-1")
                .groupOid("dept-1")
                .metaValue("before")
                .build();
        HrGroupMeta.DTO edit = before.toBuilder().metaValue("after").build();
        HrGroupMeta.DTO saved = edit;
        ArgumentCaptor<HrGroupMeta.Event> eventCaptor = ArgumentCaptor.forClass(HrGroupMeta.Event.class);

        when(repository.get("meta-1")).thenReturn(before);
        when(repository.edit(edit)).thenReturn(saved);

        HrGroupMeta.DTO result = service.edit(edit);

        assertSame(saved, result);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrGroupMeta.Event.EDIT, eventCaptor.getValue().getEventType());
        assertSame(saved, eventCaptor.getValue().getDto());
        assertSame(before, eventCaptor.getValue().getBeforeDTO());
    }

    /** 그룹 메타 삭제 시 요청의 값이 기존 정보를 덮지 않고 원본과 비활성화 결과를 한 번 발행한다. */
    @Test
    void remove_shouldPublishRemoveEventWithDeletedSnapshot() {
        HrGroupMeta.DTO before = HrGroupMeta.DTO
                .builder()
                .oid("meta-1")
                .groupOid("owner")
                .metaValue("original")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupMeta.DTO request = before.toBuilder()
                .groupOid("other")
                .metaValue("ignored")
                .updateUser("actor")
                .build();
        HrGroupMeta.DTO disabled = before.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser("actor")
                .build();
        when(repository.get("meta-1")).thenReturn(before);
        when(repository.edit(any(HrGroupMeta.DTO.class))).thenReturn(disabled);

        HrGroupMeta.DTO result = service.remove(request);

        assertSame(disabled, result);
        ArgumentCaptor<HrGroupMeta.DTO> patch = ArgumentCaptor.forClass(HrGroupMeta.DTO.class);
        verify(repository).edit(patch.capture());
        assertEquals("meta-1", patch.getValue().getOid());
        assertEquals(CmConst.ItemStatus.DISABLED, patch.getValue().getItemStatus());
        assertEquals("actor", patch.getValue().getUpdateUser());
        assertNull(patch.getValue().getGroupOid());
        assertNull(patch.getValue().getMetaValue());
        verify(repository, never()).remove(any(HrGroupMeta.DTO.class));
        ArgumentCaptor<HrGroupMeta.Event> event = ArgumentCaptor.forClass(HrGroupMeta.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrGroupMeta.Event.REMOVE, event.getValue().getEventType());
        assertSame(disabled, event.getValue().getDto());
        assertSame(before, event.getValue().getBeforeDTO());
    }

    /** 존재하지 않는 그룹 메타는 null을 반환하고 저장이나 삭제 이벤트를 만들지 않는다. */
    @Test
    void skipsMissingMetadata() {
        when(repository.get("missing")).thenReturn(null);

        assertNull(service.remove(HrGroupMeta.DTO.builder().oid("missing").build()));

        verify(repository, never()).edit(any(HrGroupMeta.DTO.class));
        verify(repository, never()).remove(any(HrGroupMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroupMeta.Event.class));
    }

    /** 이미 비활성인 그룹 메타를 다시 삭제해도 기존 결과를 돌려주고 재저장하거나 발행하지 않는다. */
    @Test
    void skipsDisabledMetadata() {
        HrGroupMeta.DTO disabled = HrGroupMeta.DTO
                .builder()
                .oid("old")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(repository.get("old")).thenReturn(disabled);

        assertSame(disabled, service.remove(HrGroupMeta.DTO.builder().oid("old").build()));

        verify(repository, never()).edit(any(HrGroupMeta.DTO.class));
        verify(repository, never()).remove(any(HrGroupMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroupMeta.Event.class));
    }

    /** 그룹 메타 상태 저장이 실패하면 예외를 호출자에게 전달하고 삭제 성공 이벤트를 발행하지 않는다. */
    @Test
    void doesNotPublishWhenDisablingFails() {
        HrGroupMeta.DTO before = HrGroupMeta.DTO
                .builder()
                .oid("meta-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(repository.get("meta-1")).thenReturn(before);
        when(repository.edit(any(HrGroupMeta.DTO.class))).thenThrow(new IllegalStateException("저장 실패"));

        assertThrows(IllegalStateException.class, () -> service.remove(before));

        verify(eventPublisher, never()).publish(any(HrGroupMeta.Event.class));
    }
}
