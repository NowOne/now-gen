package com.nowone.cm.tree;

import java.util.List;

public interface PathNode {

    public String getId();

    public String getParentId();

    public String getTitle();

    public void addChild(PathNode node);

    public List<? extends PathNode> getChildren();

    default void clearChildren() {
        getChildren().clear();
    }
}
