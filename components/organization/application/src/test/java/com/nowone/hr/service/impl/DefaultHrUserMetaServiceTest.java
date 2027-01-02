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
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrUserMetaRepository;
import com.nowone.hr.service.validator.HrUserMetaValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrUserMetaServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrUserMetaRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private HrGroupRepository hrGroupRepository;

    private DefaultHrUserMetaService service;

    /** 허용 목록·로그인·회사와 스키마를 대조하고 검토한 근무지만 정적 속성으로 읽는다. */
    @Test
    void allowedFields() {
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment()
                .withProperty("ssx.fields.c.schema", "s")
                .withProperty("ssx.fields.c.user.X_OFFICE.type", "TEXT");
        com.nowone.cm.service.LoggedInfoService login = org.mockito.Mockito.mock();
        com.nowone.cm.dto.CmUserInfo admin = com.nowone.cm.dto.CmUserInfo.builder()
                .oid("a")
                .compOid("c")
                .adminYn(true)
                .build();
        HrFields fields = new HrFields(env, java.util.Optional.of(login));
        service.fields(fields);
        HrUserMeta.DTO row = HrUserMeta.DTO
                .builder()
                .oid("u1")
                .userOid("u")
                .metaType("X_OFFICE")
                .metaValue("서울")
                .build();
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "c", "s"))
                .run(() -> {
                    when(login.loginUser())
                            .thenReturn(
                                    admin.toBuilder().adminYn(false).build(),
                                    admin.toBuilder().compOid("other").build(),
                                    admin);
                    assertThrows(CmException.class, () -> service.add(row));
                    assertThrows(CmException.class, () -> service.add(row));
                    assertThrows(
                            CmException.class,
                            () -> service.add(
                                    row.toBuilder().metaType("X_MISSING").build()));
                    assertThrows(
                            CmException.class,
                            () -> service.add(
                                    row.toBuilder().metaType("unknown").build()));
                    verify(repository, never()).add(any());
                    when(repository.add(row)).thenReturn(row);
                    assertSame(row, service.add(row));
                    assertThrows(CmException.class, () -> fields.workplace(row));
                    env.setProperty("ssx.fields.c.user.X_OFFICE.reviewed", "true");
                    assertEquals("서울", fields.workplace(row).office());
                    assertEquals("서울", row.getMetaValue());
                    env.setProperty("ssx.fields.c.schema", "other");
                    assertThrows(CmException.class, () -> fields.workplace(row));
                });
    }

    @BeforeEach
    void setUp() {
        // Mockito가 부서 저장소를 준비한 뒤 실제 검증기에 연결한다.
        HrUserMetaValidator hrUserMetaValidator = new HrUserMetaValidator(hrGroupRepository);
        service = new DefaultHrUserMetaService(idGenerator, repository, eventPublisher, hrUserMetaValidator);
    }

    /** 존재하지 않는 예정 부서를 지정하면 등록과 발행을 모두 거부한다. */
    @Test
    void add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("missing-dept")
                .build();

        when(hrGroupRepository.get("missing-dept")).thenReturn(null);

        CmException error = assertThrows(CmException.class, () -> service.add(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(hrGroupRepository).get("missing-dept");
        verify(repository, never()).add(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 존재하지 않는 예정 부서로 수정하면 기존 메타 조회 전 거부한다. */
    @Test
    void edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .userOid("user-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("missing-dept")
                .build();

        when(hrGroupRepository.get("missing-dept")).thenReturn(null);

        CmException error = assertThrows(CmException.class, () -> service.edit(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(hrGroupRepository).get("missing-dept");
        verify(repository, never()).get("meta-1");
        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 유형 없이 값만 바꿔도 저장된 예정·관리 부서 유형을 적용해 없는 부서로의 변경과 발행을 거부한다. */
    @ParameterizedTest
    @ValueSource(strings = {HrConst.UserMeta.PLANNED_DEPT, HrConst.UserMeta.MANAGEMENT_DEPT})
    void rejectsMissingDepartmentOnValueOnlyEdit(String metaType) {
        HrUserMeta.DTO before = HrUserMeta.DTO
                .builder()
                .oid("meta")
                .metaType(metaType)
                .metaValue("dept")
                .build();
        when(repository.get("meta")).thenReturn(before);
        HrUserMeta.DTO patch =
                HrUserMeta.DTO.builder().oid("meta").metaValue("missing").build();

        CmException error = assertThrows(CmException.class, () -> service.edit(patch));

        assertEquals(metaType, error.getMsgNameId());
        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 예정 부서가 폐지된 뒤 상태만 활성으로 되돌리면 저장된 참조를 다시 검사하고 발행 없이 거부한다. */
    @Test
    void rejectsReactivatingPlanWithClosedDepartment() {
        HrUserMeta.DTO before = HrUserMeta.DTO
                .builder()
                .oid("plan")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("closed")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(repository.get("plan")).thenReturn(before);
        when(hrGroupRepository.get("closed"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("closed")
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.DISABLED)
                        .build());
        HrUserMeta.DTO patch = HrUserMeta.DTO
                .builder()
                .oid("plan")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        CmException error = assertThrows(CmException.class, () -> service.edit(patch));

        assertEquals(HrConst.UserMeta.PLANNED_DEPT, error.getMsgNameId());
        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 유형을 생략하고 활성 부서로 바꿀 때는 값만 저장하고 변경 전후 부서를 이벤트로 구분한다. */
    @Test
    void editsOnlyValueForActiveDepartment() {
        HrUserMeta.DTO before = HrUserMeta.DTO
                .builder()
                .oid("plan")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("old")
                .build();
        HrUserMeta.DTO patch =
                HrUserMeta.DTO.builder().oid("plan").metaValue("new").build();
        HrUserMeta.DTO saved = before.toBuilder().metaValue("new").build();
        when(repository.get("plan")).thenReturn(before);
        when(hrGroupRepository.get("new"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("new")
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(repository.edit(any(HrUserMeta.DTO.class))).thenReturn(saved);

        assertSame(saved, service.edit(patch));

        ArgumentCaptor<HrUserMeta.DTO> change = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        verify(repository).edit(change.capture());
        assertNull(change.getValue().getMetaType());
        assertEquals("new", change.getValue().getMetaValue());
        ArgumentCaptor<HrUserMeta.Event> event = ArgumentCaptor.forClass(HrUserMeta.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrUserMeta.Event.EDIT, event.getValue().getEventType());
        assertSame(before, event.getValue().getBeforeDTO());
        assertSame(saved, event.getValue().getDto());
    }

    /** 활성 가상그룹도 예정 부서로 지정할 수 없으므로 저장과 발행을 차단한다. */
    @Test
    void add_shouldRejectPlannedDeptOidWhenGroupIsNotDept() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("vg-1")
                .build();
        HrGroup.DTO virtualGroup = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .groupType("VG")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(hrGroupRepository.get("vg-1")).thenReturn(virtualGroup);

        CmException error = assertThrows(CmException.class, () -> service.add(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(repository, never()).add(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 비활성 부서를 예정 부서로 등록해도 저장과 발행이 없어야 한다. */
    @Test
    void add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("dept-1")
                .build();
        HrGroup.DTO inactiveDept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        when(hrGroupRepository.get("dept-1")).thenReturn(inactiveDept);

        CmException error = assertThrows(CmException.class, () -> service.add(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(repository, never()).add(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 활성 부서를 예정 부서로 지정하면 새 메타에 식별자를 부여하고 등록을 발행한다. */
    @Test
    void add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("dept-1")
                .build();
        HrGroup.DTO activeDept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrUserMeta.DTO> addCaptor = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        ArgumentCaptor<HrUserMeta.Event> eventCaptor = ArgumentCaptor.forClass(HrUserMeta.Event.class);

        when(hrGroupRepository.get("dept-1")).thenReturn(activeDept);
        when(idGenerator.id()).thenReturn("generated-meta");
        when(repository.add(addCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        HrUserMeta.DTO result = service.add(input);

        assertSame(addCaptor.getValue(), result);
        assertEquals("generated-meta", addCaptor.getValue().getOid());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrUserMeta.Event.ADD, eventCaptor.getValue().getEventType());
    }

    /** 없는 관리 책임 부서를 지정하면 등록과 발행을 거부한다. */
    @Test
    void add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.MANAGEMENT_DEPT)
                .metaValue("missing-dept")
                .build();

        when(hrGroupRepository.get("missing-dept")).thenReturn(null);

        CmException error = assertThrows(CmException.class, () -> service.add(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(hrGroupRepository).get("missing-dept");
        verify(repository, never()).add(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 활성 관리 책임 부서는 식별자와 등록 이벤트를 남긴다. */
    @Test
    void add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.MANAGEMENT_DEPT)
                .metaValue("dept-1")
                .build();
        HrGroup.DTO activeDept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrUserMeta.DTO> addCaptor = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        ArgumentCaptor<HrUserMeta.Event> eventCaptor = ArgumentCaptor.forClass(HrUserMeta.Event.class);

        when(hrGroupRepository.get("dept-1")).thenReturn(activeDept);
        when(idGenerator.id()).thenReturn("generated-meta");
        when(repository.add(addCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        HrUserMeta.DTO result = service.add(input);

        assertSame(addCaptor.getValue(), result);
        assertEquals("generated-meta", addCaptor.getValue().getOid());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrUserMeta.Event.ADD, eventCaptor.getValue().getEventType());
    }

    /** 관리 책임 부서가 없으면 기존 메타를 읽거나 수정하기 전에 거부한다. */
    @Test
    void edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .userOid("user-1")
                .metaType(HrConst.UserMeta.MANAGEMENT_DEPT)
                .metaValue("missing-dept")
                .build();

        when(hrGroupRepository.get("missing-dept")).thenReturn(null);

        CmException error = assertThrows(CmException.class, () -> service.edit(input));
        assertEquals(input.getMetaType(), error.getMsgNameId());

        verify(hrGroupRepository).get("missing-dept");
        verify(repository, never()).get("meta-1");
        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 관리 책임 부서에도 예정 부서와 같은 유형·활성 검사를 적용하고 잘못된 참조는 저장하지 않는다. */
    @ParameterizedTest
    @CsvSource({"VG,ENABLED", "DEPT,DISABLED"})
    void rejectsInvalidManagementDepartment(String type, String status) {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType(HrConst.UserMeta.MANAGEMENT_DEPT)
                .metaValue("group-1")
                .build();
        HrGroup.DTO group = HrGroup.DTO
                .builder()
                .oid("group-1")
                .groupType(type)
                .itemStatus(status)
                .build();
        when(hrGroupRepository.get("group-1")).thenReturn(group);

        CmException error = assertThrows(CmException.class, () -> service.add(input));

        assertEquals(HrConst.UserMeta.MANAGEMENT_DEPT, error.getMsgNameId());
        verify(repository, never()).add(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    @Test
    void add_shouldAllowNonCoreMetaTypeWithoutDepartmentValidation() {
        HrUserMeta.DTO input = HrUserMeta.DTO
                .builder()
                .userOid("user-1")
                .metaType("COMMON")
                .metaValue("free-value")
                .build();
        ArgumentCaptor<HrUserMeta.DTO> addCaptor = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        ArgumentCaptor<HrUserMeta.Event> eventCaptor = ArgumentCaptor.forClass(HrUserMeta.Event.class);

        when(idGenerator.id()).thenReturn("generated-meta");
        when(repository.add(addCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        HrUserMeta.DTO result = service.add(input);

        assertSame(addCaptor.getValue(), result);
        assertEquals("generated-meta", addCaptor.getValue().getOid());
        verify(hrGroupRepository, never()).get(any());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrUserMeta.Event.ADD, eventCaptor.getValue().getEventType());
    }

    /** 사용자 메타 삭제 시 요청의 값이 기존 정보를 덮지 않고 원본과 비활성화 결과를 한 번 발행한다. */
    @Test
    void remove_shouldPublishRemoveEventWithDeletedSnapshot() {
        HrUserMeta.DTO before = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .userOid("owner")
                .metaValue("original")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrUserMeta.DTO request = before.toBuilder()
                .userOid("other")
                .metaValue("ignored")
                .updateUser("actor")
                .build();
        HrUserMeta.DTO disabled = before.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser("actor")
                .build();
        when(repository.get("meta-1")).thenReturn(before);
        when(repository.edit(any(HrUserMeta.DTO.class))).thenReturn(disabled);

        HrUserMeta.DTO result = service.remove(request);

        assertSame(disabled, result);
        ArgumentCaptor<HrUserMeta.DTO> patch = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        verify(repository).edit(patch.capture());
        assertEquals("meta-1", patch.getValue().getOid());
        assertEquals(CmConst.ItemStatus.DISABLED, patch.getValue().getItemStatus());
        assertEquals("actor", patch.getValue().getUpdateUser());
        assertNull(patch.getValue().getUserOid());
        assertNull(patch.getValue().getMetaValue());
        verify(repository, never()).remove(any(HrUserMeta.DTO.class));
        ArgumentCaptor<HrUserMeta.Event> event = ArgumentCaptor.forClass(HrUserMeta.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrUserMeta.Event.REMOVE, event.getValue().getEventType());
        assertSame(disabled, event.getValue().getDto());
        assertSame(before, event.getValue().getBeforeDTO());
    }

    /** 존재하지 않는 사용자 메타는 null을 반환하고 저장이나 삭제 이벤트를 만들지 않는다. */
    @Test
    void skipsMissingMetadata() {
        when(repository.get("missing")).thenReturn(null);

        assertNull(service.remove(HrUserMeta.DTO.builder().oid("missing").build()));

        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(repository, never()).remove(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 이미 비활성인 사용자 메타를 다시 삭제해도 기존 결과를 돌려주고 재저장하거나 발행하지 않는다. */
    @Test
    void skipsDisabledMetadata() {
        HrUserMeta.DTO disabled = HrUserMeta.DTO
                .builder()
                .oid("old")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(repository.get("old")).thenReturn(disabled);

        assertSame(disabled, service.remove(HrUserMeta.DTO.builder().oid("old").build()));

        verify(repository, never()).edit(any(HrUserMeta.DTO.class));
        verify(repository, never()).remove(any(HrUserMeta.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }

    /** 사용자 메타 상태 저장이 실패하면 예외를 호출자에게 전달하고 삭제 성공 이벤트를 발행하지 않는다. */
    @Test
    void doesNotPublishWhenDisablingFails() {
        HrUserMeta.DTO before = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(repository.get("meta-1")).thenReturn(before);
        when(repository.edit(any(HrUserMeta.DTO.class))).thenThrow(new IllegalStateException("저장 실패"));

        assertThrows(IllegalStateException.class, () -> service.remove(before));

        verify(eventPublisher, never()).publish(any(HrUserMeta.Event.class));
    }
}
