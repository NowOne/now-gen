package com.nowone.web.mvc.cm.http;

import com.nowone.web.cm.http.CmWebResponse;
import jakarta.servlet.http.HttpServletResponse;

public class CmWebMvcResponse implements CmWebResponse {

    protected final HttpServletResponse response;

    public CmWebMvcResponse(HttpServletResponse response) {
        this.response = response;
    }

    protected HttpServletResponse getHttpServletResponse() {
        return response;
    }

    @Override
    public void clear() {}
}
