package com.nowone.cm.graphql.crypto;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.CmKeyBundle;
import java.io.IOException;

public interface GraphqlDataCryptoService {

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
}
