package com.nowone.cm.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TreeAssemblyPerformanceTest {

    private static final int WARMUP_ITERATIONS = 5;
    private static final int MEASURED_ITERATIONS = 20;

    @Test
    void measuresStarAssembly() {
        measure(Shape.STAR);
    }

    @Test
    void measuresLeafFirstChainAssembly() {
        measure(Shape.CHAIN);
    }

    private static void measure(Shape shape) {
        for (int size : new int[] {100, 500, 1_000}) {
            for (int i = 0; i < WARMUP_ITERATIONS; i++) {
                TreeUtil.toTreeList(createNodes(shape, size));
            }

            int expectedNodes = shape == Shape.STAR ? size + 1 : size;
            int expectedEdges = expectedNodes - 1;
            long[] samples = new long[MEASURED_ITERATIONS];
            for (int i = 0; i < samples.length; i++) {
                List<CmPathNode> input = createNodes(shape, size);
                // 입력 생성과 구조 검증을 제외하고 조립만 측정한다.
                long start = System.nanoTime();
                List<PathNode> roots = TreeUtil.toTreeList(input);
                samples[i] = System.nanoTime() - start;
                assertShape(input, roots, expectedNodes, expectedEdges);
            }

            // 같은 노드 목록을 연속 조립해도 자식이 중복되거나 순서가 바뀌지 않아야 한다.
            List<CmPathNode> input = createNodes(shape, size);
            assertShape(input, TreeUtil.toTreeList(input), expectedNodes, expectedEdges);
            assertShape(input, TreeUtil.toTreeList(input), expectedNodes, expectedEdges);

            Arrays.sort(samples);
            int middle = samples.length / 2;
            long medianNanos = (samples[middle - 1] + samples[middle]) / 2;
            System.out.printf("OBS tree-assembly shape=%s n=%d median-nanos=%d%n", shape, size, medianNanos);
            printBaselineModel(shape, size, expectedEdges);
        }
    }

    private static List<CmPathNode> createNodes(Shape shape, int size) {
        List<CmPathNode> nodes = new ArrayList<>();
        if (shape == Shape.STAR) {
            nodes.add(node(0, null));
            for (int i = 1; i <= size; i++) {
                nodes.add(node(i, nodeId(0)));
            }
        } else {
            // 잎을 먼저 연결하여 뒤에 연결되는 자식이 이미 조립된 하위 트리를 갖게 한다.
            for (int i = size - 1; i > 0; i--) {
                nodes.add(node(i, nodeId(i - 1)));
            }
            nodes.add(node(0, null));
        }
        return nodes;
    }

    private static CmPathNode node(int id, String parentId) {
        String nodeId = nodeId(id);
        return new CmPathNode(nodeId, nodeId, parentId);
    }

    private static String nodeId(int id) {
        return "node-" + id;
    }

    private static void assertShape(
            List<CmPathNode> input, List<PathNode> roots, int expectedNodes, int expectedEdges) {
        assertEquals(1, roots.size());
        assertEquals(nodeId(0), roots.getFirst().getId());

        // 부모별 기대 자식 목록은 출력이 아니라 원본 입력의 순서에서 얻는다.
        Map<String, List<CmPathNode>> expectedChildren = new HashMap<>();
        for (CmPathNode node : input) {
            expectedChildren
                    .computeIfAbsent(node.getParentId(), (String parentId) -> new ArrayList<>())
                    .add(node);
        }

        Deque<PathNode> pending = new ArrayDeque<>(roots);
        int nodes = 0;
        int edges = 0;
        while (!pending.isEmpty()) {
            PathNode parent = pending.removeFirst();
            List<? extends PathNode> children = parent.getChildren();
            assertEquals(expectedChildren.getOrDefault(parent.getId(), List.of()), children, parent.getId());
            assertTrue(++nodes <= expectedNodes, "동일한 노드를 반복 방문했습니다.");
            edges += children.size();
            pending.addAll(children);
        }
        assertEquals(expectedNodes, nodes);
        assertEquals(expectedEdges, edges);
    }

    private static void printBaselineModel(Shape shape, int size, int edges) {
        // 계측 카운터가 아니다. containsNode가 꺼내는 하위 노드(연결할 자식 포함)를 합산한다.
        // 별형: 간선마다 잎 1회 방문, 이미 연결한 형제 0..N-1개 비교.
        // 체인: 이미 조립된 하위 트리 1..N-1개 노드 방문, 기존 형제 없음.
        long triangular = (long) size * (size - 1) / 2;
        long descendantVisits = shape == Shape.STAR ? edges : triangular;
        long siblingComparisons = shape == Shape.STAR ? triangular : 0;
        System.out.printf(
                "MODEL baseline-descendant-visits=%d baseline-sibling-contains-comparisons=%d "
                        + "shape=%s n=%d edges=%d expected-post-change-links=%d "
                        + "expected-post-change-extra-descendant-searches=0 (computed, not instrumented)%n",
                descendantVisits, siblingComparisons, shape, size, edges, edges);
    }

    private enum Shape {
        STAR,
        CHAIN
    }
}
