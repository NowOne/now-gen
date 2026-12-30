package com.nowone.web.mvc.cm.advice;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.http.service.HttpDataCryptoService;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * REST API Response 암호화.
 *
 * <p>GraphQL 응답은 CmGraphQlCryptoInterceptor에서 처리한다.
 *
 * <p>REST Controller 실행 후 JSON 응답을 암호화한다.
 *
 * <p>응답 구조:
 *
 * {
 *   "data": {
 *     "encData": {
 *       "enc_d_a": "encrypted..."
 *     }
 *   }
 * }
 */
@ControllerAdvice
public class CmRestCryptoResponseAdvice implements ResponseBodyAdvice<Object> {

    private final HttpDataCryptoService httpDataCryptoService;

    public CmRestCryptoResponseAdvice(HttpDataCryptoService httpDataCryptoService) {
        this.httpDataCryptoService = httpDataCryptoService;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {

        return true;
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {

        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return body;
        }

        HttpServletRequest httpRequest = servletRequest.getServletRequest();

        // GraphQL은 별도 Interceptor에서 처리
        if (HttpUtil.isGraphQl(httpRequest)) return body;

        // 암호화 키 조회
        Object value = httpRequest.getAttribute(CmParam.SYM_KEY);
        if (!(value instanceof CmKeyBundle keyBundle)) {
            return body;
        }

        // JSON 응답만 암호화
        if (!isJsonResponse(selectedContentType)) {
            return body;
        }

        try {
            // Controller 응답 객체를 JSON 문자열로 변환
            String responseJson = JsonUtil.objectToString(body);

            // 기존 암호화 서비스 사용
            String encryptedResponse =
                    httpDataCryptoService.toResponseWithEnc(keyBundle, responseJson, EncodeType.BASE64);

            if (encryptedResponse == null) {
                throw new IllegalStateException("REST encrypted response is null");
            }

            return encryptedResponse;

        } catch (IOException e) {
            throw new IllegalStateException("REST response encryption failed", e);
        }
    }

    /**
     * JSON Content-Type 여부.
     */
    protected boolean isJsonResponse(MediaType mediaType) {

        if (mediaType == null) return false;

        if (MediaType.APPLICATION_JSON.isCompatibleWith(mediaType)) return true;

        String subtype = mediaType.getSubtype();

        return subtype != null && subtype.endsWith("+json");
    }
}
