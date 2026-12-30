package com.nowone.cm.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmmTree;
import com.nowone.cm.persistence.CmTreeRepository;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AbstractTreeServiceTest {

    private static final String NODE_OID = "node";

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private CmTreeRepository<CmmTree.DTO, String> cmTreeRepository;

    @Mock
    private Consumer<CmmTree.DTO> onBefore;

    @Mock
    private BiConsumer<CmmTree.DTO, CmmTree.DTO> onAfter;

    private TestTreeService service;

    @BeforeEach
    void setUp() {
        service = new TestTreeService(idGenerator, cmTreeRepository);
    }

    @Test
    void processChangeUseYn_shouldStopBeforeAnyWriteWhenValidationRejectsChange() {
        CmmTree.DTO beforeDTO = stubExistingNode(CmConst.ItemStatus.ENABLED);
        IllegalStateException rejection = new IllegalStateException("비활성화 거부");
        doThrow(rejection).when(onBefore).accept(beforeDTO);

        // 사전 검증이 실패하면 하위 상태 갱신, 대상 저장, 후처리를 모두 건너뛴다.
        assertSame(
                rejection,
                assertThrows(
                        IllegalStateException.class,
                        () -> service.processChangeUseYn(NODE_OID, CmConst.NO, onBefore, onAfter)));
        verifyNoWritesOrAfterCallback();
    }

    @Test
    void processChangeUseYn_shouldValidateThenWriteAndCallAfterWithSavedDto() {
        CmmTree.DTO beforeDTO = stubExistingNode(CmConst.ItemStatus.ENABLED);
        CmmTree.DTO savedDTO =
                beforeDTO.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build();
        when(cmTreeRepository.edit(any(CmmTree.DTO.class))).thenReturn(savedDTO);

        assertSame(savedDTO, service.processChangeUseYn(NODE_OID, CmConst.NO, onBefore, onAfter));

        // 후처리는 저장 결과와 원본을 받으며, 사전 검증은 모든 쓰기보다 먼저 실행된다.
        ArgumentCaptor<CmmTree.DTO> editCaptor = ArgumentCaptor.forClass(CmmTree.DTO.class);
        InOrder order = inOrder(onBefore, cmTreeRepository, onAfter);
        order.verify(onBefore).accept(beforeDTO);
        order.verify(cmTreeRepository).changeSelfAndChildrenUseYn(NODE_OID, CmConst.NO);
        order.verify(cmTreeRepository).edit(editCaptor.capture());
        order.verify(onAfter).accept(savedDTO, beforeDTO);
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
    }

    @Test
    void processChangeUseYn_shouldNotCallAfterWhenEditFails() {
        stubExistingNode(CmConst.ItemStatus.ENABLED);
        IllegalStateException failure = new IllegalStateException("저장 실패");
        when(cmTreeRepository.edit(any(CmmTree.DTO.class))).thenThrow(failure);

        // 저장에서 예외가 발생하면 후처리로 성공을 알리지 않는다.
        assertSame(
                failure,
                assertThrows(
                        IllegalStateException.class,
                        () -> service.processChangeUseYn(NODE_OID, CmConst.NO, onBefore, onAfter)));
        verifyNoInteractions(onAfter);
    }

    @Test
    void processChangeUseYn_shouldKeepLegacyOverloadWorkingWithoutValidation() {
        CmmTree.DTO beforeDTO = stubExistingNode(CmConst.ItemStatus.ENABLED);
        when(cmTreeRepository.edit(any(CmmTree.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 기존 3인자 호출은 사전 검증 없이 저장 후 콜백을 호출한다.
        CmmTree.DTO result = service.processChangeUseYn(NODE_OID, CmConst.NO, onAfter);

        assertEquals(CmConst.ItemStatus.DISABLED, result.getItemStatus());
        verify(cmTreeRepository).changeSelfAndChildrenUseYn(NODE_OID, CmConst.NO);
        verify(onAfter).accept(result, beforeDTO);
    }

    @Test
    void processChangeUseYn_shouldSkipCallbacksWhenNodeDoesNotExist() {
        // 조회에서 대상이 없으면 검증 없이 null을 반환한다.
        assertNull(service.processChangeUseYn(NODE_OID, CmConst.NO, onBefore, onAfter));

        verifyNoInteractions(onBefore);
        verifyNoWritesOrAfterCallback();
    }

    @Test
    void processChangeUseYn_shouldSkipCallbacksForNullOrAlreadySetStatus() {
        CmmTree.DTO beforeDTO = stubExistingNode(CmConst.ItemStatus.ENABLED);

        // 입력을 생략하거나 같은 상태를 요청하면 기존 인스턴스를 그대로 반환한다.
        assertSame(beforeDTO, service.processChangeUseYn(NODE_OID, null, onBefore, onAfter));
        assertSame(beforeDTO, service.processChangeUseYn(NODE_OID, CmConst.YES, onBefore, onAfter));

        verifyNoInteractions(onBefore);
        verifyNoWritesOrAfterCallback();
    }

    @Test
    void processChangeUseYn_shouldSkipWritesAndAfterCallbackWhenParentIsDisabled() {
        CmmTree.DTO beforeDTO = stubExistingNode(CmConst.ItemStatus.DISABLED);
        when(cmTreeRepository.countParentUseYn(NODE_OID, CmConst.NO)).thenReturn(1L);

        // 비활성 부모가 있으면 자식 활성화를 보류하고 기존 상태를 반환한다.
        assertSame(beforeDTO, service.processChangeUseYn(NODE_OID, CmConst.YES, null, onAfter));

        verifyNoWritesOrAfterCallback();
    }

    @Test
    void addRootUsesGeneratedOidAndStartsAtZero() {
        // 빈 부모로 추가한 첫 루트는 생성된 OID로 경로를 구성한다.
        when(idGenerator.id()).thenReturn(NODE_OID);
        CmmTree.DTO result =
                service.processAdd(CmmTree.DTO.builder().parentOid("").build());

        assertEquals(NODE_OID, result.getOid());
        assertPosition(result, null, "/node", 0, 0L);
    }

    @Test
    void addChildFollowsLastSiblingUnderItsParent() {
        // 마지막 형제 순서가 7이면 새 노드는 부모 경로 아래 순서 8에 추가된다.
        CmmTree.DTO parent = node("parent", "root", "/root/parent", 1, 0);
        when(cmTreeRepository.get("parent")).thenReturn(parent);
        when(cmTreeRepository.getFirst(any())).thenReturn(node("last", "parent", "/root/parent/last", 2, 7));

        CmmTree.DTO result = service.processAdd(
                CmmTree.DTO.builder().oid(NODE_OID).parentOid("parent").build());

        assertPosition(result, "parent", "/root/parent/node", 2, 8L);
    }

    @Test
    void editRecalculatesPathAndDepthButKeepsInputSortOrder() {
        CmmTree.DTO before = node(NODE_OID, null, "/node", 0, 4);
        when(cmTreeRepository.get(NODE_OID)).thenReturn(before);
        when(cmTreeRepository.get("parent")).thenReturn(node("parent", null, "/parent", 0, 1));

        // 일반 수정은 새 부모에 맞춰 경로와 깊이만 바꾸고 입력 순서를 유지한다.
        CmmTree.DTO result = service.processEdit(
                before.toBuilder().parentOid("parent").sortOrder(9L).build());

        assertPosition(result, "parent", "/parent/node", 1, 9L);
    }

    @Test
    void moveToRootPreservesEmptyParentAndUpdatesDescendantDepth() {
        stubMove(node(NODE_OID, "parent", "/parent/node", 1, 4));

        // 이동 API는 루트 부모를 빈 문자열로 저장하고 자손 깊이에 -1을 반영한다.
        CmmTree.DTO result = service.changeParentOrder(NODE_OID, null, null);

        assertPosition(result, "", "/node", 0, 0L);
        verify(cmTreeRepository).updateChildrenPath(NODE_OID, -1);
    }

    @Test
    void moveUnderNewParentUsesNewPathAndDepth() {
        stubMove(node(NODE_OID, null, "/node", 0, 4));
        when(cmTreeRepository.get("parent")).thenReturn(node("parent", "root", "/root/parent", 1, 0));

        CmmTree.DTO result = service.changeParentOrder(NODE_OID, "parent", null);

        assertPosition(result, "parent", "/root/parent/node", 2, 0L);
        verify(cmTreeRepository).updateChildrenPath(NODE_OID, 2);
    }

    @Test
    void reorderWithinParentKeepsPathAndDepth() {
        stubMove(node(NODE_OID, "parent", "/parent/node", 1, 8));
        when(cmTreeRepository.get("parent")).thenReturn(node("parent", null, "/parent", 0, 0));
        when(cmTreeRepository.get("prev")).thenReturn(node("prev", "parent", "/parent/prev", 1, 3));

        CmmTree.DTO result = service.changeParentOrder(NODE_OID, "parent", "prev");

        assertPosition(result, "parent", "/parent/node", 1, 4L);
        verify(cmTreeRepository).plusSiblingSortOrder("parent", 3L, 1);
        verify(cmTreeRepository, never()).updateChildrenPath(any(), anyInt());
    }

    private void stubMove(CmmTree.DTO before) {
        when(cmTreeRepository.get(NODE_OID)).thenReturn(before);
        when(cmTreeRepository.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static CmmTree.DTO node(String oid, String parentOid, String path, int depth, long order) {
        return CmmTree.DTO
                .builder()
                .oid(oid)
                .parentOid(parentOid)
                .fullPath(path)
                .nodeDepth(depth)
                .sortOrder(order)
                .build();
    }

    private static void assertPosition(CmmTree.DTO node, String parentOid, String path, int depth, long order) {
        assertEquals(parentOid, node.getParentOid());
        assertEquals(path, node.getFullPath());
        assertEquals(depth, node.getNodeDepth());
        assertEquals(order, node.getSortOrder());
    }

    private CmmTree.DTO stubExistingNode(String itemStatus) {
        CmmTree.DTO beforeDTO =
                CmmTree.DTO.builder().oid(NODE_OID).itemStatus(itemStatus).build();
        when(cmTreeRepository.get(NODE_OID)).thenReturn(beforeDTO);
        return beforeDTO;
    }

    private void verifyNoWritesOrAfterCallback() {
        verify(cmTreeRepository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(cmTreeRepository, never()).edit(any());
        verifyNoInteractions(onAfter);
    }

    private static final class TestTreeService
            extends AbstractTreeService<CmmTree.DTO, CmTreeRepository<CmmTree.DTO, String>> {

        private TestTreeService(IdGenerator idGenerator, CmTreeRepository<CmmTree.DTO, String> cmTreeRepository) {
            super(idGenerator, cmTreeRepository);
        }

        @Override
        public CmmTree.DTO changeUseYn(String oid, String useYn) {
            return processChangeUseYn(oid, useYn, null);
        }

        @Override
        public CmmTree.DTO changeParentOrder(String oid, String parentOid, String preOid) {
            return processChangeParentOrder(oid, parentOid, preOid, null, null);
        }
    }
}
