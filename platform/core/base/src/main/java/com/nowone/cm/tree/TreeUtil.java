package com.nowone.cm.tree;

import com.nowone.cm.util.HtmlEscapeUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 부모 ID를 가진 평면 노드 목록을 안전한 트리 구조로 변환한다.
 *
 * <p>트리를 연결하기 전에 중복 ID와 부모 관계의 순환을 검사한다. 변환을 반복해도 이전 자식 노드가 남지 않도록 기존 children을
 * 초기화한 후 다시 연결한다.
 */
public class TreeUtil {

    private TreeUtil() {}

    /**
     * 평면 노드 목록을 트리로 연결하고 루트 노드 목록을 반환한다.
     *
     * <p>부모가 목록에 없는 노드는 루트로 취급한다. {@code null} 노드와 비어 있는 ID는 건너뛴다.
     *
     * @param flatNodeList 변환할 평면 노드 목록
     * @return 연결이 끝난 루트 노드 목록
     * @throws IllegalArgumentException 중복 ID 또는 순환 부모 관계가 발견된 경우
     */
    public static List<PathNode> toTreeList(List<? extends PathNode> flatNodeList) {
        List<PathNode> rootNodes = new ArrayList<>();

        if (flatNodeList == null || flatNodeList.isEmpty()) {
            return rootNodes;
        }

        Map<String, PathNode> idMap = createNodeIndex(flatNodeList);
        validateNoCycles(idMap);
        boolean useDirectAppend = canAppendDirectly(flatNodeList, idMap.size());

        for (PathNode node : flatNodeList) {
            if (node == null || isBlank(node.getId())) {
                continue;
            }

            node.clearChildren();
        }

        for (PathNode node : flatNodeList) {
            if (node == null || isBlank(node.getId())) {
                continue;
            }

            String parentId = node.getParentId();

            if (isBlank(parentId)) {
                rootNodes.add(node);
                continue;
            }

            PathNode parent = idMap.get(parentId);

            if (parent == null) {
                rootNodes.add(node);
                continue;
            }

            if (useDirectAppend) {
                ((CmPathNode) parent).appendValidatedChild((CmPathNode) node);
            } else {
                parent.addChild(node);
            }
        }

        return rootNodes;
    }

    /** 기본 노드와 서로 독립적인 기본 자식 목록으로만 구성된 경우에 한해 직접 연결한다. */
    private static boolean canAppendDirectly(List<? extends PathNode> nodes, int indexedNodeCount) {
        Set<List<?>> childrenLists = Collections.newSetFromMap(new IdentityHashMap<>(indexedNodeCount));
        for (PathNode node : nodes) {
            if (node == null) {
                continue;
            }
            // 사용자 구현의 ID는 호출마다 달라질 수 있어, 인덱스 밖에 있더라도 가상 연결을 유지한다.
            if (node.getClass() != CmPathNode.class) {
                return false;
            }
            if (isBlank(node.getId())) {
                continue;
            }
            List<? extends PathNode> children = node.getChildren();
            if (children == null || children.getClass() != ArrayList.class || !childrenLists.add(children)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 평면 목록을 트리로 변환한 후 요청한 ID의 노드를 반환한다.
     *
     * @param rootId 반환할 노드 ID
     * @param flatNodeList 변환할 평면 노드 목록
     * @return 일치하는 노드, 목록이 비었거나 ID를 찾지 못하면 {@code null}
     * @throws IllegalArgumentException 중복 ID 또는 순환 부모 관계가 발견된 경우
     */
    public static PathNode convertToTree(String rootId, List<PathNode> flatNodeList) {
        if (flatNodeList == null || flatNodeList.isEmpty()) {
            return null;
        }

        toTreeList(flatNodeList);
        for (PathNode node : flatNodeList) {
            if (node != null && Objects.equals(node.getId(), rootId)) {
                return node;
            }
        }

        return null;
    }

    /** 노드 ID 인덱스를 만들며, 덮어쓰기로 구조가 달라지는 것을 막기 위해 중복 ID를 거부한다. */
    private static Map<String, PathNode> createNodeIndex(List<? extends PathNode> nodes) {
        Map<String, PathNode> idMap = new HashMap<>();
        for (PathNode node : nodes) {
            if (node == null || isBlank(node.getId())) {
                continue;
            }

            PathNode previous = idMap.putIfAbsent(node.getId(), node);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate node id: " + node.getId());
            }
        }
        return idMap;
    }

    /**
     * 각 노드에서 부모 방향으로 탐색하여 순환을 확인한다.
     *
     * <p>재귀 대신 반복 탐색을 사용하여 깊은 트리에서도 검사 과정의 스택 오버플로를 방지한다.
     */
    private static void validateNoCycles(Map<String, PathNode> idMap) {
        Map<String, VisitState> states = new HashMap<>();

        for (PathNode start : idMap.values()) {
            if (states.get(start.getId()) == VisitState.VISITED) {
                continue;
            }

            List<PathNode> path = new ArrayList<>();
            PathNode current = start;
            while (current != null) {
                VisitState state = states.get(current.getId());
                if (state == VisitState.VISITING) {
                    throw new IllegalArgumentException("Circular parent relationship at node: " + current.getId());
                }
                if (state == VisitState.VISITED) {
                    break;
                }

                states.put(current.getId(), VisitState.VISITING);
                path.add(current);
                current = idMap.get(current.getParentId());
            }

            for (PathNode node : path) {
                states.put(node.getId(), VisitState.VISITED);
            }
        }
    }

    private enum VisitState {
        VISITING,
        VISITED
    }

    public static String renderHtml(List<? extends PathNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return "";
        }

        StringBuilder html = new StringBuilder();
        appendHtml(html, nodes);
        return html.toString();
    }

    private static void appendHtml(StringBuilder html, List<? extends PathNode> nodes) {
        for (PathNode node : nodes) {
            if (node == null) {
                continue;
            }

            List<? extends PathNode> children = node.getChildren();
            boolean hasChildren = children != null && !children.isEmpty();

            html.append("<li class=\"nav-item\">\n");
            html.append("  <a href=\"#\" class=\"nav-link\">\n");
            html.append("    <i class=\"nav-icon bi bi-speedometer\"></i>\n");
            html.append("    <p>").append(HtmlEscapeUtil.escapeText(node.getTitle()));

            if (hasChildren) {
                html.append(" <i class=\"nav-arrow bi bi-chevron-right\"></i>");
            }

            html.append("</p>\n");
            html.append("  </a>\n");

            if (hasChildren) {
                html.append("  <ul class=\"nav nav-treeview ps-3\">\n");
                appendHtml(html, children);
                html.append("  </ul>\n");
            }

            html.append("</li>\n");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
