package com.nowone.cm.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.GqlService;
import graphql.GraphQLContext;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import reactor.core.publisher.Mono;

/**
 * GqlBatchLoadHelper.loadChildList()의 동작을 검증하는 테스트 클래스입니다.
 *
 * <p>H-5: IN절 keyword가 {@code List<String>}으로 직접 전달됨을 검증.</p>
 * <p>M-8: 청크 분할 ���작 검증.</p>
 * <p>호출 시점의 컨텍스트 캡처, 읽기 전용 접근과 구독별 조회 한도 검증.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GqlBatchLoadHelperTest {

    private static final String USE_YN_KEY = "useYnKey";
    private static final String FK_COLUMN = "parentOid";

    @Mock
    private GqlService<TestChild, String> childService;

    @Mock
    private GraphQLContext context;

    private static final class TestParent {
        private final String oid;

        private TestParent(String oid) {
            this.oid = oid;
        }

        private String getOid() {
            return oid;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof TestParent other)) {
                return false;
            }
            return oid.equals(other.oid);
        }

        @Override
        public int hashCode() {
            return oid.hashCode();
        }
    }

    private static final class TestChild {
        private final String oid;
        private final String parentOid;

        private TestChild(String oid, String parentOid) {
            this.oid = oid;
            this.parentOid = parentOid;
        }

        private String getOid() {
            return oid;
        }

        private String getParentOid() {
            return parentOid;
        }
    }

    /** 청크 경계 양쪽의 부모 키를 구독마다 한 번씩만 추출하고 조회와 결과 연결에 같은 값을 사용한다. */
    @Test
    void readsEachParentKeyOncePerSubscription() {
        Set<TestParent> parents = IntStream.rangeClosed(1, 501)
                .mapToObj(i -> new TestParent("p" + i))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        AtomicInteger reads = new AtomicInteger();
        TestChild child = new TestChild("c1", "p501");
        when(childService.list(any(SearchParam.class))).thenReturn(List.of(child));

        Mono<Map<TestParent, List<TestChild>>> load = GqlBatchLoadHelper.loadChildList(
                parents,
                context,
                USE_YN_KEY,
                FK_COLUMN,
                childService,
                parent -> {
                    reads.incrementAndGet();
                    return parent.getOid();
                },
                TestChild::getParentOid);

        assertEquals(0, reads.get());
        for (int i = 1; i <= 2; i++) {
            Map<TestParent, List<TestChild>> result = load.block();
            assertEquals(501, result.size());
            assertEquals(List.of(child), result.get(new TestParent("p501")));
            assertEquals(List.of(), result.get(new TestParent("p500")));
            assertEquals(i * 501, reads.get());
        }
        verify(childService, times(4)).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldReturnNullMono_whenParentsIsNull() {
        assertNull(GqlBatchLoadHelper.loadChildList(
                        null, context, USE_YN_KEY, FK_COLUMN, childService, TestParent::getOid, TestChild::getParentOid)
                .block());
    }

    @Test
    void loadChildList_shouldReturnNullMono_whenParentsIsEmpty() {
        assertNull(GqlBatchLoadHelper.loadChildList(
                        Set.of(),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block());
    }

    @Test
    void loadChildList_shouldUseEqualOp_whenSingleParent() {
        TestParent parent = new TestParent("p1");
        TestChild child = new TestChild("c1", "p1");
        when(context.get(USE_YN_KEY)).thenReturn(null);
        when(childService.list(any(SearchParam.class))).thenReturn(List.of(child));

        Map<TestParent, List<TestChild>> result = GqlBatchLoadHelper.loadChildList(
                        Set.of(parent),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(childService).list(captor.capture());

        SearchParam sp = captor.getValue();
        assertQueryLimit(sp);
        assertEquals(1, sp.getColumnList().size());
        SearchColumn column = sp.getColumnList().get(0);
        assertEquals(FK_COLUMN, column.getColumn());
        assertEquals("p1", column.getKeyword());
        assertEquals(OpType.EQUAL, column.getOpType());
        assertEquals(1, result.size());
        assertTrue(result.containsKey(parent));
        assertEquals(1, result.get(parent).size());
        assertEquals("c1", result.get(parent).get(0).getOid());
    }

    @Test
    void loadChildList_shouldUseInOpWithListKeyword_whenMultipleParents() {
        // H-5: IN keyword가 List<String>으로 직접 전달됨 (JSON 직렬화 없음)
        TestParent parent1 = new TestParent("p1");
        TestParent parent2 = new TestParent("p2");
        when(context.get(USE_YN_KEY)).thenReturn(null);
        when(childService.list(any(SearchParam.class)))
                .thenReturn(List.of(new TestChild("c1", "p1"), new TestChild("c2", "p2")));

        Map<TestParent, List<TestChild>> result = GqlBatchLoadHelper.loadChildList(
                        Set.of(parent1, parent2),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(childService).list(captor.capture());

        assertQueryLimit(captor.getValue());
        SearchColumn column = captor.getValue().getColumnList().get(0);
        assertEquals(FK_COLUMN, column.getColumn());
        assertEquals(OpType.IN, column.getOpType());
        // keyword가 List<String> 그대로
        assertTrue(column.getKeyword() instanceof List<?>);
        @SuppressWarnings("unchecked")
        List<String> keyword = (List<String>) column.getKeyword();
        assertEquals(Set.of("p1", "p2"), Set.copyOf(keyword));
        assertEquals(2, result.size());
        assertEquals("c1", result.get(parent1).get(0).getOid());
        assertEquals("c2", result.get(parent2).get(0).getOid());
    }

    @Test
    void loadChildList_shouldAddItemStatusFilter_whenContextHasUseYn() {
        TestParent parent = new TestParent("p1");
        when(context.get(USE_YN_KEY)).thenReturn(CmConst.YES);
        when(childService.list(any(SearchParam.class))).thenReturn(List.of(new TestChild("c1", "p1")));

        GqlBatchLoadHelper.loadChildList(
                        Set.of(parent),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(childService).list(captor.capture());
        assertQueryLimit(captor.getValue());
        // 구현은 statusContextKey 무관하게 "itemStatus" 컬럼명으로 추가함 (기존 동작 보존).
        assertTrue(captor.getValue().getColumnList().stream()
                .anyMatch(col -> "itemStatus".equals(col.getColumn())
                        && CmConst.YES.equals(col.getKeyword())
                        && col.getOpType() == OpType.EQUAL));
    }

    // ===== 컨텍스트 불변성 (peek 의미) =====

    @Test
    void loadChildList_shouldNotMutateContext_useYnPresent() {
        // 이 메소드는 컨텍스트를 mutation하지 않는다 (peek 의미).
        // 호출자가 컨텍스트 lifecycle을 관리한다 (GraphQL request-scoped).
        TestParent parent = new TestParent("p1");
        when(context.get(USE_YN_KEY)).thenReturn(CmConst.YES);
        when(childService.list(any(SearchParam.class))).thenReturn(List.of(new TestChild("c1", "p1")));

        GqlBatchLoadHelper.loadChildList(
                        Set.of(parent),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        // 어떤 mutation도 호출되지 않음
        verify(context, never()).put(any(), any());
        verify(context, never()).delete(any());
    }

    @Test
    void loadChildList_shouldNotMutateContext_useYnNull() {
        TestParent parent = new TestParent("p1");
        when(context.get(USE_YN_KEY)).thenReturn(null);
        when(childService.list(any(SearchParam.class))).thenReturn(List.of(new TestChild("c1", "p1")));

        GqlBatchLoadHelper.loadChildList(
                        Set.of(parent),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        verify(context, never()).put(any(), any());
        verify(context, never()).delete(any());
    }

    // ===== M-8: 청크 분할 검증 =====

    @Test
    void loadChildList_shouldChunkLargeParentSetAndCallServiceMultipleTimes() {
        // 1200개 부모 → CHUNK_SIZE=500 → 3 청크 (500+500+200)
        List<TestParent> parents =
                IntStream.range(0, 1200).mapToObj(i -> new TestParent("p" + i)).collect(Collectors.toList());
        // 각 부모에 대해 자식 1개씩 매핑
        List<TestChild> allChildren = parents.stream()
                .map(p -> new TestChild("c" + p.getOid(), p.getOid()))
                .collect(Collectors.toList());
        when(context.get(USE_YN_KEY)).thenReturn(CmConst.YES);
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            SearchParam searchParam = invocation.getArgument(0);
            List<?> parentOids = (List<?>) searchParam.getColumnList().get(0).getKeyword();
            Set<?> queriedOids = Set.copyOf(parentOids);
            return allChildren.stream()
                    .filter(child -> queriedOids.contains(child.getParentOid()))
                    .limit(searchParam.getLimit())
                    .toList();
        });

        Map<TestParent, List<TestChild>> result = GqlBatchLoadHelper.loadChildList(
                        Set.copyOf(parents),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        // 모든 청크에서 조회 한도와 부모·상태 조건을 유지하며 부모마다 정확히 한 자식을 반환한다.
        assertEquals(1200, result.size());
        for (TestParent parent : parents) {
            assertEquals(
                    List.of("c" + parent.getOid()),
                    result.get(parent).stream().map(TestChild::getOid).toList());
        }
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(childService, times(3)).list(captor.capture());
        List<Integer> chunkSizes = captor.getAllValues().stream()
                .map(searchParam -> {
                    assertQueryLimit(searchParam);
                    assertEquals(2, searchParam.getColumnList().size());
                    SearchColumn fk = searchParam.getColumnList().get(0);
                    assertEquals(FK_COLUMN, fk.getColumn());
                    assertEquals(OpType.IN, fk.getOpType());
                    SearchColumn status = searchParam.getColumnList().get(1);
                    assertEquals("itemStatus", status.getColumn());
                    assertEquals(OpType.EQUAL, status.getOpType());
                    assertEquals(CmConst.YES, status.getKeyword());
                    return ((List<?>) fk.getKeyword()).size();
                })
                .sorted()
                .toList();
        assertEquals(List.of(200, 500, 500), chunkSizes);
    }

    @Test
    void loadChildList_shouldRejectOversizedParentSetWithoutQuerying() {
        // 입력 한도 초과는 비동기 오류로 전달하며 자식 조회를 시작하지 않는다.
        Set<TestParent> parents =
                IntStream.range(0, 5_001).mapToObj(i -> new TestParent("p" + i)).collect(Collectors.toSet());
        assertLimitError(load(parents), "parent", "5000");
        verifyNoInteractions(childService);
    }

    @Test
    void loadChildList_shouldReturnEveryChildAtLimit() {
        TestParent parent = new TestParent("p0");
        stubChildRows(50_000, 0);

        // 정확히 한도에 도달하면 잘라내거나 오류를 내지 않는다.
        assertEquals(
                50_000,
                load(Set.of(parent)).block(Duration.ofSeconds(10)).get(parent).size());
        verify(childService).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldRejectSingleChunkOverChildLimit() {
        stubChildRows(50_002, 0);

        // 대역은 쿼리의 한도를 적용하므로 helper에는 초과 감지용 한 건까지 반환된다.
        assertLimitError(load(Set.of(new TestParent("p0"))), "child", "50000");
        verify(childService).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldRejectAggregateOverChildLimitAcrossChunks() {
        Set<TestParent> parents = IntStream.rangeClosed(0, 500)
                .mapToObj(i -> new TestParent("p" + i))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        stubChildRows(30_000, 20_001);

        // 각각 한도 이하라도 두 청크의 합계가 초과하면 부분 맵 없이 실패한다.
        assertLimitError(load(parents), "child", "50000");
        verify(childService, times(2)).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldResetChildLimitForEachSubscription() {
        TestParent parent = new TestParent("p0");
        stubChildRows(50_000, 0);
        Mono<Map<TestParent, List<TestChild>>> pending = load(Set.of(parent));

        // 같은 Mono를 두 번 구독해도 조회는 각각 실행되고, 첫 번째 합계가 두 번째에 남지 않는다.
        assertEquals(50_000, pending.block(Duration.ofSeconds(10)).get(parent).size());
        assertEquals(50_000, pending.block(Duration.ofSeconds(10)).get(parent).size());
        verify(childService, times(2)).list(any(SearchParam.class));
    }

    private Mono<Map<TestParent, List<TestChild>>> load(Set<TestParent> parents) {
        return GqlBatchLoadHelper.loadChildList(
                parents, context, USE_YN_KEY, FK_COLUMN, childService, TestParent::getOid, TestChild::getParentOid);
    }

    private void stubChildRows(int firstChunkSize, int lastChunkSize) {
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            SearchParam searchParam = invocation.getArgument(0);
            assertQueryLimit(searchParam);
            // 청크 완료 순서가 아닌 검색 키로 응답을 정한다. 대역은 요청된 반환 건수 한도를 지킨다.
            boolean lastChunk = "p500".equals(searchParam.getColumnList().get(0).getKeyword());
            int matchingRows = lastChunk ? lastChunkSize : firstChunkSize;
            return Collections.nCopies(
                    Math.min(matchingRows, searchParam.getLimit()), new TestChild("child", lastChunk ? "p500" : "p0"));
        });
    }

    private static void assertLimitError(Mono<?> pending, String category, String limit) {
        CmException exception = assertThrows(CmException.class, () -> pending.block(Duration.ofSeconds(10)));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        assertArrayEquals(new String[] {category, limit}, exception.getMsgArgs());
    }

    private static void assertQueryLimit(SearchParam searchParam) {
        assertFalse(searchParam.isAll());
        assertTrue(searchParam.isNeedPage());
        assertEquals(0, searchParam.getOffset());
        assertEquals(50_001, searchParam.getLimit());
    }

    @Test
    void loadChildList_shouldReturnEmptyLists_whenNoMatchingChildren() {
        TestParent parent1 = new TestParent("p1");
        TestParent parent2 = new TestParent("p2");
        when(context.get(USE_YN_KEY)).thenReturn(null);
        when(childService.list(any(SearchParam.class))).thenReturn(List.of());

        Map<TestParent, List<TestChild>> result = GqlBatchLoadHelper.loadChildList(
                        Set.of(parent1, parent2),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        assertEquals(2, result.size());
        assertTrue(result.get(parent1).isEmpty());
        assertTrue(result.get(parent2).isEmpty());
        verify(childService).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldRebindRequestContextOnWorker_whenBoundAtCallTime() {
        TestParent parent = new TestParent("p1");
        TestChild child = new TestChild("c1", "p1");
        CmRequestContext requestContext = new CmRequestContext("r1", "s1", "comp1", "tenant_a");
        Thread callerThread = Thread.currentThread();
        Set<TestParent> parents = new LinkedHashSet<>(Set.of(parent));
        GraphQLContext graphQLContext =
                GraphQLContext.newContext().of(USE_YN_KEY, CmConst.YES).build();
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            // 워커에서 조회하며 복제본이 아닌 호출 시점의 컨텍스트를 사용해야 한다.
            assertNotSame(callerThread, Thread.currentThread());
            assertSame(requestContext, CmScopedHelper.ctx());
            SearchParam searchParam = invocation.getArgument(0);
            assertEquals("p1", searchParam.getColumnList().get(0).getKeyword());
            assertEquals(CmConst.YES, searchParam.getColumnList().get(1).getKeyword());
            return List.of(child);
        });

        // 호출할 때만 바인딩하고 구독은 스코프 밖에서 시작해 캡처 시점을 검증한다.
        Mono<Map<TestParent, List<TestChild>>> pending = ScopedValue.where(CmScopedHelper.CTX, requestContext)
                .call(() -> GqlBatchLoadHelper.loadChildList(
                        parents,
                        graphQLContext,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid));

        // 구독 전 입력을 바꾸어도 부모 목록과 상태 필터는 호출 당시 값이어야 한다.
        parents.clear();
        graphQLContext.delete(USE_YN_KEY);
        assertNull(CmScopedHelper.ctx());
        assertEquals(Map.of(parent, List.of(child)), pending.block());
        verify(childService).list(any(SearchParam.class));
    }

    @Test
    void loadChildList_shouldQueryWithoutRequestContext_whenUnboundAtCallTime() {
        TestParent parent = new TestParent("p1");
        TestChild child = new TestChild("c1", "p1");
        when(context.get(USE_YN_KEY)).thenReturn(null);
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            // 요청 컨텍스트가 없으면 워커가 새로 만들지 않고 자식을 조회한다.
            assertNull(CmScopedHelper.ctx());
            return List.of(child);
        });

        assertNull(CmScopedHelper.ctx());
        Map<TestParent, List<TestChild>> result = GqlBatchLoadHelper.loadChildList(
                        Set.of(parent),
                        context,
                        USE_YN_KEY,
                        FK_COLUMN,
                        childService,
                        TestParent::getOid,
                        TestChild::getParentOid)
                .block();

        assertEquals(Map.of(parent, List.of(child)), result);
        verify(childService).list(any(SearchParam.class));
    }
}
