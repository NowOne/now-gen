package com.nowone.cm.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmmTree;
import com.nowone.cm.persistence.CmTreeRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

class TreeMoveCapabilityTest {

    @Test
    void keepsLocalRootMoveAfterDefaultCapabilityCheck() {
        CmTreeRepository<CmmTree.DTO, String> cmTreeRepository = mock();
        TestTreeService testTreeService = new TestTreeService(mock(IdGenerator.class), cmTreeRepository);
        CmmTree.DTO movingNode = CmmTree.DTO
                .builder()
                .oid("moving-node")
                .parentOid("old-parent")
                .fullPath("/old-parent/moving-node")
                .nodeDepth(1)
                .build();
        CmmTree.DTO precedingSibling =
                CmmTree.DTO.builder().oid("preceding-sibling").sortOrder(4L).build();
        doCallRealMethod().when(cmTreeRepository).validateRootMoveSupported();
        when(cmTreeRepository.get("moving-node")).thenReturn(movingNode);
        when(cmTreeRepository.get("preceding-sibling")).thenReturn(precedingSibling);
        when(cmTreeRepository.edit(any(CmmTree.DTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, CmmTree.DTO.class));

        CmmTree.DTO saved = testTreeService.changeParentOrder("moving-node", null, "preceding-sibling");

        // 로컬 저장소의 실제 기본 훅은 통과하고, 조회 → 형제 순서 조정 → 저장 → 자식 경로 변경 순서를 유지한다.
        InOrder inOrder = inOrder(cmTreeRepository);
        inOrder.verify(cmTreeRepository).validateRootMoveSupported();
        inOrder.verify(cmTreeRepository).get("moving-node");
        inOrder.verify(cmTreeRepository).get("preceding-sibling");
        inOrder.verify(cmTreeRepository).plusSiblingSortOrder(null, 4L, 1);
        inOrder.verify(cmTreeRepository).get("moving-node");
        ArgumentCaptor<CmmTree.DTO> argumentCaptor = ArgumentCaptor.forClass(CmmTree.DTO.class);
        inOrder.verify(cmTreeRepository).edit(argumentCaptor.capture());
        inOrder.verify(cmTreeRepository).updateChildrenPath("moving-node", -1);
        verifyNoMoreInteractions(cmTreeRepository);

        // 저장에 전달된 DTO가 기존 루트 표현과 새 순서 및 경로를 사용해야 한다.
        assertSame(argumentCaptor.getValue(), saved);
        assertEquals("", saved.getParentOid());
        assertEquals(5L, saved.getSortOrder());
        assertEquals(0, saved.getNodeDepth());
        assertEquals("/moving-node", saved.getFullPath());
    }

    /** 서비스의 실제 부모·순서 변경 흐름을 테스트에 노출한다. */
    private static final class TestTreeService
            extends AbstractTreeService<CmmTree.DTO, CmTreeRepository<CmmTree.DTO, String>> {

        private TestTreeService(IdGenerator idGenerator, CmTreeRepository<CmmTree.DTO, String> cmTreeRepository) {
            super(idGenerator, cmTreeRepository);
        }

        @Override
        public CmmTree.DTO changeParentOrder(String oid, String parentOid, String preOid) {
            return processChangeParentOrder(oid, parentOid, preOid, null, null);
        }

        @Override
        public CmmTree.DTO changeUseYn(String oid, String useYn) {
            throw new AssertionError("부모·순서 변경에서 사용 여부를 변경해서는 안 된다.");
        }
    }
}
