package com.nowone.solutions.access;

import java.security.Principal;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnBean(SolutionAccess.class)
class AccountController {
    /** 쓰기 클라이언트는 세션 쿠키와 함께 현재 요청의 CSRF 헤더를 전달한다. */
    @GetMapping("/api/me")
    ResponseEntity<Map<String, String>> current(Principal principal, CsrfToken csrfToken) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(csrfToken.getHeaderName(), csrfToken.getToken())
                .body(Map.of("username", principal.getName()));
    }

    @GetMapping("/api/manage/status")
    Map<String, String> status() {
        return Map.of("status", "UP");
    }
}
