package com.nowone.cm.tree.impl;

import com.google.gson.reflect.TypeToken;
import com.nowone.cm.tree.CmPathNode;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNode;
import com.nowone.cm.util.json.JsonUtil;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class JsonMenuNodeService implements MenuNodeService {

    // Gson을 위한 List String type
    protected Type nodeListType = new TypeToken<List<CmPathNode>>() {}.getType();

    protected List<? extends PathNode> treeList = null;

    public JsonMenuNodeService() {}

    public JsonMenuNodeService(String menuStr) {
        this.treeList = JsonUtil.stringToType(menuStr, nodeListType);
    }

    @Override
    public boolean isFlat() {
        return false;
    }

    @Override
    public List<? extends PathNode> getList(Map<String, Object> params) {
        String menuStr = (String) params.get("menu");

        if (menuStr != null) {
            return JsonUtil.stringToType(menuStr, nodeListType);
        }

        return this.treeList;
    }
}
