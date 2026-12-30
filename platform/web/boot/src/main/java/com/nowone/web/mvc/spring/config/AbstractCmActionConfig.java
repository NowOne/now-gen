package com.nowone.web.mvc.spring.config;

import com.nowone.cm.action.InterAction;
import com.nowone.cm.action.impl.InterActionExecutor;
import com.nowone.cm.action.impl.InterActionRegistry;
import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.RestAction;
import com.nowone.web.mvc.cm.http.action.impl.DefaultHttpActionRegistry;
import com.nowone.web.mvc.cm.http.action.impl.HtmlActionExecutor;
import com.nowone.web.mvc.cm.http.action.impl.HtmlActionRegistry;
import com.nowone.web.mvc.cm.http.action.impl.RestActionExecutor;
import com.nowone.web.mvc.cm.http.action.impl.RestActionRegistry;
import com.nowone.web.mvc.spring.config.prop.HttpActionUrlNameProperties;
import java.util.HashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.validation.Validator;

public abstract class AbstractCmActionConfig {

    /* *************************************************
     * InterAction
     ************************************************* */

    @Bean("interActionExecutor")
    protected InterActionExecutor interActionExecutor(Map<String, InterAction> interActionMap) {
        InterActionRegistry interActionRegistry = new InterActionRegistry(interActionMap);

        return new InterActionExecutor(interActionRegistry);
    }

    /* *************************************************
     * HtmlAction
     ************************************************* */

    protected Map<String, Validator> getValidatorMap() {
        return new HashMap<>();
    }

    @Bean("httpActionRegistry")
    protected HttpActionRegistry httpActionRegistry(HttpActionUrlNameProperties properties) {
        Map<String, Validator> validatorMap = getValidatorMap();

        return new DefaultHttpActionRegistry(properties.getUrlMapping(), validatorMap);
    }

    @Bean("htmlActionExecutor")
    protected HtmlActionExecutor htmlActionExecutor(Map<String, HtmlAction> htmlActionMap) {
        HtmlActionRegistry htmlActionRegistry = new HtmlActionRegistry(htmlActionMap);

        return new HtmlActionExecutor(htmlActionRegistry);
    }

    @Bean("restActionExecutor")
    protected RestActionExecutor restActionExecutor(Map<String, RestAction> restActionMap) {
        RestActionRegistry restActionRegistry = new RestActionRegistry(restActionMap);

        return new RestActionExecutor(restActionRegistry);
    }
}
