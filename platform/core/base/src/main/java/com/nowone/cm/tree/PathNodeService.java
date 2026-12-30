package com.nowone.cm.tree;

import java.util.List;
import java.util.Map;

public interface PathNodeService {

    /**
     * Tree 구조가 목록으로 돌려준다.
     * @param type
     * @param flatNodeList
     * @return
     */
    public List<? extends PathNode> flatToTreeList(List<? extends PathNode> flatNodeList);

    /**
     * 화면에 볼 구조로 변경한다.
     * @param treeList
     * @param params 추가 정보
     * @param isFlat 자식노드를 내부에 가지고 있지 않은 treeList
     * @return
     */
    public String render(List<? extends PathNode> treeList, Map<String, String> params, boolean isFlat);
}
