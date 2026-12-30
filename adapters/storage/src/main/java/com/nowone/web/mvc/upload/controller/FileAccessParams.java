package com.nowone.web.mvc.upload.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 업로드와 다운로드의 권한 검사에서 단일 식별자만 허용하고 경로 값을 추가할 수 있는 맵을 반환한다. */
final class FileAccessParams {
    private FileAccessParams() {}

    static Map<String, Object> read(HttpServletRequest request, String... names) {
        Map<String, Object> params = new HashMap<>();
        for (String name : names) {
            String[] values = request.getParameterValues(name);
            if (values == null) {
                continue;
            }
            if (values.length != 1 || values[0].isBlank() || !values[0].equals(values[0].trim())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            params.put(name, values[0]);
        }
        return params;
    }
}
