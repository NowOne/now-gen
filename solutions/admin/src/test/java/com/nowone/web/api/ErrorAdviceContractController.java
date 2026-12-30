package com.nowone.web.api;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 패키지 범위 REST 어드바이스를 검증하는 독립 MockMvc 전용 컨트롤러. */
@Profile("error-advice-contract-fixture")
@RestController
@RequestMapping("/contract/api")
public class ErrorAdviceContractController {

    @GetMapping("/forbidden")
    public void forbidden() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "내부 권한 정보");
    }

    @GetMapping("/missing")
    public void missing() {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "내부 리소스 정보");
    }

    @GetMapping("/server-error")
    public void serverError() {
        throw new IllegalStateException("내부 처리 실패");
    }

    @GetMapping("/success")
    public ResponseEntity<Map<String, Object>> success() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("version", "1.0", "data", Map.of("value", 0.75)));
    }
}
