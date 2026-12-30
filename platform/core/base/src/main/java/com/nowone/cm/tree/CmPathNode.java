package com.nowone.cm.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 메뉴 또는 경로 트리를 구성하는 기본 노드.
 *
 * <p>자식 추가 시 현재 노드가 자식의 하위 트리에 이미 포함되어 있는지 검사하여 직접·간접 순환 참조를 차단한다.
 */
public class CmPathNode implements PathNode {
    private String id;
    private String name;
    private String parentId;
    private String objType;
    private String icon;
    private String i18n;

    private String status;
    private String path;

    private String redirect;

    private String custom1;
    private String custom2;

    List<CmPathNode> children = new ArrayList<>();

    public CmPathNode() {}

    public CmPathNode(String id, String name, String parentId) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public String getObjType() {
        return objType;
    }

    public void setObjType(String objType) {
        this.objType = objType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getI18n() {
        return i18n;
    }

    public void setI18n(String i18n) {
        this.i18n = i18n;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public List<CmPathNode> getChildren() {
        return children;
    }

    public void setChildren(List<CmPathNode> children) {
        this.children = children == null ? new ArrayList<>() : children;
    }

    /**
     * 자식 노드를 추가한다.
     *
     * <p>동일 객체 또는 현재 노드를 이미 포함한 하위 트리는 순환 구조가 되므로 거부한다. 동일 ID의 노드와 이미 등록된 자식은 중복
     * 추가하지 않는다.
     *
     * @param child 추가할 자식 노드
     * @throws IllegalArgumentException 자식 추가로 순환 트리가 생성되는 경우
     */
    public void addChild(CmPathNode child) {
        if (child == null) {
            return;
        }

        if (child == this || containsNode(child, this)) {
            throw new IllegalArgumentException("Adding child would create a circular tree: " + child.getId());
        }

        if (Objects.equals(this.id, child.getId())) {
            return;
        }

        if (!this.children.contains(child)) {
            this.children.add(child);
        }
    }

    /** 중복 ID와 순환 검증을 마친 TreeUtil 조립에서만 독립적인 기본 목록에 자식을 추가한다. */
    void appendValidatedChild(CmPathNode child) {
        children.add(child);
    }

    /** 객체 동일성을 기준으로 하위 트리에 대상 노드가 포함되어 있는지 반복 탐색한다. */
    private static boolean containsNode(CmPathNode root, CmPathNode target) {
        Set<CmPathNode> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<CmPathNode> stack = new ArrayDeque<>();
        stack.push(root);

        while (!stack.isEmpty()) {
            CmPathNode current = stack.pop();
            if (current == target) {
                return true;
            }
            if (visited.add(current)) {
                stack.addAll(current.children);
            }
        }
        return false;
    }

    @Override
    public void addChild(PathNode node) {
        addChild((CmPathNode) node);
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getCustom1() {
        return custom1;
    }

    public String getCustom2() {
        return custom2;
    }

    public void setCustom1(String custom1) {
        this.custom1 = custom1;
    }

    public void setCustom2(String custom2) {
        this.custom2 = custom2;
    }

    public String getRedirect() {
        return redirect;
    }

    public void setRedirect(String redirect) {
        this.redirect = redirect;
    }
}
