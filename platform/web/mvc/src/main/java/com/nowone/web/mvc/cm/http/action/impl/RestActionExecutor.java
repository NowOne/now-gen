package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.cm.action.abst.AbstractActionExecutor;
import com.nowone.web.cm.http.action.HttpParam;
import org.springframework.http.ResponseEntity;

public class RestActionExecutor extends AbstractActionExecutor<HttpParam, ResponseEntity<?>> {

    public RestActionExecutor(RestActionRegistry registry) {
        super(registry);
    }
}
