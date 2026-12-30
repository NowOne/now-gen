package com.nowone.web.mvc.cm.http;

import com.nowone.web.cm.http.CmWebExchange;
import com.nowone.web.cm.http.CmWebRequest;
import com.nowone.web.cm.http.CmWebResponse;

public class CmWebMvcExchange implements CmWebExchange {

    private final CmWebMvcRequest request;

    private final CmWebMvcResponse response;

    public CmWebMvcExchange(CmWebMvcRequest request, CmWebMvcResponse response) {
        this.request = request;
        this.response = response;
    }

    @Override
    public CmWebRequest getRequest() {
        return request;
    }

    @Override
    public CmWebResponse getResponse() {
        return response;
    }

    @Override
    public void clear() {
        request.clear();
        response.clear();
    }

    @Override
    public <T> T getRequestAttr(String name) {
        return request.getRequestAttr(name);
    }

    @Override
    public <T> T getSessionAttr(String name) {
        return request.getSessionAttr(name);
    }

    @Override
    public String getParam(String name) {
        return request.getParam(name);
    }

    public void setRequestAttr(String name, Object value) {
        request.setRequestAttr(name, value);
    }

    public void setSessionAttr(String name, Object value) {
        request.setSessionAttr(name, value);
    }
}
