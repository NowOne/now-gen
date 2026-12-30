package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.cm.action.abst.AbstractActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.cm.http.action.RestAction;
import java.util.Map;
import org.springframework.http.ResponseEntity;

public class RestActionRegistry extends AbstractActionRegistry<HttpParam, ResponseEntity<?>> {

    public RestActionRegistry(Map<String, RestAction> restActionMap) {

        if (restActionMap == null || restActionMap.isEmpty()) {
            return;
        }

        restActionMap.forEach(this::register);
    }
}
