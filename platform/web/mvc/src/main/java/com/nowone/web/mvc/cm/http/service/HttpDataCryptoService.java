package com.nowone.web.mvc.cm.http.service;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.CmKeyBundle;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.security.PrivateKey;
import java.util.Map;

/**
 * http Post 파라미터 암복호화
 */
public interface HttpDataCryptoService {

    /**
     * graphql 복호화
     * @param request
     * @param privateKey
     * @return
     * @throws IOException
     */
    String decryptGraphQL(HttpServletRequest request, PrivateKey privateKey) throws IOException;

    /**
     * 파라미터 복호화
     * @param request
     * @return
     */
    Map<String, String> decryptParameter(HttpServletRequest request, PrivateKey privateKey);

    /**
     * Response Body를 암호화하여 암호문 문자열만 반환한다.
     *
     * GraphQL 및 REST에서 공통 사용한다.
     * @param keyBundle
     * @param responseBody
     * @param encodeType
     * @return
     * @throws IOException
     */
    String encryptResponseData(CmKeyBundle keyBundle, String responseBody, EncodeType encodeType) throws IOException;

    /**
     * 파라미터 암호화 되었을 경우 응답을 할때 다시 암호화
     * @param keyBundle
     * @param responseBody
     * @param encodeType
     * @throws IOException
     */
    String toResponseWithEnc(CmKeyBundle keyBundle, String responseBody, EncodeType encodeType) throws IOException;
}
