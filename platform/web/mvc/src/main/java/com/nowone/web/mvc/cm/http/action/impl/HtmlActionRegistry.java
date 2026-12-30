package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.cm.action.abst.AbstractActionRegistry;
import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.cm.http.action.HttpParam;
import java.util.Map;

public class HtmlActionRegistry extends AbstractActionRegistry<HttpParam, String> {

    public HtmlActionRegistry(Map<String, HtmlAction> htmlActionMap) {

        if (htmlActionMap == null || htmlActionMap.isEmpty()) {
            return;
        }

        htmlActionMap.forEach(this::register);
    }
}
