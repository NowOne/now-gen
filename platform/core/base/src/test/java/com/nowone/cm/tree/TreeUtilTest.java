package com.nowone.cm.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TreeUtilTest {

    @Test
    void rejectsCircularParentRelationships() {
        CmPathNode first = new CmPathNode("A", "First", "B");
        CmPathNode second = new CmPathNode("B", "Second", "A");

        assertThrows(IllegalArgumentException.class, () -> TreeUtil.toTreeList(List.of(first, second)));
    }

    @Test
    void rejectsSelfParentRelationships() {
        // 부모 ID가 자신의 ID인 직접 순환도 조립 전에 거부한다.
        CmPathNode selfParent = new CmPathNode("self", "Self", "self");

        assertThrows(IllegalArgumentException.class, () -> TreeUtil.toTreeList(List.of(selfParent)));
    }

    @Test
    void keepsOrphansAsRootsAndSkipsBlankIds() {
        CmPathNode blankId = new CmPathNode("  ", "Blank", null);
        CmPathNode orphan = new CmPathNode("orphan", "Orphan", "missing");
        CmPathNode root = new CmPathNode("root", "Root", null);
        CmPathNode child = new CmPathNode("child", "Child", "orphan");

        List<PathNode> roots = TreeUtil.toTreeList(List.of(blankId, orphan, root, child));

        // 공백 ID는 제외하고 고아 노드와 일반 루트는 입력 순서를 유지한다.
        assertEquals(List.of(orphan, root), roots);
        assertEquals(List.of(child), orphan.getChildren());
    }

    @Test
    void rejectsDuplicateNodeIds() {
        CmPathNode first = new CmPathNode("A", "First", null);
        CmPathNode duplicate = new CmPathNode("A", "Duplicate", null);

        assertThrows(IllegalArgumentException.class, () -> TreeUtil.toTreeList(List.of(first, duplicate)));
    }

    @Test
    void rebuildingATreeRemovesStaleChildren() {
        CmPathNode root = new CmPathNode("root", "Root", null);
        CmPathNode child = new CmPathNode("child", "Child", "root");
        TreeUtil.convertToTree("root", List.of(root, child));

        TreeUtil.convertToTree("root", List.of(root));

        assertTrue(root.getChildren().isEmpty());
    }

    @Test
    void assemblesSubclassUsingItsVirtualAddChild() {
        TrackingNode root = new TrackingNode("root");
        CmPathNode child = new CmPathNode("child", "Child", "root");

        // 하위 클래스가 재정의한 연결 메서드는 조립 중에도 그대로 호출되어야 한다.
        assertEquals(List.of(root), TreeUtil.toTreeList(List.of(root, child)));
        assertEquals(List.of(child), root.getChildren());
        assertEquals(1, root.addChildCalls);
    }

    @Test
    void assemblesNodesWithSharedChildrenWithoutReplacingTheList() {
        CmPathNode first = new CmPathNode("A", "First", null);
        CmPathNode second = new CmPathNode("B", "Second", "A");
        CmPathNode third = new CmPathNode("C", "Third", null);
        List<CmPathNode> sharedChildren = new ArrayList<>();
        first.setChildren(sharedChildren);
        third.setChildren(sharedChildren);

        // 기존 가상 연결 경로는 공유 목록을 교체하지 않고 한 번만 추가한다.
        assertEquals(List.of(first, third), TreeUtil.toTreeList(List.of(first, second, third)));
        assertSame(sharedChildren, first.getChildren());
        assertSame(sharedChildren, third.getChildren());
        assertEquals(List.of(second), sharedChildren);
    }

    @Test
    void rejectsCircularTreeCreatedBySharedChildren() {
        CmPathNode first = new CmPathNode("A", "First", null);
        CmPathNode second = new CmPathNode("B", "Second", "A");
        CmPathNode third = new CmPathNode("C", "Third", "B");
        List<CmPathNode> sharedChildren = new ArrayList<>();
        first.setChildren(sharedChildren);
        third.setChildren(sharedChildren);

        // 부모 ID 자체는 비순환이지만 A에 B를 연결하면 공유 목록을 통해 C도 B를 가리킨다.
        // 이어서 B에 C를 연결하는 기존 가상 경로는 이 순환을 거부한다.
        IllegalArgumentException exception = assertThrowsExactly(
                IllegalArgumentException.class, () -> TreeUtil.toTreeList(List.of(first, second, third)));
        assertEquals("Adding child would create a circular tree: C", exception.getMessage());
        assertEquals(List.of(second), sharedChildren);
        assertTrue(second.getChildren().isEmpty());
    }

    @Test
    void assemblesWithMutableNonArrayListChildren() {
        CmPathNode root = new CmPathNode("root", "Root", null);
        CmPathNode stale = new CmPathNode("stale", "Stale", "root");
        CmPathNode child = new CmPathNode("child", "Child", "root");
        List<CmPathNode> children = new LinkedList<>(List.of(stale));
        root.setChildren(children);

        // 비표준 목록도 기존 목록을 초기화하고 같은 참조에 새 자식을 연결한다.
        assertEquals(List.of(root), TreeUtil.toTreeList(List.of(root, child)));
        assertSame(children, root.getChildren());
        assertEquals(List.of(child), children);
    }

    @Test
    void rejectsImmutableChildrenDuringClear() {
        CmPathNode root = new CmPathNode("root", "Root", null);
        CmPathNode child = new CmPathNode("child", "Child", "root");
        List<CmPathNode> children = List.of(child);
        root.setChildren(children);

        // 불변 목록을 교체해 조립하지 않고 기존 초기화 예외와 목록을 보존한다.
        assertThrowsExactly(UnsupportedOperationException.class, () -> TreeUtil.toTreeList(List.of(root, child)));
        assertSame(children, root.getChildren());
        assertEquals(List.of(child), children);
    }

    @Test
    void nodeRejectsAChildThatWouldCreateACycle() {
        CmPathNode first = new CmPathNode("A", "First", null);
        CmPathNode second = new CmPathNode("B", "Second", null);
        first.addChild(second);

        assertThrows(IllegalArgumentException.class, () -> second.addChild(first));
    }

    @Test
    void escapesScriptMarkupInRenderedTitle() {
        CmPathNode node = new CmPathNode("menu", "<script>", null);

        String html = TreeUtil.renderHtml(List.of(node));

        // 제목이 HTML 요소가 아닌 텍스트로 출력되는지 확인한다.
        assertTrue(html.contains("<p>&lt;script&gt;</p>"));
        assertTrue(!html.contains("<script>"));
    }

    private static class TrackingNode extends CmPathNode {
        private int addChildCalls;

        TrackingNode(String id) {
            super(id, id, null);
        }

        /** 가상 연결 호출을 기록한 뒤 기본 노드의 검사를 실행한다. */
        @Override
        public void addChild(PathNode node) {
            addChildCalls++;
            super.addChild(node);
        }
    }
}
