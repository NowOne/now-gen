package com.nowone.web.mvc.spring.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

public class SecurityWebAuthenticationDetailsSource extends WebAuthenticationDetailsSource {

    @Override
    public SecurityWebAuthenticationDetails buildDetails(HttpServletRequest request) {
        return new SecurityWebAuthenticationDetails(request);
    }
}
