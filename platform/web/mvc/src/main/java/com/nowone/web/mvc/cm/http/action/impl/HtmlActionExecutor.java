package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.cm.action.abst.AbstractActionExecutor;
import com.nowone.web.cm.http.action.HttpParam;

public class HtmlActionExecutor extends AbstractActionExecutor<HttpParam, String> {

    public HtmlActionExecutor(HtmlActionRegistry registry) {
        super(registry);
    }
}
