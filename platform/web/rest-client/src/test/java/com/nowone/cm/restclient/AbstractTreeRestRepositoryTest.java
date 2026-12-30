package com.nowone.cm.restclient;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.CmmTree;
import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.cm.service.abst.AbstractTreeService;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

/** Spring 컨텍스트나 HTTP 서버 없이 REST 트리 어댑터의 락 미지원 경계를 검증한다. */
class AbstractTreeRestRepositoryTest {

    private static final String PARENT_OID = "new-parent";

    @Test
    void rejectsLockWithoutMakingAnHttpRequest() {
        RestClient restClient = mock(RestClient.class);
        TestTreeRestRepository testTreeRestRepository = new TestTreeRestRepository(restClient);

        // 실제 어댑터의 락 메서드는 조회 요청이나 원격 락 요청 없이 직접 실패해야 한다.
        assertThrowsExactly(UnsupportedOperationException.class, () -> testTreeRestRepository.lockByOid(PARENT_OID));
        verifyNoInteractions(restClient);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void abortsRootMoveBeforeAnyReadOrMutation(String parentOid) {
        RestClient restClient = mock(RestClient.class);
        TestTreeRestRepository testTreeRestRepository = spy(new TestTreeRestRepository(restClient));
        TestTreeService testTreeService = new TestTreeService(testTreeRestRepository);

        // null과 빈 부모 값은 모두 루트다. 첫 노드 조회보다 먼저 거부되어야 한다.
        assertAll(
                () -> assertThrowsExactly(
                        UnsupportedOperationException.class,
                        () -> testTreeService.changeParentOrder("moving-node", parentOid, "preceding-sibling")),
                () -> verifyNoInteractions(restClient));
        verify(testTreeRestRepository).validateRootMoveSupported();
        verifyNoMoreInteractions(testTreeRestRepository);
    }

    @Test
    void abortsNonRootMoveBeforeAnyReadOrMutationWhenLockIsUnsupported() {
        RestClient restClient = mock(RestClient.class);
        TestTreeRestRepository testTreeRestRepository = spy(new TestTreeRestRepository(restClient));
        TestTreeService testTreeService = new TestTreeService(testTreeRestRepository);
        AtomicReference<UnsupportedOperationException> lockFailure = new AtomicReference<>();

        // 실제 락 메서드가 던진 예외를 기록해 서비스가 다른 예외로 바꾸지 않는지 확인한다.
        doAnswer(invocation -> {
                    try {
                        return invocation.callRealMethod();
                    } catch (UnsupportedOperationException exception) {
                        lockFailure.set(exception);
                        throw exception;
                    }
                })
                .when(testTreeRestRepository)
                .lockByOid(PARENT_OID);

        UnsupportedOperationException failure = assertThrowsExactly(
                UnsupportedOperationException.class,
                () -> testTreeService.changeParentOrder("moving-node", PARENT_OID, "preceding-sibling"));

        assertSame(lockFailure.get(), failure);
        verify(testTreeRestRepository).lockByOid(PARENT_OID);
        // 부모 락 이외에는 노드 조회, 형제 정렬 조정, 저장, 자식 경로 갱신 중 어느 것도 호출하지 않는다.
        verifyNoMoreInteractions(testTreeRestRepository);
        verifyNoInteractions(restClient);
    }

    /** HTTP 요청의 유일한 진입점을 대역으로 바꾸고 트리 어댑터의 실제 로직을 사용한다. */
    private static final class TestTreeRestRepository
            extends AbstractTreeRestRepository<CmmTree.DTO, CmmTree.DTO, String> {

        private final RestClient restClient;

        private TestTreeRestRepository(RestClient restClient) {
            this.restClient = restClient;
        }

        @Override
        protected RestClient getRestClient() {
            return restClient;
        }

        @Override
        protected String getServiceName(String value) {
            return "/test-tree/" + value;
        }

        @Override
        protected CmmTree.DTO inputToDTO(CmmTree.DTO input) {
            return input;
        }

        @Override
        protected CmmTree.DTO idToDTO(String id) {
            return CmmTree.DTO.builder().oid(id).build();
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<CmmTree.DTO>> getResponseInputPTR() {
            return new ParameterizedTypeReference<>() {};
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<List<CmmTree.DTO>>> getResponseInputListPTR() {
            return new ParameterizedTypeReference<>() {};
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<PageResult<CmmTree.DTO>>> getResponseInputPageResultPTR() {
            return new ParameterizedTypeReference<>() {};
        }

        @Override
        protected CmmTree.DTO valueToDTO(
                String compOid,
                String oid,
                String parentOid,
                Long sortOrder,
                String itemStatus,
                Integer nodeDepth,
                String useYn) {
            return CmmTree.DTO
                    .builder()
                    .oid(oid)
                    .parentOid(parentOid)
                    .sortOrder(sortOrder)
                    .itemStatus(itemStatus)
                    .nodeDepth(nodeDepth)
                    .useYn(useYn)
                    .build();
        }
    }

    /** 보호된 부모·순서 변경 절차를 테스트에서 직접 호출할 수 있게 한다. */
    private static final class TestTreeService
            extends AbstractTreeService<CmmTree.DTO, CmTreeRepository<CmmTree.DTO, String>> {

        private TestTreeService(CmTreeRepository<CmmTree.DTO, String> cmTreeRepository) {
            super(mock(IdGenerator.class), cmTreeRepository);
        }

        @Override
        public CmmTree.DTO changeParentOrder(String oid, String parentOid, String preOid) {
            return processChangeParentOrder(oid, parentOid, preOid, null, null);
        }

        @Override
        public CmmTree.DTO changeUseYn(String oid, String useYn) {
            throw new AssertionError("부모·순서 변경 테스트에서 사용 여부를 변경해서는 안 된다.");
        }
    }
}
