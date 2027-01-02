package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.jpa.ShareGroupJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareGroupEntity;
import com.nowone.share.persistence.jpa.repository.ShareGroupJPARepository;
import com.nowone.share.service.ShareGroupService;
import com.nowone.share.service.ShareGroupService.ChildAction;
import com.nowone.share.service.ShareGroupService.ChildPlan;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** 독립 H2에서 실제 JPA 저장과 Share 그룹 트리의 트랜잭션 경계를 검증한다. */
class ShareGroupTreeIntegrationTest {
    private static final String SOURCE = "source";
    private static final String TARGET = "target";
    private static final String CHILD = "child";
    private static final String GRANDCHILD = "grandchild";
    private static final String DESTINATION_ROOT = "destination-root";
    private static final String DESTINATION = "destination";
    private static final String PREDECESSOR = "predecessor";
    private static final String FOLLOWING = "following";

    private final EventPublisher eventPublisher = mock(EventPublisher.class);

    private TreeTestSupport treeTestSupport;
    private ShareGroupService shareGroupService;

    /** 테스트마다 독립 DB와 트랜잭션 프록시를 준비한다. */
    @BeforeEach
    void setUp() {
        treeTestSupport = new TreeTestSupport();
        shareGroupService = treeTestSupport.service(eventPublisher);
    }

    /** 테스트에서 사용한 세션 팩토리를 닫는다. */
    @AfterEach
    void tearDown() {
        if (treeTestSupport != null) {
            treeTestSupport.close();
        }
    }

    /** 빈 트리와 마지막 순번이 10인 트리 모두 null과 빈 부모 요청이 서로 다른 루트 순번으로 커밋돼야 한다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void concurrentRootAddsAssignDistinctOrders(boolean seeded) throws Exception {
        if (seeded) {
            treeTestSupport.seedTree();
        }
        runTogether(() -> addRoot("a", null), () -> addRoot("b", ""));

        long first = seeded ? 11L : 0L;
        assertPosition("a", null, "/a", 0, first);
        assertPosition("b", null, "/b", 0, first + 1);
        if (seeded) {
            assertPosition(SOURCE, null, "/source", 0, 0L);
            assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 10L);
            assertOriginalTree();
        }
        assertRootAddEvents();
    }

    /** 두 신규 루트의 ADD만 한 번씩 발행하고 재정렬 이벤트는 발행하지 않아야 한다. */
    private void assertRootAddEvents() {
        ArgumentCaptor<ShareGroup.Event> events = ArgumentCaptor.forClass(ShareGroup.Event.class);
        verify(eventPublisher, times(2)).publish(events.capture());
        assertEquals(
                List.of("a", "b"),
                events.getAllValues().stream()
                        .map(ShareGroup.Event::getTargetOid)
                        .sorted()
                        .toList());
        events.getAllValues().forEach(event -> assertEquals(ShareGroup.Event.ADD, event.getEventType()));
        verifyNoMoreInteractions(eventPublisher);
    }

    /** 두 루트를 겹쳐서 맨 앞으로 옮기면 나중에 옮긴 루트가 맨 앞이고 하위 경로는 바뀌지 않는다. */
    @Test
    void concurrentRootReordersPreserveBothSubtrees() throws Exception {
        treeTestSupport.seedTree();
        runTogether(
                () -> shareGroupService.changeParentOrder(SOURCE, null, null),
                () -> shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null));

        assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 0L);
        assertPosition(SOURCE, null, "/source", 0, 1L);
        assertOriginalTree();
        verifyNoInteractions(eventPublisher);
    }

    /** 루트 추가를 먼저 시작하면 뒤따르는 맨 앞 이동은 새 루트까지 한 칸 밀어야 한다. */
    @Test
    void rootAddAndReorderProduceASerialOrder() throws Exception {
        treeTestSupport.seedTree();
        runTogether(
                () -> addRoot("new-root", null), () -> shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null));

        assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 0L);
        assertPosition(SOURCE, null, "/source", 0, 1L);
        assertPosition("new-root", null, "/new-root", 0, 12L);
        assertOriginalTree();
        assertSingleEvent(ShareGroup.Event.ADD, "new-root");
    }

    /** 맨 앞 이동 후 다른 루트 뒤로 재배치하면 대상 위치와 밀린 형제만 바뀌고 자손과 경로 이벤트는 그대로다. */
    @Test
    void movingRootToFrontAndAfterSiblingKeepsSubtrees() {
        treeTestSupport.seedTree();
        shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null);
        assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 0L);
        assertPosition(SOURCE, null, "/source", 0, 1L);

        shareGroupService.changeParentOrder(DESTINATION_ROOT, null, SOURCE);
        // 원래 순번의 빈자리를 채우지 않으므로 source는 1을 유지한다.
        assertPosition(SOURCE, null, "/source", 0, 1L);
        assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 2L);
        assertOriginalTree();
        verifyNoInteractions(eventPublisher);
    }

    /** 루트 재정렬을 취소하면 두 순번이 복구되고, 다음 추가는 복구된 마지막 순번을 기준으로 동작한다. */
    @Test
    void rollbackRestoresBothRootOrders() {
        treeTestSupport.seedTree();
        TransactionTemplate transaction = new TransactionTemplate(treeTestSupport.transactionManager);
        transaction.executeWithoutResult(status -> {
            shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null);
            assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 0L);
            assertPosition(SOURCE, null, "/source", 0, 1L);
            status.setRollbackOnly();
        });

        assertPosition(SOURCE, null, "/source", 0, 0L);
        assertPosition(DESTINATION_ROOT, null, "/destination-root", 0, 10L);
        assertOriginalTree();
        verifyNoInteractions(eventPublisher);

        addRoot("retry", null);
        assertPosition("retry", null, "/retry", 0, 11L);
        assertSingleEvent(ShareGroup.Event.ADD, "retry");
    }

    /** 추가가 반환돼도 외부 커밋까지 같은 스레드의 독립 트랜잭션이 루트를 재정렬할 수 없다. */
    @Test
    void suspendedRootAddGuardsAgainstIndependentReorderUntilCommit() {
        treeTestSupport.seedTree();
        TransactionTemplate outer = new TransactionTemplate(treeTestSupport.transactionManager);
        TransactionTemplate inner = new TransactionTemplate(treeTestSupport.transactionManager);
        inner.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        outer.executeWithoutResult(status -> {
            addRoot("new-root", null);
            assertThrows(
                    CannotAcquireLockException.class,
                    () -> inner.executeWithoutResult(
                            ignored -> shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null)));
        });
        shareGroupService.changeParentOrder(DESTINATION_ROOT, "", null);
        assertPosition("new-root", null, "/new-root", 0, 12L);
        assertSingleEvent(ShareGroup.Event.ADD, "new-root");
    }

    /** 같은 트랜잭션의 두 루트 추가는 미커밋 항목을 반영하고, 재정렬한 결과도 함께 커밋한다. */
    @Test
    void consecutiveRootWritesInOneTransactionUsePendingOrders() {
        TransactionTemplate transaction = new TransactionTemplate(treeTestSupport.transactionManager);
        transaction.executeWithoutResult(status -> {
            addRoot("a", null);
            addRoot("b", "");
            assertPosition("a", null, "/a", 0, 0L);
            assertPosition("b", null, "/b", 0, 1L);
            shareGroupService.changeParentOrder("b", null, null);
        });
        assertPosition("a", null, "/a", 0, 1L);
        assertPosition("b", null, "/b", 0, 0L);
        assertRootAddEvents();
    }

    /** 임의의 입력 순번을 무시하고 저장소의 마지막 루트 뒤에 추가하도록 요청한다. */
    private void addRoot(String oid, String parentOid) {
        shareGroupService.add(ShareGroup.DTO
                .builder()
                .oid(oid)
                .parentOid(parentOid)
                .groupType("TEST_GROUP")
                .groupName(oid)
                .groupId(oid)
                .sortOrder(999L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());
    }

    /**
     * 첫 서비스 호출이 끝나도 트랜잭션은 커밋하지 않은 채 두 번째 요청을 시작한다.
     * 잠금으로 두 번째 작업이 대기할 수도 있어 먼저 커밋할 기회만 주고, 결과는 두 커밋 후 DB에서 판정한다.
     */
    private void runTogether(Runnable first, Runnable second) throws Exception {
        JpaTransactionManager manager = treeTestSupport.transactionManager;
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        TransactionStatus owner = manager.getTransaction(new DefaultTransactionDefinition());
        try {
            first.run();
            Future<?> competing = worker.submit(() -> new TransactionTemplate(manager).executeWithoutResult(status -> {
                started.countDown();
                second.run();
            }));
            assertTrue(started.await(10, TimeUnit.SECONDS), "두 번째 트랜잭션 시작 시간 초과");
            try {
                competing.get(500, TimeUnit.MILLISECONDS);
            } catch (TimeoutException pending) {
                // 대기 자체는 성공 조건이 아니다. 첫 커밋 후 두 번째 작업의 예외까지 확인한다.
            }
            manager.commit(owner);
            competing.get(15, TimeUnit.SECONDS);
        } finally {
            if (!owner.isCompleted()) {
                manager.rollback(owner);
            }
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    /** 일반 수정으로 요청한 구조 필드가 기존 트리를 덮어쓰지 않는지 확인한다. */
    @Test
    void edit_shouldCommitOrdinaryFieldsWithoutChangingStoredStructure() {
        treeTestSupport.seedTree();
        ShareGroup.DTO input = ShareGroup.DTO
                .builder()
                .oid(TARGET)
                .groupName("수정한 그룹")
                .groupNote("수정한 설명")
                .fullPath("/ignored")
                .nodeDepth(99)
                .sortOrder(99L)
                .build();

        shareGroupService.edit(input);

        // 서비스 쓰기 트랜잭션이 끝난 뒤 별도 읽기 트랜잭션에서 실제 DB 값을 확인한다.
        ShareGroup.DTO persisted = assertOriginalTree();
        assertEquals("수정한 그룹", persisted.getGroupName());
        assertEquals("수정한 설명", persisted.getGroupNote());
        assertSingleEvent(ShareGroup.Event.EDIT, TARGET);
    }

    /** REQ-110 상위 사용 중지는 자손의 저장 상태와 구분하고 재활성화 시 기존 비활성 자손을 유지한다. */
    @Test
    void preservesLocalStatusesAndAppliesAncestorStatusToActiveQueries() {
        treeTestSupport.seedTree();
        shareGroupService.changeUseYn(GRANDCHILD, CmConst.NO);
        shareGroupService.changeUseYn(TARGET, CmConst.NO);
        SearchParam active = SearchParam.builder()
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        assertEquals(CmConst.ItemStatus.ENABLED, shareGroupService.get(CHILD).getItemStatus());
        assertEquals(
                CmConst.ItemStatus.DISABLED, shareGroupService.get(GRANDCHILD).getItemStatus());
        assertEquals(5, shareGroupService.count(active));
        assertTrue(shareGroupService.list(active).stream().noneMatch(dto -> CHILD.equals(dto.getOid())));

        shareGroupService.changeUseYn(TARGET, CmConst.YES);
        assertEquals(7, shareGroupService.count(active));
        assertTrue(shareGroupService.list(active).stream().anyMatch(dto -> CHILD.equals(dto.getOid())));
        assertEquals(
                CmConst.ItemStatus.DISABLED, shareGroupService.get(GRANDCHILD).getItemStatus());
    }

    /** REQ-111 이종 그룹의 부모로 이동하거나 유형을 일반 수정으로 바꾸면 순서·경로·유형을 유지한다. */
    @Test
    void rejectsForeignTypeBeforeMovingOrEditing() {
        treeTestSupport.seedTree();
        treeTestSupport.entityManagerFactory.runInTransaction(
                em -> em.find(ShareGroupEntity.class, DESTINATION).setGroupType("OTHER"));
        CmException move = assertThrows(
                CmException.class, () -> shareGroupService.changeParentOrder(TARGET, DESTINATION, PREDECESSOR));
        assertEquals(CmErrorCode.TYPE_MISMATCH.getErrorId(), move.getErrorId());
        ShareGroup.DTO attempted =
                ShareGroup.DTO.builder().oid(TARGET).groupType("OTHER").build();
        CmException edit = assertThrows(CmException.class, () -> shareGroupService.edit(attempted));
        assertEquals(CmErrorCode.TYPE_MISMATCH.getErrorId(), edit.getErrorId());
        assertEquals("TEST_GROUP", assertOriginalTree().getGroupType());
        verifyNoInteractions(eventPublisher);
    }

    /** REQ-112 비활성 직계 자식도 삭제를 차단하고 자식이 먼저 삭제된 뒤에만 부모를 지울 수 있다. */
    @Test
    void preventsOrphansEvenWhenOnlyChildIsDisabled() {
        treeTestSupport.seedTree();
        treeTestSupport.entityManagerFactory.runInTransaction(
                em -> em.find(ShareGroupEntity.class, GRANDCHILD).setItemStatus(CmConst.ItemStatus.DISABLED));
        ShareGroup.DTO parent = shareGroupService.get(CHILD);
        CmException failure = assertThrows(CmException.class, () -> shareGroupService.remove(parent));
        assertEquals(CmErrorCode.HAS_CHILDREN.getErrorId(), failure.getErrorId());
        assertEquals(CmConst.ItemStatus.ENABLED, shareGroupService.get(CHILD).getItemStatus());
        verifyNoInteractions(eventPublisher);
        assertEquals(
                CmConst.ItemStatus.DELETED,
                shareGroupService.remove(shareGroupService.get(GRANDCHILD)).getItemStatus());
        assertEquals(
                CmConst.ItemStatus.DELETED, shareGroupService.remove(parent).getItemStatus());
    }

    /** REQ-112 일반 수정과 사용 여부 인수로 자식 검사나 상태 보존 규칙을 우회하지 못한다. */
    @Test
    void rejectsBypassOfDeletionAndStatusPolicy() {
        treeTestSupport.seedTree();
        ShareGroup.DTO attempted = ShareGroup.DTO
                .builder()
                .oid(TARGET)
                .itemStatus(CmConst.ItemStatus.DELETED)
                .build();
        assertThrows(CmException.class, () -> shareGroupService.edit(attempted));
        assertThrows(CmException.class, () -> shareGroupService.changeUseYn(TARGET, "invalid"));
        assertEquals(CmConst.ItemStatus.ENABLED, shareGroupService.get(TARGET).getItemStatus());
        assertEquals(CmConst.ItemStatus.ENABLED, shareGroupService.get(CHILD).getItemStatus());
        verifyNoInteractions(eventPublisher);
    }

    /** REQ-111 순환 부모·존재하지 않는 부모나 선행 형제를 거부하고 정렬과 경로를 보존한다. */
    @Test
    void rejectsCycleAndMissingReferencesWithoutShiftingSiblings() {
        treeTestSupport.seedTree();
        assertThrows(CmException.class, () -> shareGroupService.changeParentOrder(TARGET, GRANDCHILD, null));
        assertThrows(CmException.class, () -> shareGroupService.changeParentOrder(TARGET, "unknown", null));
        assertThrows(CmException.class, () -> shareGroupService.changeParentOrder(TARGET, DESTINATION, "unknown"));
        assertOriginalTree();
        verifyNoInteractions(eventPublisher);
    }

    /** REQ-114 전체와 같은 범위를 부모·깊이·경로와 페이지로 조회하여 마지막 묶음과 리프를 비교한다. */
    @Test
    void readsConsistentPathsDepthChildrenAndLastPage() {
        treeTestSupport.seedTree();
        SearchParam active = SearchParam.builder()
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .addSort("oid", SortOrderType.ASC)
                .needPage(false)
                .build();
        List<ShareGroup.DTO> all = shareGroupService.list(active);
        assertEquals(8, all.size());
        // 처음 두 수준을 읽고 경계에 있는 노드마다 나머지 하위 경로만 이어서 읽는다.
        List<ShareGroup.DTO> mixed = new java.util.ArrayList<>(shareGroupService.list(
                SearchParam.builder().addColumn("nodeDepth", 1, OpType.LE).build()));
        for (ShareGroup.DTO node : List.copyOf(mixed)) {
            if (node.getNodeDepth() == 1)
                mixed.addAll(shareGroupService.list(SearchParam.builder()
                        .addColumn("fullPath", node.getFullPath() + "/", OpType.LIKE_LAST)
                        .build()));
        }
        assertEquals(
                all.stream().map(ShareGroup.DTO::getOid).sorted().toList(),
                mixed.stream().map(ShareGroup.DTO::getOid).sorted().toList());
        for (ShareGroup.DTO node : all) {
            SearchParam children = SearchParam.builder()
                    .addColumn("parentOid", node.getOid())
                    .addSort("oid", SortOrderType.ASC)
                    .needPage(false)
                    .build();
            assertEquals(
                    all.stream()
                            .filter(dto -> node.getOid().equals(dto.getParentOid()))
                            .map(ShareGroup.DTO::getOid)
                            .toList(),
                    shareGroupService.list(children).stream()
                            .map(ShareGroup.DTO::getOid)
                            .toList());
        }
        SearchParam scope = SearchParam.builder()
                .addColumn("fullPath", "/source/", OpType.LIKE_LAST)
                .addColumn("nodeDepth", 2, OpType.LE)
                .addSort("oid", SortOrderType.ASC)
                .build();
        assertEquals(
                List.of(CHILD, TARGET),
                shareGroupService.list(scope).stream()
                        .map(ShareGroup.DTO::getOid)
                        .toList());
        shareGroupService.changeUseYn(TARGET, CmConst.NO);
        List<String> visible = shareGroupService.list(active).stream()
                .map(ShareGroup.DTO::getOid)
                .toList();
        assertEquals(5, visible.size());
        for (int page = 0; page <= 3; page++) {
            SearchParam search = SearchParam.builder()
                    .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                    .addSort("oid", SortOrderType.ASC)
                    .needPage(true)
                    .page(page)
                    .size(2)
                    .build();
            PageResult<ShareGroup.DTO> result = shareGroupService.listWithPage(search);
            assertEquals(5, result.getTotalCount());
            assertEquals(
                    visible.stream().skip(page * 2L).limit(2).toList(),
                    result.getList().stream().map(ShareGroup.DTO::getOid).toList());
        }
    }

    /** 부모 변경 결과가 자손과 이동 위치 뒤의 형제까지 커밋되는지 확인한다. */
    @Test
    void changeParentOrder_shouldCommitNewPathsDepthsAndSiblingOrder() {
        treeTestSupport.seedTree();
        shareGroupService.changeParentOrder(TARGET, DESTINATION, PREDECESSOR);

        // 반환 DTO가 아닌 새 읽기 트랜잭션을 통해 대상, 두 단계 자손 및 형제의 결과를 확인한다.
        assertMovedTree();
        assertSingleEvent(ShareGroup.Event.PATH_CHANGE, TARGET);
    }

    /** 이벤트 실패 시 이동한 노드와 자손 및 형제의 변경이 모두 취소되어야 한다. */
    @Test
    void changeParentOrder_shouldRollBackTargetDescendantsAndShiftedSiblingWhenPublishFails() {
        treeTestSupport.seedTree();
        assertOriginalTree();
        IllegalStateException publishFailure = new IllegalStateException("경로 변경 이벤트 발행 실패");
        doAnswer(invocation -> {
                    // 발행 시점에는 같은 트랜잭션 안에서 대상, 자손, 밀려난 형제의 변경을 볼 수 있다.
                    assertMovedTree();
                    throw publishFailure;
                })
                .when(eventPublisher)
                .publish(
                        argThat((ShareGroup.Event event) -> ShareGroup.Event.PATH_CHANGE.equals(event.getEventType())));

        IllegalStateException actual = assertThrows(
                IllegalStateException.class,
                () -> shareGroupService.changeParentOrder(TARGET, DESTINATION, PREDECESSOR));

        // 발행 전에 발생한 다른 오류를 롤백 성공으로 오인하지 않는다.
        assertSame(publishFailure, actual);
        assertSingleEvent(ShareGroup.Event.PATH_CHANGE, TARGET);
        assertOriginalTree();
    }

    /** 원래 자손 경로와 순번을 검증하고 이동 대상 그룹을 반환한다. */
    private ShareGroup.DTO assertOriginalTree() {
        assertPosition(DESTINATION, DESTINATION_ROOT, "/destination-root/destination", 1, 0L);
        ShareGroup.DTO target = assertPosition(TARGET, SOURCE, "/source/target", 1, 4L);
        assertPosition(CHILD, TARGET, "/source/target/child", 2, 0L);
        assertPosition(GRANDCHILD, CHILD, "/source/target/child/grandchild", 3, 0L);
        assertPosition(PREDECESSOR, DESTINATION, "/destination-root/destination/predecessor", 2, 0L);
        assertPosition(FOLLOWING, DESTINATION, "/destination-root/destination/following", 2, 1L);
        return target;
    }

    /** 명시적인 대체 정책만 실행하고 누락된 지시·비말단 삭제·잘못된 목적지는 전체 롤백한다. */
    @Test
    void resolvesEveryChildBeforeRemoval() {
        treeTestSupport.seedTree();
        ShareGroup.DTO parent = shareGroupService.get(DESTINATION);
        ChildPlan promote = new ChildPlan(ChildAction.PROMOTE, null);
        ChildPlan remove = new ChildPlan(ChildAction.DELETE_LEAF, null);
        assertThrows(
                CmException.class, () -> shareGroupService.removeWithChildren(parent, Map.of(PREDECESSOR, promote)));
        assertThrows(
                CmException.class,
                () -> shareGroupService.removeWithChildren(
                        parent, Map.of(PREDECESSOR, promote, FOLLOWING, new ChildPlan(ChildAction.MOVE, "foreign"))));
        assertEquals(DESTINATION, shareGroupService.get(PREDECESSOR).getParentOid());
        assertThrows(
                CmException.class,
                () -> shareGroupService.removeWithChildren(shareGroupService.get(TARGET), Map.of(CHILD, remove)));
        shareGroupService.changeUseYn(FOLLOWING, CmConst.NO);
        shareGroupService.removeWithChildren(parent, Map.of(PREDECESSOR, promote, FOLLOWING, remove));
        assertEquals(DESTINATION_ROOT, shareGroupService.get(PREDECESSOR).getParentOid());
        assertEquals(
                CmConst.ItemStatus.DELETED, shareGroupService.get(FOLLOWING).getItemStatus());
        shareGroupService.removeWithChildren(
                shareGroupService.get(TARGET), Map.of(CHILD, new ChildPlan(ChildAction.MOVE, PREDECESSOR)));
        assertEquals(PREDECESSOR, shareGroupService.get(CHILD).getParentOid());
        assertEquals(
                "/destination-root/predecessor/child/grandchild",
                shareGroupService.get(GRANDCHILD).getFullPath());
    }

    /** 서로 다른 시점에 지운 손자는 유지하고 원래 부모 삭제 시에만 다른 위치로 복원한다. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void restoreOperation(boolean missing) {
        treeTestSupport.seedTree();
        shareGroupService.remove(shareGroupService.get(GRANDCHILD));
        shareGroupService.changeUseYn(CHILD, CmConst.NO);
        shareGroupService.removeWithChildren(
                shareGroupService.get(TARGET), Map.of(CHILD, new ChildPlan(ChildAction.DELETE_LEAF, null)));
        if (missing) shareGroupService.remove(shareGroupService.get(SOURCE));
        assertThrows(CmException.class, () -> shareGroupService.restore("A", TARGET, DESTINATION));
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "A", "A"))
                .run(() -> {
                    assertThrows(CmException.class, () -> shareGroupService.restore("B", TARGET, DESTINATION));
                    if (missing) assertThrows(CmException.class, () -> shareGroupService.restore("A", TARGET, null));
                    assertEquals("DELETED", shareGroupService.get(TARGET).getItemStatus());
                    assertEquals(2, shareGroupService.restore("A", TARGET, DESTINATION));
                    assertThrows(CmException.class, () -> shareGroupService.restore("A", TARGET, DESTINATION));
                });
        String base = missing ? "/destination-root/destination/target" : "/source/target";
        assertEquals(base, shareGroupService.get(TARGET).getFullPath());
        assertEquals(base + "/child", shareGroupService.get(CHILD).getFullPath());
        assertEquals("DISABLED", shareGroupService.get(CHILD).getItemStatus());
        assertEquals("DELETED", shareGroupService.get(GRANDCHILD).getItemStatus());
    }

    /** 부모 이동 후 자손과 새 형제의 위치를 검증한다. */
    private void assertMovedTree() {
        assertPosition(TARGET, DESTINATION, "/destination-root/destination/target", 2, 1L);
        assertPosition(CHILD, TARGET, "/destination-root/destination/target/child", 3, 0L);
        assertPosition(GRANDCHILD, CHILD, "/destination-root/destination/target/child/grandchild", 4, 0L);
        assertPosition(PREDECESSOR, DESTINATION, "/destination-root/destination/predecessor", 2, 0L);
        assertPosition(FOLLOWING, DESTINATION, "/destination-root/destination/following", 2, 2L);
    }

    /** 서비스를 통해 다시 읽은 그룹의 부모·경로·깊이·순번을 확인한다. */
    private ShareGroup.DTO assertPosition(String oid, String parentOid, String path, int depth, long sortOrder) {
        ShareGroup.DTO dto = shareGroupService.get(oid);
        assertNotNull(dto, oid);
        assertEquals(parentOid, dto.getParentOid(), oid);
        assertEquals(path, dto.getFullPath(), oid);
        assertEquals(depth, dto.getNodeDepth(), oid);
        assertEquals(sortOrder, dto.getSortOrder(), oid);
        return dto;
    }

    /** 각 요청에서 발행된 단일 이벤트의 유형과 대상이 일치해야 한다. */
    private void assertSingleEvent(String eventType, String oid) {
        ArgumentCaptor<ShareGroup.Event> eventCaptor = ArgumentCaptor.forClass(ShareGroup.Event.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(eventType, eventCaptor.getValue().getEventType());
        assertEquals(oid, eventCaptor.getValue().getTargetOid());
        verifyNoMoreInteractions(eventPublisher);
    }

    private static final class TreeTestSupport implements AutoCloseable {
        private final EntityManagerFactory entityManagerFactory;
        private final JpaTransactionManager transactionManager;

        /** 그룹 순번 유일 제약이 있는 H2와 JPA 트랜잭션 관리자를 준비한다. */
        private TreeTestSupport() {
            // 애플리케이션 설정이나 프로필을 로드하지 않고 매 테스트마다 격리된 메모리 DB를 만든다.
            entityManagerFactory = new Configuration()
                    .setProperty("hibernate.connection.url", "jdbc:h2:mem:share_group_" + UUID.randomUUID())
                    .setProperty("hibernate.connection.username", "sa")
                    .setProperty("hibernate.connection.password", "")
                    .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                    .addAnnotatedClass(ShareGroupEntity.class)
                    .buildSessionFactory();
            // DBML의 유일 제약을 적용해도 H2에서 부모가 NULL인 루트의 순번은 별도 검증이 필요하다.
            entityManagerFactory.runInTransaction(em -> em.createNativeQuery(
                            "ALTER TABLE now_share_group ADD CONSTRAINT uk_share_group_sort_order UNIQUE (parent_oid, sort_order)")
                    .executeUpdate());
            transactionManager = new JpaTransactionManager(entityManagerFactory);
        }

        /** 실제 JPA 저장소를 사용하는 트랜잭션 서비스 프록시를 만든다. */
        private ShareGroupService service(EventPublisher eventPublisher) {
            // 공유 매니저는 서비스 프록시가 시작한 트랜잭션에 실제 저장소를 연결한다.
            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            JpaRepositoryFactory jpaRepositoryFactory = new JpaRepositoryFactory(entityManager);
            ShareGroupJPARepository shareGroupJPARepository =
                    jpaRepositoryFactory.getRepository(ShareGroupJPARepository.class);
            IdGenerator idGenerator = () -> UUID.randomUUID().toString();
            ShareGroupJPAdapterRepository shareGroupJPAdapterRepository = new ShareGroupJPAdapterRepository(
                    shareGroupJPARepository,
                    entityManager,
                    new ModelMapper(),
                    idGenerator,
                    """
                    SELECT COUNT(*) FROM [tree_table_name] ancestor
                    JOIN [tree_table_name] node ON LOCATE(ancestor.full_path || '/', node.full_path) = 1
                    WHERE node.oid = :oid AND ancestor.item_status IN (:itemStatus)
                    """,
                    "",
                    """
                    UPDATE [tree_table_name] SET item_status = :itemStatus, update_time = :updateTime
                    WHERE oid = :oid OR LOCATE((SELECT full_path FROM [tree_table_name] WHERE oid = :oid) || '/', full_path) = 1
                    """,
                    childrenPathSql());
            DefaultShareGroupService defaultShareGroupService =
                    restoreService(idGenerator, shareGroupJPAdapterRepository, eventPublisher);
            ProxyFactory proxyFactory = new ProxyFactory(defaultShareGroupService);
            TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
            transactionInterceptor.setTransactionManager(transactionManager);
            transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
            proxyFactory.addAdvice(transactionInterceptor);
            return (ShareGroupService) proxyFactory.getProxy();
        }

        private DefaultShareGroupService restoreService(
                IdGenerator ids, ShareGroupJPAdapterRepository repository, EventPublisher publisher) {
            com.nowone.cm.service.LoggedInfoService login = mock(com.nowone.cm.service.LoggedInfoService.class);
            org.mockito.Mockito.when(login.isLogin()).thenReturn(true);
            org.mockito.Mockito.when(login.loginUser())
                    .thenReturn(com.nowone.cm.dto.CmUserInfo.builder()
                            .oid("u")
                            .compOid("A")
                            .build());
            return new DefaultShareGroupService(
                    ids,
                    repository,
                    publisher,
                    java.util.Optional.of(login),
                    java.util.Optional.of((who, path) -> who.equals("u")));
        }

        /** 두 루트와 하위 그룹을 독립 트랜잭션에 저장한다. */
        private void seedTree() {
            // 뒤따르는 형제 한 건만 1→2로 이동하도록 구성해 순서 중복 없이 갱신·롤백을 관찰한다.
            try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
                EntityTransaction entityTransaction = entityManager.getTransaction();
                entityTransaction.begin();
                try {
                    entityManager.persist(group(SOURCE, null, "/source", 0, 0L));
                    entityManager.persist(group(TARGET, SOURCE, "/source/target", 1, 4L));
                    entityManager.persist(group(CHILD, TARGET, "/source/target/child", 2, 0L));
                    entityManager.persist(group(GRANDCHILD, CHILD, "/source/target/child/grandchild", 3, 0L));
                    entityManager.persist(group(DESTINATION_ROOT, null, "/destination-root", 0, 10L));
                    entityManager.persist(group(DESTINATION, DESTINATION_ROOT, "/destination-root/destination", 1, 0L));
                    entityManager.persist(
                            group(PREDECESSOR, DESTINATION, "/destination-root/destination/predecessor", 2, 0L));
                    entityManager.persist(
                            group(FOLLOWING, DESTINATION, "/destination-root/destination/following", 2, 1L));
                    entityTransaction.commit();
                } catch (RuntimeException exception) {
                    if (entityTransaction.isActive()) {
                        entityTransaction.rollback();
                    }
                    throw exception;
                }
            }
        }

        /** 테스트에 사용할 활성 그룹을 지정한 위치에 구성한다. */
        private static ShareGroupEntity group(String oid, String parentOid, String path, int depth, long sortOrder) {
            ShareGroupEntity shareGroupEntity = new ShareGroupEntity();
            shareGroupEntity.setOid(oid);
            shareGroupEntity.setParentOid(parentOid);
            shareGroupEntity.setFullPath(path);
            shareGroupEntity.setNodeDepth(depth);
            shareGroupEntity.setSortOrder(sortOrder);
            shareGroupEntity.setGroupType("TEST_GROUP");
            shareGroupEntity.setGroupId(oid);
            shareGroupEntity.setGroupName(oid);
            shareGroupEntity.setItemStatus(CmConst.ItemStatus.ENABLED);
            return shareGroupEntity;
        }

        /** CMS H2 테스트와 같은 재귀 서브쿼리로 전체 자손의 경로와 깊이를 갱신한다. */
        private static String childrenPathSql() {
            return """
                    UPDATE [tree_table_name] t
                    SET full_path = (
                        WITH RECURSIVE tree_info(oid, parent_oid, full_path) AS (
                            SELECT oid, parent_oid, CAST(full_path AS VARCHAR(1000))
                            FROM [tree_table_name] WHERE oid = :parentOid
                            UNION ALL
                            SELECT c.oid, c.parent_oid, CAST(CONCAT(h.full_path, '/', c.oid) AS VARCHAR(1000))
                            FROM [tree_table_name] c JOIN tree_info h ON c.parent_oid = h.oid
                        )
                        SELECT h.full_path FROM tree_info h WHERE h.oid = t.oid
                    ), node_depth = t.node_depth + :depthOffset
                    WHERE t.oid IN (
                        WITH RECURSIVE descendants(oid) AS (
                            SELECT oid FROM [tree_table_name] WHERE parent_oid = :parentOid
                            UNION ALL
                            SELECT c.oid FROM [tree_table_name] c JOIN descendants h ON c.parent_oid = h.oid
                        )
                        SELECT oid FROM descendants
                    )
                    """;
        }

        /** 테스트 전용 세션 팩토리를 닫는다. */
        @Override
        public void close() {
            entityManagerFactory.close();
        }
    }
}
