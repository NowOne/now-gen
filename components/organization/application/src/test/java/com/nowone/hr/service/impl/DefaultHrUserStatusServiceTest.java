package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserMetaService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrUserStatusServiceTest {

    @Mock
    private HrUserRepository repository;

    @Mock
    private HrGroupUserService hrGroupUserService;

    @Mock
    private HrUserMetaService hrUserMetaService;

    @Mock
    private HrGroupService hrGroupService;

    private DefaultHrUserStatusService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrUserStatusService(
                repository,
                hrGroupUserService,
                hrUserMetaService,
                hrGroupService,
                org.mockito.Mockito.mock(com.nowone.hr.service.HrUserService.class),
                org.mockito.Mockito.mock(com.nowone.cm.event.EventPublisher.class));
    }

    @Test
    void confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing() {
        // 부서 검증까지 진입하는 실제 입사 대기 직원을 준비한다.
        when(repository.getForUpdate("user-oid-1"))
                .thenReturn(HrUser.DTO
                        .builder()
                        .oid("user-oid-1")
                        .division("EMPLOYEE")
                        .userStatus("INIT")
                        .build());
        assertThrows(CmException.class, () -> service.confirmAdmission("user-oid-1", null, "actor-1"));

        verify(repository, never()).edit(any(HrUser.DTO.class));
    }

    @Test
    void confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent() {
        // 부서 검증까지 진입하는 실제 입사 대기 직원을 준비한다.
        when(repository.getForUpdate("user-oid-1"))
                .thenReturn(HrUser.DTO
                        .builder()
                        .oid("user-oid-1")
                        .division("EMPLOYEE")
                        .userStatus("INIT")
                        .build());
        HrUserMeta.DTO plannedDept = HrUserMeta.DTO
                .builder()
                .oid("meta-oid-1")
                .userOid("user-oid-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("dept-meta-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(hrUserMetaService.listUser("user-oid-1")).thenReturn(List.of(plannedDept));

        assertThrows(CmException.class, () -> service.confirmAdmission("user-oid-1", "dept-payload-1", "actor-1"));

        verify(repository, never()).edit(any(HrUser.DTO.class));
    }

    @Test
    void confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept() {
        // 부서 검증까지 진입하는 실제 입사 대기 직원을 준비한다.
        when(repository.getForUpdate("user-oid-1"))
                .thenReturn(HrUser.DTO
                        .builder()
                        .oid("user-oid-1")
                        .division("EMPLOYEE")
                        .userStatus("INIT")
                        .build());
        HrGroup.DTO inactiveDept = HrGroup.DTO
                .builder()
                .oid("dept-oid-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        when(hrGroupService.get("dept-oid-1")).thenReturn(inactiveDept);

        assertThrows(CmException.class, () -> service.confirmAdmission("user-oid-1", "dept-oid-1", "actor-1"));

        verify(hrGroupService).get("dept-oid-1");
        verify(repository, never()).edit(any(HrUser.DTO.class));
    }

    @Test
    void confirmAdmission_shouldActivateContractorWithoutRepresentativeDepartment() {
        HrUser.DTO initContractor = HrUser.DTO
                .builder()
                .oid("contractor-oid-1")
                .userId("contractor-1")
                .userName("협력자")
                .division("CONTRACTOR")
                .userStatus("INIT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO activeContractor = initContractor.toBuilder()
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser("actor-1")
                .build();
        ArgumentCaptor<HrUser.DTO> editCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);

        when(repository.getForUpdate("contractor-oid-1")).thenReturn(initContractor);
        when(repository.edit(editCaptor.capture())).thenReturn(activeContractor);

        HrUser.DTO result = service.confirmAdmission("contractor-oid-1", null, "actor-1");

        assertSame(activeContractor, result);
        assertEquals("ACTIVE", editCaptor.getValue().getUserStatus());
        assertEquals(CmConst.ItemStatus.ENABLED, editCaptor.getValue().getItemStatus());
        org.junit.jupiter.api.Assertions.assertTrue(editCaptor.getValue().isUse());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
        verify(hrGroupUserService, never()).add(any(HrGroupUser.DTO.class));
    }

    @Test
    void confirmAdmission_shouldNotEnforcePlannedDeptMismatchForContractor() {
        HrUser.DTO initContractor = HrUser.DTO
                .builder()
                .oid("contractor-oid-2")
                .userId("contractor-2")
                .userName("협력자")
                .division("CONTRACTOR")
                .userStatus("INIT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO activeContractor = initContractor.toBuilder()
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .deptOid("dept-payload-1")
                .updateUser("actor-1")
                .build();
        HrUserMeta.DTO plannedDept = HrUserMeta.DTO
                .builder()
                .oid("meta-oid-2")
                .userOid("contractor-oid-2")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("dept-meta-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroup.DTO activePayloadDept = HrGroup.DTO
                .builder()
                .oid("dept-payload-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrGroupUser.DTO> groupUserCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);

        when(repository.getForUpdate("contractor-oid-2")).thenReturn(initContractor);
        when(hrUserMetaService.listUser("contractor-oid-2")).thenReturn(List.of(plannedDept));
        when(hrGroupService.get("dept-payload-1")).thenReturn(activePayloadDept);
        when(repository.edit(any(HrUser.DTO.class))).thenReturn(activeContractor);

        HrUser.DTO result = service.confirmAdmission("contractor-oid-2", "dept-payload-1", "actor-1");

        assertSame(activeContractor, result);
        verify(hrGroupUserService).add(groupUserCaptor.capture());
        assertEquals("contractor-oid-2", groupUserCaptor.getValue().getUserOid());
        assertEquals("dept-payload-1", groupUserCaptor.getValue().getGroupOid());
        assertEquals(CmConst.YES, groupUserCaptor.getValue().getOrgYn());
    }

    @Test
    void confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation() {
        HrUser.DTO initEmployee = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("employee-1")
                .userName("입사자")
                .division("EMPLOYEE")
                .userStatus("INIT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO activeEmployee = initEmployee.toBuilder()
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser("actor-1")
                .build();
        HrGroup.DTO activeDept = HrGroup.DTO
                .builder()
                .oid("dept-oid-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrUser.DTO> editCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);
        ArgumentCaptor<HrGroupUser.DTO> groupUserCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);

        when(repository.getForUpdate("user-oid-1")).thenReturn(initEmployee);
        when(hrGroupService.get("dept-oid-1")).thenReturn(activeDept);
        when(repository.edit(editCaptor.capture())).thenReturn(activeEmployee);

        HrUser.DTO result = service.confirmAdmission("user-oid-1", "dept-oid-1", "actor-1");

        assertSame(activeEmployee, result);
        assertEquals("ACTIVE", editCaptor.getValue().getUserStatus());
        assertEquals(CmConst.ItemStatus.ENABLED, editCaptor.getValue().getItemStatus());
        org.junit.jupiter.api.Assertions.assertTrue(editCaptor.getValue().isUse());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
        verify(hrGroupUserService).add(groupUserCaptor.capture());
        assertEquals("user-oid-1", groupUserCaptor.getValue().getUserOid());
        assertEquals("dept-oid-1", groupUserCaptor.getValue().getGroupOid());
        assertEquals(CmConst.YES, groupUserCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, groupUserCaptor.getValue().getItemStatus());
    }

    /** 예정 부서의 비활성화에 입사 확정 처리자를 사용한다. */
    @Test
    void confirmAdmission_shouldRemovePlannedDeptAfterSuccessfulAdmissionConfirmation() {
        HrUser.DTO initEmployee = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("employee-1")
                .userName("입사자")
                .division("EMPLOYEE")
                .userStatus("INIT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO activeEmployee = initEmployee.toBuilder()
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser("actor-1")
                .build();
        HrGroup.DTO activeDept = HrGroup.DTO
                .builder()
                .oid("dept-oid-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrUserMeta.DTO plannedDept = HrUserMeta.DTO
                .builder()
                .oid("meta-oid-1")
                .userOid("user-oid-1")
                .metaType(HrConst.UserMeta.PLANNED_DEPT)
                .metaValue("dept-oid-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(hrUserMetaService.listUser("user-oid-1")).thenReturn(List.of(plannedDept));
        when(repository.getForUpdate("user-oid-1")).thenReturn(initEmployee);
        when(hrGroupService.get("dept-oid-1")).thenReturn(activeDept);
        when(repository.edit(any(HrUser.DTO.class))).thenReturn(activeEmployee);

        service.confirmAdmission("user-oid-1", "dept-oid-1", "actor-1");

        ArgumentCaptor<HrUserMeta.DTO> meta = ArgumentCaptor.forClass(HrUserMeta.DTO.class);
        verify(hrUserMetaService).remove(meta.capture());
        assertEquals(plannedDept.getOid(), meta.getValue().getOid());
        assertEquals("actor-1", meta.getValue().getUpdateUser());
    }

    /** 이미 같은 부서에 확정된 직원의 재시도는 부서 조회·저장 없이 종료한다. */
    @Test
    void repeatsAdmissionWithoutChanges() {
        HrUser.DTO active = HrUser.DTO
                .builder()
                .oid("u1")
                .division("EMPLOYEE")
                .userStatus("ACTIVE")
                .deptOid("A")
                .build();
        when(repository.getForUpdate("u1")).thenReturn(active);
        assertSame(active, service.confirmAdmission("u1", null, "admin"));
        assertSame(active, service.confirmAdmission("u1", "A", "admin"));
        assertThrows(CmException.class, () -> service.confirmAdmission("u1", "B", "admin"));
        verify(repository, never()).edit(any(HrUser.DTO.class));
        org.mockito.Mockito.verifyNoInteractions(hrUserMetaService, hrGroupUserService, hrGroupService);
    }

    /** 신뢰한 처리자가 없거나 입사 대상이 아니면 부서 조회와 저장을 모두 생략한다. */
    @Test
    void rejectsInvalidAdmissions() {
        assertThrows(CmException.class, () -> service.confirmAdmission("u1", "A", " "));
        for (String division : List.of("SYSTEM", "EXTERNAL", "EMPLOYEE", "CONTRACTOR")) {
            when(repository.getForUpdate("u1"))
                    .thenReturn(HrUser.DTO
                            .builder()
                            .oid("u1")
                            .userStatus(division.equals("EMPLOYEE") || division.equals("CONTRACTOR") ? "OUT" : "INIT")
                            .division(division)
                            .build());
            assertThrows(CmException.class, () -> service.confirmAdmission("u1", "A", "admin"));
        }
        verify(repository, never()).edit(any(HrUser.DTO.class));
        org.mockito.Mockito.verifyNoInteractions(hrUserMetaService, hrGroupUserService, hrGroupService);
    }
}
