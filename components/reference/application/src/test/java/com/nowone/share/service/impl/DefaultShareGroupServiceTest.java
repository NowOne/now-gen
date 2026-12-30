package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.ShareGroupRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultShareGroupServiceTest {

    private static final String GROUP_OID = "group";

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private ShareGroupRepository shareGroupRepository;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultShareGroupService service;

    @BeforeEach
    void setUp() {
        service = new DefaultShareGroupService(idGenerator, shareGroupRepository, eventPublisher);
    }

    @Test
    void edit_shouldKeepStructureWhenParentIsOmittedEvenWithDifferentStructureValues() {
        ShareGroup.DTO beforeDTO = existingChild();
        ShareGroup.DTO input = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .fullPath("/ignored")
                .nodeDepth(99)
                .sortOrder(999L)
                .groupName("새 그룹명")
                .groupNote("새 설명")
                .build();

        // 부모 생략은 루트 이동이 아니다. 요청의 경로·깊이·순서도 기존 값으로 덮어쓴다.
        assertEditPreservesStructure(input, beforeDTO);
    }

    @Test
    void edit_shouldAllowExplicitlyUnchangedParent() {
        ShareGroup.DTO beforeDTO = existingChild();
        ShareGroup.DTO input = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .parentOid(beforeDTO.getParentOid())
                .groupName("새 그룹명")
                .build();

        // 같은 부모를 명시하면 구조를 다시 계산하지 않고 일반 필드만 편집한다.
        assertEditPreservesStructure(input, beforeDTO);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void edit_shouldCompareRootRepresentationsButKeepStoredValue(String storedParentOid) {
        ShareGroup.DTO beforeDTO = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .parentOid(storedParentOid)
                .fullPath("/group")
                .nodeDepth(0)
                .sortOrder(7L)
                .build();
        ShareGroup.DTO input = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .parentOid("")
                .groupName("새 루트 이름")
                .build();

        // 루트의 null과 빈 문자열은 비교할 때만 같게 보고 저장된 표현을 보존한다.
        assertEditPreservesStructure(input, beforeDTO);
    }

    @ParameterizedTest
    @ValueSource(strings = {"another-parent", ""})
    void edit_shouldRejectExplicitParentChangeBeforeAnyWrite(String requestedParentOid) {
        when(shareGroupRepository.get(GROUP_OID)).thenReturn(existingChild());
        ShareGroup.DTO input = ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .parentOid(requestedParentOid)
                .build();

        // 다른 부모 또는 루트를 명시한 요청은 일반 편집에서 거절한다.
        CmException exception = assertThrows(CmException.class, () -> service.edit(input));

        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), exception.getErrorId());
        assertArrayEquals(new String[] {"parentOid"}, exception.getMsgArgs());
        assertOnlyReadTarget();
    }

    @Test
    void edit_shouldReportMissingGroupBeforeAnyWrite() {
        ShareGroup.DTO input = ShareGroup.DTO.builder().oid(GROUP_OID).build();

        // 조회 결과가 없으면 기존 oid 미존재 오류를 반환하고 저장이나 이벤트 발행을 하지 않는다.
        CmException exception = assertThrows(CmException.class, () -> service.edit(input));

        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), exception.getErrorId());
        assertArrayEquals(new String[] {"oid"}, exception.getMsgArgs());
        assertOnlyReadTarget();
    }

    private ShareGroup.DTO existingChild() {
        return ShareGroup.DTO
                .builder()
                .oid(GROUP_OID)
                .parentOid("parent")
                .fullPath("/parent/group")
                .nodeDepth(1)
                .sortOrder(5L)
                .groupName("기존 그룹명")
                .build();
    }

    private void assertEditPreservesStructure(ShareGroup.DTO input, ShareGroup.DTO beforeDTO) {
        ShareGroup.DTO savedDTO = beforeDTO.toBuilder()
                .groupName(input.getGroupName())
                .groupNote(input.getGroupNote())
                .build();
        when(shareGroupRepository.get(GROUP_OID)).thenReturn(beforeDTO);
        when(shareGroupRepository.edit(any(ShareGroup.DTO.class))).thenReturn(savedDTO);

        assertSame(savedDTO, service.edit(input));

        // 대상 조회 1회와 저장 1회 뒤에만 기존 상태/저장 결과가 담긴 EDIT 이벤트를 발행한다.
        ArgumentCaptor<ShareGroup.DTO> editCaptor = ArgumentCaptor.forClass(ShareGroup.DTO.class);
        ArgumentCaptor<ShareGroup.Event> eventCaptor = ArgumentCaptor.forClass(ShareGroup.Event.class);
        InOrder order = inOrder(shareGroupRepository, eventPublisher);
        order.verify(shareGroupRepository).get(GROUP_OID);
        order.verify(shareGroupRepository).edit(editCaptor.capture());
        order.verify(eventPublisher).publish(eventCaptor.capture());
        verifyNoMoreInteractions(shareGroupRepository, eventPublisher);

        ShareGroup.DTO editDTO = editCaptor.getValue();
        assertEquals(beforeDTO.getOid(), editDTO.getOid());
        assertEquals(beforeDTO.getParentOid(), editDTO.getParentOid());
        assertEquals(beforeDTO.getFullPath(), editDTO.getFullPath());
        assertEquals(beforeDTO.getNodeDepth(), editDTO.getNodeDepth());
        assertEquals(beforeDTO.getSortOrder(), editDTO.getSortOrder());
        assertEquals(input.getGroupName(), editDTO.getGroupName());
        assertEquals(input.getGroupNote(), editDTO.getGroupNote());

        ShareGroup.Event event = eventCaptor.getValue();
        assertEquals(ShareGroup.Event.EDIT, event.getEventType());
        assertSame(beforeDTO, event.getBeforeDTO());
        assertSame(savedDTO, event.getDto());
    }

    private void assertOnlyReadTarget() {
        verify(shareGroupRepository).get(GROUP_OID);
        verify(shareGroupRepository, never()).edit(any());
        verify(shareGroupRepository, never()).updateChildrenPath(any(), anyInt());
        verifyNoMoreInteractions(shareGroupRepository);
        verifyNoInteractions(eventPublisher);
    }
}
