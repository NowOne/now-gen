package com.nowone.cm.tree;

import java.util.List;

public abstract class AbstractPathNodeService implements PathNodeService {

    /**
     * flat 목록을 tree 형태로 변경
     * @param flatNodeList
     * @return
     */
    @Override
    public List<? extends PathNode> flatToTreeList(List<? extends PathNode> flatNodeList) {
        return TreeUtil.toTreeList(flatNodeList);
    }
}
