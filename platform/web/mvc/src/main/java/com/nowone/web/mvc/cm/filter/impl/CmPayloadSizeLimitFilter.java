package com.nowone.web.mvc.cm.filter.impl;

import com.nowone.web.mvc.cm.filter.AbstractWebmvcFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CmPayloadSizeLimitFilter extends AbstractWebmvcFilter {

    // 허용할 최대 바이트 크기(MB) (예: 5MB = 5 * 1024 * 1024)
    private final long maxAllowSize;

    public CmPayloadSizeLimitFilter(long maxAllowSize) {

        if (maxAllowSize < 1 || maxAllowSize > 100) {
            maxAllowSize = 5;
        }

        this.maxAllowSize = maxAllowSize * 1024 * 1024;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // POST, PUT 등 본문이 존재하는 요청에 대해 Content-Length 검사
        String method = httpRequest.getMethod();
        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) {
            long contentLength = httpRequest.getContentLengthLong();

            // 선언된 Content-Length가 상한을 넘을 때만 차단하며, 길이 미지정 요청의 본문은 읽지 않는다.
            if (contentLength > maxAllowSize) {
                String requestUri = httpRequest.getRequestURI();

                log.error(
                        "Request payload is too large. URL: [{} {}], size: {} bytes",
                        method,
                        requestUri,
                        contentLength);

                httpResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400 에러
                httpResponse.getWriter().write("Bad Request.");
                return; // 요청 중단
            }
        }

        filterChain.doFilter(request, response);
    }
}
