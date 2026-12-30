package com.nowone.cm.graphql.filter;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.graphql.crypto.GraphqlDataCryptoService;
import com.nowone.cm.util.json.JsonUtil;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import reactor.core.publisher.Mono;

/**
 * GraphQL Response 암호화 Interceptor.
 *
 * <p>GraphQL 실행 결과 전체를 암호화하여
 * 기존 클라이언트 암호화 프로토콜로 반환한다.
 *
 * <p>Response:
 * {
 *   "data": {
 *     "encData": {
 *       "enc_d_a": "encrypted..."
 *     }
 *   }
 * }
 *
 * <p>Spring GraphQL 2.0.5
 */
public class CmGraphQlCryptoInterceptor implements WebGraphQlInterceptor {

    private final GraphqlDataCryptoService graphqlDataCryptoService;

    public CmGraphQlCryptoInterceptor(GraphqlDataCryptoService graphqlDataCryptoService) {
        this.graphqlDataCryptoService = graphqlDataCryptoService;
    }

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        CmKeyBundle keyBundle = getKeyBundle(request);

        return chain.next(request).map(response -> encryptResponse(keyBundle, request, response));
    }

    /**
     * GraphQL Request에 저장된 대칭키 조회.
     */
    private CmKeyBundle getKeyBundle(WebGraphQlRequest request) {

        Object value = request.getAttributes().get(CmParam.SYM_KEY);

        return value instanceof CmKeyBundle keyBundle ? keyBundle : null;
    }

    /**
     * GraphQL 실행 결과 암호화.
     */
    private WebGraphQlResponse encryptResponse(
            CmKeyBundle keyBundle, WebGraphQlRequest request, WebGraphQlResponse response) {

        if (keyBundle == null) return response;

        try {
            // 1. GraphQL 실행 결과 전체 JSON 변환
            String responseJson = JsonUtil.objectToString(response.toMap());

            // 2. 기존 암호화 서비스 사용
            String encrypted = graphqlDataCryptoService.encryptResponseData(keyBundle, responseJson, EncodeType.BASE64);

            if (encrypted == null) {
                throw new IllegalStateException("GraphQL encrypted response is null");
            }

            // 3. 암호화 응답 구성
            Map<String, Object> data = Map.of("encData", Map.of("enc_d_a", encrypted));

            // 4. GraphQL ExecutionResult 변경
            return response.transform(
                    builder -> builder.data(data).errors(List.of()).extensions(Map.of()));

        } catch (IOException e) {
            throw new IllegalStateException("GraphQL response encryption failed", e);
        }
    }
}
