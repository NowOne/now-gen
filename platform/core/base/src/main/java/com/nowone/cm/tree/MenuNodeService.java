package com.nowone.cm.tree;

import java.util.List;
import java.util.Map;

public interface MenuNodeService {

    /**
     * children[] 있는지 여부
     * @return
     */
    boolean isFlat();

    List<? extends PathNode> getList(Map<String, Object> params);
}
