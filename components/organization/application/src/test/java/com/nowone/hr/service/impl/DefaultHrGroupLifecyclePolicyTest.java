package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.service.validator.HrGroupValidator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupLifecyclePolicyTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrGroupRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private HrGroupUserRepository groupUserRepository;

    private DefaultHrGroupService service;

    private CmValidator<ValidTarget<HrGroup.DTO>> hrGroupValidator;

    @BeforeEach
    void setUp() {
        hrGroupValidator = new HrGroupValidator(repository, groupUserRepository);
        service = new DefaultHrGroupService(idGenerator, repository, eventPublisher, hrGroupValidator);
    }

    @Test
    void remove_shouldRejectDeptDeletionWhenChildDeptExists() {
        HrGroup.DTO parentDept = HrGroup.DTO
                .builder()
                .oid("dept-parent")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("dept-parent")).thenReturn(parentDept);
        when(repository.count(any(SearchParam.class))).thenReturn(1L);

        assertThrows(CmException.class, () -> service.remove(parentDept));

        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void remove_shouldRejectDeptDeletionWhenCurrentRepresentativeDeptExists() {
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("dept-1")).thenReturn(dept);
        when(repository.count(any(SearchParam.class))).thenReturn(0L);
        when(groupUserRepository.count(any(SearchParam.class))).thenReturn(1L);

        assertThrows(CmException.class, () -> service.remove(dept));

        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {CmConst.NO, "n"})
    void changeUseYn_shouldRejectDeptDisableWhenCurrentRepresentativeDeptExists(String useYn) {
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("dept-1")).thenReturn(dept);
        when(groupUserRepository.count(any(SearchParam.class))).thenReturn(1L);

        // 공통 상태 변환에서 비활성화로 해석하는 입력이면 같은 정책을 적용한다.
        CmException exception = assertThrows(CmException.class, () -> service.changeUseYn("dept-1", useYn));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        assertEquals("currentRepresentativeDept", exception.getMsgNameId());
        assertArrayEquals(new String[] {"dept-1"}, exception.getMsgArgs());
        verify(repository, never()).list(any(SearchParam.class));
        verify(repository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(repository, never()).edit(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void changeUseYn_shouldRejectDeptTreeDisableWhenDescendantRepresentativeDeptExists() {
        HrGroup.DTO parentDept = HrGroup.DTO
                .builder()
                .oid("dept-parent")
                .groupType(GroupType.DEPT.name())
                .fullPath("/dept-parent")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("dept-parent")).thenReturn(parentDept);
        when(groupUserRepository.count(any(SearchParam.class))).thenReturn(0L, 1L);
        when(repository.list(any(SearchParam.class)))
                .thenReturn(List.of(HrGroup.DTO
                        .builder()
                        .oid("dept-child")
                        .groupType(GroupType.DEPT.name())
                        .fullPath("/dept-parent/dept-child")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build()));

        // 대상 부서는 대표 부서가 아니어도 하위 부서가 대표 부서라면 일괄 변경을 막는다.
        CmException exception = assertThrows(CmException.class, () -> service.changeUseYn("dept-parent", CmConst.NO));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        assertEquals("currentRepresentativeDeptInTree", exception.getMsgNameId());
        assertArrayEquals(new String[] {"dept-parent"}, exception.getMsgArgs());
        verify(repository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(repository, never()).edit(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void changeUseYn_shouldDisableDeptTreeWhenNoRepresentativeDeptExists() {
        HrGroup.DTO parentDept = HrGroup.DTO
                .builder()
                .oid("dept-parent")
                .groupType(GroupType.DEPT.name())
                .fullPath("/dept-parent")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("dept-parent")).thenReturn(parentDept);
        when(groupUserRepository.count(any(SearchParam.class))).thenReturn(0L);
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 대상과 하위에 대표 부서가 없으면 저장 및 변경 이벤트를 유지한다.
        HrGroup.DTO result = service.changeUseYn("dept-parent", CmConst.NO);

        assertEquals(CmConst.ItemStatus.DISABLED, result.getItemStatus());
        verify(repository).changeSelfAndChildrenUseYn("dept-parent", CmConst.NO);
        verify(eventPublisher).publish(any(HrGroup.Event.class));
    }

    @Test
    void remove_shouldRejectVgDeletionWhenGroupUserExists() {
        HrGroup.DTO vg = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .groupType(GroupType.VG.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("vg-1")).thenReturn(vg);
        when(groupUserRepository.count(any(SearchParam.class))).thenReturn(1L);

        assertThrows(CmException.class, () -> service.remove(vg));

        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeUseYn_shouldAllowVgDisableWhenGroupUserExists() {
        HrGroup.DTO vg = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .groupType(GroupType.VG.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.get("vg-1")).thenReturn(vg);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 가상그룹은 소속 사용자 조회 없이 비활성화할 수 있다.
        HrGroup.DTO result = service.changeUseYn("vg-1", CmConst.NO);

        assertEquals(CmConst.ItemStatus.DISABLED, result.getItemStatus());
        verify(repository).changeSelfAndChildrenUseYn("vg-1", CmConst.NO);
        verify(groupUserRepository, never()).count(any(SearchParam.class));
        verify(eventPublisher).publish(any(HrGroup.Event.class));
    }
}
