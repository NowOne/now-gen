package com.nowone.cm.client;

public class CmClientApiManager extends AbstractClientApiManager {

    public static final CmClientApiManager _this = new CmClientApiManager();

    private CmClientApiManager() {}

    public static CmClientApiManager getInstance() {
        return _this;
    }
}
