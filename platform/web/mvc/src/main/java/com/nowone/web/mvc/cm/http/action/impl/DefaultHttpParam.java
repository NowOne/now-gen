package com.nowone.web.mvc.cm.http.action.impl;

import com.nowone.web.cm.http.action.abst.AbstractHttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

public class DefaultHttpParam extends AbstractHttpParam {

    public DefaultHttpParam(HttpServletRequest request, HttpServletResponse response) {

        this(request, response, null);
    }

    public DefaultHttpParam(HttpServletRequest request, HttpServletResponse response, Model model) {

        this(request, response, model, null);
    }

    public DefaultHttpParam(
            HttpServletRequest request, HttpServletResponse response, Model model, Validator validator) {
        super(request, response, model, validator);
    }
}
