package com.nowone.web.mvc.cm.filter.impl;

import com.nowone.web.mvc.cm.filter.AbstractWebmvcFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CmCspFilter extends AbstractWebmvcFilter {

    private static final String DEFAULT_CSP = String.join(
            "; ",
            // "default-src 'self'", // 기본적으로 모든 리소스는 자기 자신만 허용
            // "script-src 'self' 'unsafe-eval'", // 외부 스크립트 및 인라인 스크립트(<script>...</script>) 전면 차단
            // "style-src 'self'", // 인라인 스타일(<style> 또는 style="") 차단
            // "style-src-attr 'unsafe-inline'",
            // "img-src 'self' data:", // 이미지는 자기 자신만 (data: URI나 외부 이미지 차단)
            // "font-src 'self'",                             // 폰트도 자기 자신만
            "object-src 'none'" // <object>, <embed>, <applet> 태그 완전 차단 (강력 권장)
            // "base-uri 'self'",                             // <base> 태그를 이용한 조작 방지
            // "form-action 'self'",                          // 폼 제출(form submit) 대상 주소를 자기 자신으로만 제한
            // "frame-ancestors 'none'",                      // Clickjacking 방지 (iframe 내 삽입 전면 차단, X-Frame-Options:
            // DENY와 동일)
            // "block-all-mixed-content",                     // HTTPS 페이지 내 HTTP 리소스 로드 차단
            // "upgrade-insecure-requests" // HTTP 요청을 브라우저가 자동으로 HTTPS로 업그레이드
            );

    protected final String cspSetting;

    public CmCspFilter(String cspSetting) {

        this.cspSetting = (cspSetting == null || cspSetting.isBlank()) ? DEFAULT_CSP : cspSetting;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        response.setHeader("Content-Security-Policy", cspSetting);

        filterChain.doFilter(request, response);
    }
}
