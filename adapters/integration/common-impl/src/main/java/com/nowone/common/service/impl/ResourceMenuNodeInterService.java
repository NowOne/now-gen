package com.nowone.common.service.impl;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNode;
import java.util.List;
import java.util.Map;

public class ResourceMenuNodeInterService implements MenuNodeService {

    protected final AmModelInterService amModelInterService;

    private final CmClientResolver cmClientResolver;

    public ResourceMenuNodeInterService(AmModelInterService amModelInterService, CmClientResolver cmClientResolver) {
        this.amModelInterService = amModelInterService;
        this.cmClientResolver = cmClientResolver;
    }

    @Override
    public boolean isFlat() {
        return true;
    }

    @Override
    public List<? extends PathNode> getList(Map<String, Object> params) {
        String userOid = (String) params.get("userOid");

        String clientOid = cmClientResolver.require(userOid, (String) params.get("clientOid"));
        return amModelInterService.listMenus(userOid, clientOid);
    }
}
