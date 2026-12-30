package com.nowone.cm.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

/** 실제 DB 없이 배치 한도에서 조회 수, 부모별 반환 목록, 동시 조회 수를 검증합니다. */
@ExtendWith(MockitoExtension.class)
class GqlBatchLoadHelperCostTest {

    private static final String FK_COLUMN = "parentOid";
    private static final int CHUNK_SIZE = 500;
    private static final int QUERY_LIMIT = 50_001;
    private static final int TIMEOUT_SECONDS = 15;

    @Mock
    private GqlService<TestChild, String> childService;

    private record TestParent(String oid) {}

    private record TestChild(String parentOid, int rowIndex) {}

    @Test
    void shouldQueryOnceFor499Parents() {
        assertChunkBoundary(499, 1);
    }

    @Test
    void shouldQueryOnceFor500Parents() {
        assertChunkBoundary(500, 1);
    }

    @Test
    void shouldQueryTwiceFor501Parents() {
        assertChunkBoundary(501, 2);
    }

    @Test
    void shouldReturn50000ChildrenFor5000ParentsWithTwoConcurrentQueries() throws Exception {
        Set<TestParent> parents = createParents(5_000);
        QueryProbe queryProbe = new QueryProbe(true);
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            SearchParam searchParam = invocation.getArgument(0);
            return queryProbe.list(searchParam);
        });

        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
        long heapBefore = memoryMXBean.getHeapMemoryUsage().getUsed();
        CompletableFuture<Map<TestParent, List<TestChild>>> pending =
                load(parents).toFuture();
        try {
            // 첫 두 조회를 반환 전에 멈춰 두 조회가 동시에 실행 중인 상태를 관찰한다.
            assertTrue(queryProbe.firstTwoEntered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "첫 두 조회가 진입하지 않음");
            assertEquals(2, queryProbe.active.get());
        } finally {
            queryProbe.releaseFirstTwo.countDown();
        }
        Map<TestParent, List<TestChild>> result = pending.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        long heapAfter = memoryMXBean.getHeapMemoryUsage().getUsed();

        int returnedRows = assertMappings(parents, result);
        assertEquals(50_000, returnedRows);
        assertEquals(50_000, queryProbe.createdRows.get());
        assertEquals(2, queryProbe.maxActive.get());
        assertProbe(parents, queryProbe, 10, returnedRows);

        // 반환 맵을 보유한 시점의 JVM 관찰값이며 GC/환경에 따라 달라진다. 힙 상한이나 피크를 검증하지 않는다.
        System.out.printf(
                "batch-cost parents=%d queries=%d returnedRows=%d createdObjects=%d maxActive=%d "
                        + "heapUsedBeforeBytes=%d heapUsedAfterBytes=%d%n",
                result.size(),
                queryProbe.queries.get(),
                returnedRows,
                queryProbe.createdRows.get(),
                queryProbe.maxActive.get(),
                heapBefore,
                heapAfter);
    }

    private void assertChunkBoundary(int parentCount, int expectedQueries) {
        Set<TestParent> parents = createParents(parentCount);
        QueryProbe queryProbe = new QueryProbe(false);
        when(childService.list(any(SearchParam.class))).thenAnswer(invocation -> {
            SearchParam searchParam = invocation.getArgument(0);
            return queryProbe.list(searchParam);
        });

        // 경계 사례에서도 자식이 없는 부모, 한 건인 부모, 여러 건인 부모를 모두 확인한다.
        Map<TestParent, List<TestChild>> result = load(parents).block(Duration.ofSeconds(TIMEOUT_SECONDS));
        int returnedRows = assertMappings(parents, result);
        assertProbe(parents, queryProbe, expectedQueries, returnedRows);
    }

    private void assertProbe(Set<TestParent> parents, QueryProbe queryProbe, int expectedQueries, int returnedRows) {
        verify(childService, times(expectedQueries)).list(any(SearchParam.class));
        assertEquals(expectedQueries, queryProbe.queries.get());
        assertEquals(parents.size(), queryProbe.queriedParents.size());
        assertEquals(returnedRows, queryProbe.createdRows.get());
        assertEquals(0, queryProbe.active.get());
    }

    private Mono<Map<TestParent, List<TestChild>>> load(Set<TestParent> parents) {
        return GqlBatchLoadHelper.loadChildList(
                parents, null, null, FK_COLUMN, childService, TestParent::oid, TestChild::parentOid);
    }

    private static Set<TestParent> createParents(int count) {
        Set<TestParent> parents = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            parents.add(new TestParent(Integer.toString(i)));
        }
        return parents;
    }

    private static int childCount(String parentOid) {
        // 첫 세 부모만 0/1/29건으로 배분한다. 나머지는 각 10건이므로 5,000부모에서 합계는 50,000건이다.
        return switch (parentOid) {
            case "0" -> 0;
            case "1" -> 1;
            case "2" -> 29;
            default -> 10;
        };
    }

    private static int assertMappings(Set<TestParent> parents, Map<TestParent, List<TestChild>> result) {
        assertNotNull(result);
        assertEquals(parents, result.keySet());
        int returnedRows = 0;
        for (TestParent parent : parents) {
            List<TestChild> children = result.get(parent);
            assertEquals(childCount(parent.oid()), children.size());
            for (int i = 0; i < children.size(); i++) {
                TestChild child = children.get(i);
                assertEquals(parent.oid(), child.parentOid());
                assertEquals(i, child.rowIndex());
            }
            returnedRows += children.size();
        }
        return returnedRows;
    }

    /** 입력 검색 조건으로만 자식을 만들고, 구독 중 서비스 진입 수와 생성 건수를 별도로 기록합니다. */
    private static final class QueryProbe {
        private final boolean gateFirstTwo;
        private final CountDownLatch firstTwoEntered = new CountDownLatch(2);
        private final CountDownLatch releaseFirstTwo = new CountDownLatch(1);
        private final AtomicInteger queries = new AtomicInteger();
        private final AtomicInteger active = new AtomicInteger();
        private final AtomicInteger maxActive = new AtomicInteger();
        private final AtomicInteger createdRows = new AtomicInteger();
        private final Set<String> queriedParents = ConcurrentHashMap.newKeySet();

        private QueryProbe(boolean gateFirstTwo) {
            this.gateFirstTwo = gateFirstTwo;
        }

        private List<TestChild> list(SearchParam searchParam) throws InterruptedException {
            int current = active.incrementAndGet();
            try {
                maxActive.accumulateAndGet(current, Math::max);
                int queryNumber = queries.incrementAndGet();
                if (gateFirstTwo && queryNumber <= 2) {
                    firstTwoEntered.countDown();
                    assertTrue(releaseFirstTwo.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "조회 해제 신호를 받지 못함");
                }
                return createRows(searchParam);
            } finally {
                active.decrementAndGet();
            }
        }

        private List<TestChild> createRows(SearchParam searchParam) {
            assertFalse(searchParam.isAll());
            assertTrue(searchParam.isNeedPage());
            assertEquals(0, searchParam.getOffset());
            assertEquals(QUERY_LIMIT, searchParam.getLimit());
            assertEquals(1, searchParam.getColumnList().size());
            SearchColumn fk = searchParam.getColumnList().getFirst();
            assertEquals(FK_COLUMN, fk.getColumn());
            List<?> parentOids;
            if (fk.getOpType() == OpType.EQUAL) {
                parentOids = List.of(assertInstanceOf(String.class, fk.getKeyword()));
            } else {
                assertEquals(OpType.IN, fk.getOpType());
                parentOids = assertInstanceOf(List.class, fk.getKeyword());
                assertTrue(parentOids.size() >= 2 && parentOids.size() <= CHUNK_SIZE);
            }

            // 반환 한도를 지키고 각 행을 별도 객체로 생성한다. 실제 SQL 읽기량을 모사하지는 않는다.
            List<TestChild> children = new ArrayList<>();
            for (Object keyword : parentOids) {
                String parentOid = assertInstanceOf(String.class, keyword);
                assertTrue(queriedParents.add(parentOid), "중복으로 조회된 부모: " + parentOid);
                int count = childCount(parentOid);
                for (int i = 0; i < count && children.size() < searchParam.getLimit(); i++) {
                    children.add(new TestChild(parentOid, i));
                }
            }
            createdRows.addAndGet(children.size());
            return children;
        }
    }
}
