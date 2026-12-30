package com.nowone.web.mvc.spring.security;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.util.StringCheck;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

public class SecurityWebAuthenticationDetails extends WebAuthenticationDetails {

    private static final long serialVersionUID = 1L;

    private boolean isEncrypt = false;

    private transient HttpServletRequest request;

    private String remotIp;

    public SecurityWebAuthenticationDetails(HttpServletRequest request) {
        super(request);

        this.request = request;

        String isEncStr = request.getParameter(CmParam.IS_ENC_BY_SERVER_KEY);

        if (!StringCheck.isEmpty(isEncStr) && CmConst.YES.equalsIgnoreCase(isEncStr)) {
            this.isEncrypt = true;
        }

        this.remotIp = HttpUtil.getRemoteIp(request);
    }

    public boolean isEncrypt() {
        return isEncrypt;
    }

    public String getParameter(String name) {
        return request.getParameter(name);
    }

    public String getHeader(String name) {
        return request.getHeader(name);
    }

    public String getRemoteIp() {
        return remotIp;
    }

    public HttpServletRequest getRequest() {
        return this.request;
    }

    public void setAttribute(String name, String value) {

        if (name != null && value != null) {
            this.request.setAttribute(name, value);
        }
    }

    public void setSessionAttribute(String name, String value) {

        if (name != null && value != null) {
            this.request.getSession().setAttribute(name, value);
        }
    }
}
