package com.nowone.cm.graphql.crypto.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.graphql.crypto.GraphqlDataCryptoService;
import java.io.IOException;

public class DefaultGraphqlDataCryptoService implements GraphqlDataCryptoService {

    protected final CryptoService cryptoService;

    public DefaultGraphqlDataCryptoService(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    /**
     * Response Body를 암호화하여 암호문 문자열만 반환한다.
     *
     * GraphQL 및 REST에서 공통 사용한다.
     */
    @Override
    public String encryptResponseData(CmKeyBundle keyBundle, String responseBody, EncodeType encodeType)
            throws IOException {
        MsgEncrypt msgEncrypt = null;

        try {
            msgEncrypt = MsgEncrypt.builder(cryptoService)
                    .source(responseBody)
                    .dataKey(keyBundle.getKeyBytes())
                    .blockAlgo(keyBundle.getAlgo())
                    .encoding(encodeType)
                    .isEncKey(false)
                    .build();

            return msgEncrypt.encryptString();

        } finally {
            if (msgEncrypt != null) msgEncrypt.clear();
        }
    }
}
