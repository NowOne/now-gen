package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.web.cm.http.action.abst.AbstractHttpActionRegistry;
import java.util.Map;
import org.springframework.validation.Validator;

public class DefaultHttpActionRegistry extends AbstractHttpActionRegistry {

    public DefaultHttpActionRegistry(Map<String, String> urlMapping, Map<String, Validator> validatorMap) {
        super(urlMapping, validatorMap);
    }
}
