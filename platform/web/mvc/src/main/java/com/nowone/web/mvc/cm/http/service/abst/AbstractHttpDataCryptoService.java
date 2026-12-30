package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.http.service.HttpDataCryptoService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.security.PrivateKey;
import java.util.HashMap;
import java.util.Map;

public abstract class AbstractHttpDataCryptoService implements HttpDataCryptoService {

    protected final CryptoService cryptoService;

    public AbstractHttpDataCryptoService(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    /**
     * Reader의 모든 내용을 문자열로 읽어옵니다.
     */
    protected String readerToString(Reader reader) throws IOException {
        if (reader == null) {
            return "";
        }

        StringWriter writer = new StringWriter();
        // reader의 데이터를 writer로 효율적으로 전송 (Java 10+)
        reader.transferTo(writer);

        return writer.toString();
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

    @Override
    public String toResponseWithEnc(CmKeyBundle keyBundle, String responseBody, EncodeType encodeType)
            throws IOException {

        String encResponseData = encryptResponseData(keyBundle, responseBody, encodeType);

        Map<String, Object> encDataMap = new HashMap<>();

        encDataMap.put("enc_d_a", encResponseData);

        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("encData", encDataMap);

        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put("data", dataMap);

        return JsonUtil.objectToString(responseMap);
    }

    @Override
    public String decryptGraphQL(HttpServletRequest request, PrivateKey privateKey) throws IOException {
        String body = null;

        try (BufferedReader reader = request.getReader()) {
            body = readerToString(reader);
        }

        // filterLogger.debug("[BANDISNC_LOG] CommonCryptoHttpFilter body: {}", body);

        Map<String, Object> bodyMap = JsonUtil.toObjectMap(body);

        String newBody = body;

        if (bodyMap != null && "requestByEncrypt".equals((String) bodyMap.get("operationName"))) {

            @SuppressWarnings("unchecked")
            Map<String, Object> encDataMap =
                    (Map<String, Object>) ((Map<String, Object>) bodyMap.get("variables")).get("encData");

            String encData = (String) encDataMap.get(CmParam.ENCRYPT_DATA);
            String encDataKey = (String) encDataMap.get(CmParam.ENC_SYM_KEY);

            MsgDecrypt msgDecrypt = null;
            try {
                msgDecrypt = MsgDecrypt.builder(cryptoService)
                        .blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD)
                        .encData(encData)
                        .privateKey(privateKey)
                        .encDataKey(encDataKey)
                        .encoding(EncodeType.BASE64)
                        .build();

                // 한번 복호한 key request에서 계속 사용
                request.setAttribute(CmParam.SYM_KEY, msgDecrypt.getKeyBundle());

                newBody = msgDecrypt.decryptString();
                // newBody = URLDecoder.decode(urlEncodeBody, "UTF-8");

            } finally {
                if (msgDecrypt != null) msgDecrypt.clear();
            }
        }

        return newBody;
    }

    @Override
    public Map<String, String> decryptParameter(HttpServletRequest request, PrivateKey privateKey) {

        String blockAlgo = selectRestBlockAlgorithm(request.getParameter(CmParam.SYM_KEY_ALGO));
        String encData = request.getParameter(CmParam.ENCRYPT_DATA);
        String encDataMac = request.getParameter(CmParam.ENCRYPT_DATA_MAC);

        // 공개키로 암호회 된 대칭키
        String encDataKey = request.getParameter(CmParam.ENC_SYM_KEY);

        MsgDecrypt msgDecrypt = null;
        try {
            msgDecrypt = MsgDecrypt.builder(cryptoService)
                    .blockAlgo(blockAlgo)
                    .encData(encData)
                    .encDataMac(encDataMac)
                    .privateKey(privateKey)
                    .encDataKey(encDataKey)
                    // .dataValidTime(getDataValidTime())
                    .build();

            // 한번 복호한 key request에서 계속 사용
            request.setAttribute(CmParam.SYM_KEY, msgDecrypt.getKeyBundle());

            Map<String, String> map = msgDecrypt.decrypt();

            return map;

        } finally {
            if (msgDecrypt != null) msgDecrypt.clear();
        }
    }

    private static String selectRestBlockAlgorithm(String requestedAlgorithm) {
        // 선택값이 없는 기존 요청은 기본값을 유지하고, 그 외에는 서버가 승인한 이름만 허용한다.
        if (StringCheck.isEmpty(requestedAlgorithm)) {
            return CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
        }

        return switch (requestedAlgorithm) {
            case CryptoEnum.BLOCK_ARIA_GCM_NOPAD -> CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
            case CryptoEnum.BLOCK_AES_GCM_NOPAD -> CryptoEnum.BLOCK_AES_GCM_NOPAD;
            default -> throw new CmException(CmErrorCode.CRYPTO_ERROR, "지원하지 않는 REST 암호화 알고리즘입니다.");
        };
    }
}
