package com.nowone.web.mvc.cm.http;

import com.nowone.web.cm.http.CmWebRequest;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CmWebMvcRequest implements CmWebRequest {

    protected final HttpServletRequest request;

    protected final Map<String, String> extraParams = new HashMap<>();

    public CmWebMvcRequest(HttpServletRequest request) {
        this(request, null);
    }

    public CmWebMvcRequest(HttpServletRequest request, Map<String, String> extraParams) {
        this.request = request;

        if (extraParams != null) {
            this.extraParams.putAll(extraParams);
        }
    }

    protected HttpServletRequest getHttpServletRequest() {
        return request;
    }

    @Override
    public List<String> getHeaders(String name) {

        Enumeration<String> enumeration = request.getHeaders(name);

        if (enumeration == null) {
            return new ArrayList<>();
        }

        return Collections.list(enumeration);
    }

    @Override
    public String getHeader(String name) {
        return request.getHeader(name);
    }

    @Override
    public List<String> getParams(String name) {
        String[] strArr = request.getParameterValues(name);
        if (strArr == null) {
            return new ArrayList<>();
        }

        return Arrays.asList(strArr);
    }

    @Override
    public String getParam(String name) {
        String value = getParameter(name);

        return value != null ? value : getExtraParam(name);
    }

    @Override
    public List<String> getCookieValues(String name) {
        Cookie[] cookieArr = request.getCookies();

        List<String> list = new ArrayList<>();
        if (cookieArr == null || cookieArr.length < 1) {
            return list;
        }

        for (Cookie c : cookieArr) {
            if (c.getName().equals(name)) {
                list.add(c.getValue());
            }
        }

        return list;
    }

    @Override
    public String getCookieValue(String name) {
        Cookie[] cookieArr = request.getCookies();

        if (cookieArr == null || cookieArr.length < 1) {
            return null;
        }

        for (Cookie c : cookieArr) {
            if (c.getName().equals(name)) {
                return c.getValue();
            }
        }

        return null;
    }

    @Override
    public void clear() {
        extraParams.clear();
    }

    public String getParameter(String name) {
        return request.getParameter(name);
    }

    public String getExtraParam(String name) {
        return extraParams.get(name);
    }

    @SuppressWarnings("unchecked")
    public <T> T getRequestAttr(String name) {
        return (T) request.getAttribute(name);
    }

    @SuppressWarnings("unchecked")
    public <T> T getSessionAttr(String name) {
        return (T) request.getSession().getAttribute(name);
    }

    public void setRequestAttr(String name, Object value) {
        request.setAttribute(name, value);
    }

    public void setSessionAttr(String name, Object value) {
        request.getSession().setAttribute(name, value);
    }
}
