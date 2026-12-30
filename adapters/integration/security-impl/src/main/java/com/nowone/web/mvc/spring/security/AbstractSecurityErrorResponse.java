package com.nowone.web.mvc.spring.security;

import com.nowone.cm.dto.CmmResponse;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 접근 거부와 세션 만료가 공유하는 응답 형식. HTTP 상태와 화면 이동은 각 처리기가 결정한다. */
abstract class AbstractSecurityErrorResponse {

    protected final String graphqlUrl;

    AbstractSecurityErrorResponse(String graphqlUrl) {
        this.graphqlUrl = Objects.requireNonNullElse(graphqlUrl, "/graphql");
    }

    protected boolean isGraphQl(HttpServletRequest request) {
        return HttpUtil.isGraphQl(request, graphqlUrl);
    }

    protected boolean isAjax(HttpServletRequest request) {
        return HttpUtil.isAjax(request);
    }

    /** API 응답을 기록했으면 true, 호출자가 화면을 이동해야 하면 false를 반환한다. */
    final boolean writeApiError(HttpServletRequest request, HttpServletResponse response, String code, String message)
            throws IOException {
        boolean graphQl = isGraphQl(request);
        if (!graphQl && !isAjax(request)) {
            return false;
        }

        CmmResponse.DTO<Map<String, Object>> error = new CmmResponse.DTO<>(false, code, message);
        String json = JsonUtil.objectToString(graphQl ? getGraphQlErrorMap(error) : error);
        PrintWriter writer = response.getWriter();
        writer.print(json);
        writer.flush();
        return true;
    }

    protected Map<String, Object> getErrorResponseMap(CmmResponse.DTO<Map<String, Object>> errorDTO) {
        Map<String, Object> extensions = new HashMap<>();
        extensions.put("success", errorDTO.isSuccess());
        if (errorDTO.getErrorId() != null) {
            extensions.put("errorId", errorDTO.getErrorId());
        }
        if (errorDTO.getErrorMsg() != null) {
            extensions.put("errorMsg", errorDTO.getErrorMsg());
        }
        if (errorDTO.getDto() != null && !errorDTO.getDto().isEmpty()) {
            extensions.put("dataMap", errorDTO.getDto());
        }
        return extensions;
    }

    protected Map<String, Object> getGraphQlErrorMap(CmmResponse.DTO<Map<String, Object>> errorDTO) {
        Map<String, Object> result = new HashMap<>();
        if (errorDTO == null) {
            return result;
        }
        Map<String, Object> error = new HashMap<>();
        error.put("message", Objects.requireNonNullElse(errorDTO.getErrorMsg(), "Internal Server Error"));
        error.put("extensions", getErrorResponseMap(errorDTO));
        List<Map<String, Object>> errors = new ArrayList<>(1);
        errors.add(error);
        result.put("data", null);
        result.put("errors", errors);
        return result;
    }
}
