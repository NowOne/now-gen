package com.nowone.cm.client;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CmMsgCryptoService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HttpHeaderUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.cm.web.http.client.ClientRequest;
import com.nowone.cm.web.http.client.HttpUrlConnService;
import com.nowone.cm.web.http.client.HttpUrlConnService.Result;
import java.io.IOException;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClientHttpApi {

    private final Logger logger = LoggerFactory.getLogger(ClientHttpApi.class);

    public static final String DEFAULT_CONFIG = "_defalut_conf_";

    private CryptoService cryptoService;
    private CmMsgCryptoService msgCryptoService;

    // private String clientId = "sso_client";
    // private String clientSecret =
    // "Qsue6XcN00G9iLaOeRrGFMFtWCZ6ctCn4xl87epiGPyyV1OseglEnHcaE4eCT5fvmWVQIMwsU6W3JalSs3_y5g";

    private Map<String, ApiConfig> configMap = new HashMap<>();
    // 서로 다른 SSO 다른 사이트 설정 들어감

    public static class Builder {

        private CryptoService cryptoService;

        private Map<String, ApiConfig> configMap = new HashMap<>();

        public Builder cryptoService(CryptoService cryptoService) {
            this.cryptoService = cryptoService;

            return this;
        }

        public Builder config(Map<String, ApiConfig> configMap) {
            if (configMap != null && !configMap.isEmpty()) {

                for (Map.Entry<String, ApiConfig> entry : configMap.entrySet()) {
                    this.configMap.put(entry.getKey(), entry.getValue());
                }
            }

            return this;
        }

        public Builder config(ApiConfig config) {
            // 기본 설정
            configMap.put(DEFAULT_CONFIG, config);

            return this;
        }

        public Builder config(String name, ApiConfig config) {
            configMap.put(name, config);

            return this;
        }

        public ClientHttpApi build() {
            return new ClientHttpApi(this);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder().cryptoService(cryptoService);
    }

    private ClientHttpApi(Builder builder) {
        this.cryptoService = builder.cryptoService;

        this.configMap = builder.configMap;

        // 암호화 관련
        this.msgCryptoService = new DefaultMsgCryptoService(cryptoService);
    }

    /**
     * msg data key
     * @return
     */
    protected byte[] genMsgDataKey() {

        CryptoResult keyCryptoResult = null;
        try {
            CryptoResult cryptoResult = cryptoService.getEncryptKey();
            return cryptoResult.getResult();
        } finally {
            if (keyCryptoResult != null) {
                keyCryptoResult.clear();
            }
        }
    }

    /**
     * id를 이용해서 datakey 생성
     * @param clientId
     * @return
     */
    protected byte[] genAttrDataKey(String id) {

        HashCryptoParam hashParam = null;
        try {
            hashParam =
                    HashCryptoParam.builder().algo(CryptoEnum.MD_SHA256).msg(id).build();

            CryptoResult hashResult = cryptoService.digestMsg(hashParam);

            return hashResult.getResult();

        } finally {

            if (hashParam != null) hashParam.clear();
        }
    }

    /**
     * datakey로 암호화 한다. (키를 메모리에 남기지 않기 위해서)
     * @param value
     * @param dataKey
     * @return
     */
    protected String encryptAttr(byte[] value, byte[] dataKey) {

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        try {

            cryptoParam = CryptoParam.builder()
                    .algo(CryptoEnum.BLOCK_AES_CBC_PKCS5)
                    .msgBytes(value)
                    .keyBytes(dataKey)
                    .useIvFromKey(true)
                    .build();

            cryptoResult = cryptoService.encrypt(cryptoParam);

            return cryptoResult.toStr(EncodeType.BASE64URL);

        } finally {
            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /**
     * data msg 암호화 객체 생성
     * @param dataMap
     * @return
     */
    protected MsgEncrypt genMsgEncrypt(Map<String, String> dataMap, byte[] dataKey, PublicKey publicKey) {
        return msgCryptoService.msgEncrypt(dataMap, dataKey.clone(), publicKey, true, true);
    }

    /**
     * msg 암호화
     * @param dataMap
     * @param dataKey
     * @param publicKey
     * @return
     */
    protected Map<String, String> encryptData(Map<String, String> dataMap, byte[] dataKey, PublicKey publicKey) {
        MsgEncrypt msgEncrypt = genMsgEncrypt(dataMap, dataKey, publicKey);

        return msgEncrypt.encrypt();
    }

    /**
     * msg 복호화
     * @param encData
     * @param dataKey
     * @param algo
     * @param encoding
     * @return
     */
    protected String decryptData(String encData, byte[] dataKey, String algo, EncodeType encoding) {
        if (encData == null || encData.isBlank()) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }

        int separator = encData.indexOf(':');
        if (separator >= 0) {
            if (separator == 0 || separator == encData.length() - 1 || encData.indexOf(':', separator + 1) >= 0) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }
            // 서버의 ciphertext:iv 응답은 메시지 복호화와 같은 형식을 사용한다.
            MsgDecrypt response = MsgDecrypt.builder(cryptoService)
                    .encData(encData)
                    .dataKey(dataKey)
                    .blockAlgo(algo)
                    .encoding(encoding)
                    .build();
            try {
                return response.decryptString();
            } finally {
                response.clear();
            }
        }

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        try {

            cryptoParam = CryptoParam.builder()
                    .algo(algo)
                    .encMsg(encData)
                    .encMsgEncode(encoding)
                    .keyBytes(dataKey)
                    .build();

            cryptoResult = cryptoService.decrypt(cryptoParam);

            return cryptoResult.toStr(EncodeType.NONE);

        } finally {
            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /**
     * client 정보를 header로 보낼 경우
     * @param clientId
     * @param clientSecret
     * @return
     */
    protected String clientToHeader(String clientId, String clientSecret) {
        // headerMap.put("Authorization", basicStr);
        return "Basic " + HttpHeaderUtil.toAuthBasic(clientId, clientSecret);
    }

    /**
     * http call
     * @param param
     * @return
     */
    public Result call(RequestParam param) {

        byte[] dataKey = genMsgDataKey();

        ApiConfig config = configMap.get(param.getConfigName());

        if (config == null) {
            // 없으면 기본 이름 사용
            config = configMap.get(DEFAULT_CONFIG);
        }

        String serverUrl = config.getServerUrl();
        String clientId = config.getClientId();
        String clientSecret = config.getClientSecret();

        Map<String, String> paramMap = param.getParamMap();

        if (param.getPwChars() != null || param.getNewPwChars() != null || param.getAlkIdChars() != null) {

            byte[] attrDataKey = null;

            try {
                if (param.isEncrypt()) {
                    attrDataKey = dataKey.clone();
                } else {
                    // 메세지를 암호화 하지 않아도 비밀번호는 암호화 해서 전달 (메모리에 남기지 않는다)
                    attrDataKey = genAttrDataKey(clientId);
                }

                if (param.getPwChars() != null) {
                    byte[] pwBytes = ByteUtil.charsToBytes(param.getPwChars());

                    String encPw = encryptAttr(pwBytes, attrDataKey.clone());
                    paramMap.put(CmParam.USER_PW_ENC, encPw);
                }

                if (param.getNewPwChars() != null) {
                    byte[] newPwBytes = ByteUtil.charsToBytes(param.getNewPwChars());

                    String newEncPw = encryptAttr(newPwBytes, attrDataKey.clone());
                    paramMap.put(CmParam.USER_NEW_PW_ENC, newEncPw);
                }

                if (param.getAlkIdChars() != null) {
                    byte[] alkIdBytes = ByteUtil.charsToBytes(param.getAlkIdChars());

                    String newEncPw = encryptAttr(alkIdBytes, attrDataKey.clone());
                    paramMap.put(CmParam.ALK_ID_ENC, newEncPw);
                }
            } finally {
                if (attrDataKey != null) ClrUtil.clear(attrDataKey);
            }
        }

        paramMap.put(CmParam.CLIENT_ID, clientId);
        paramMap.put(CmParam.CLIENT_SECRET, clientSecret);

        Map<String, String> sendParamMap = paramMap;

        MsgEncrypt msgEncrypt = null;
        try {

            if (param.isEncrypt()) {
                PublicKey publicKey = config.getPublicKey();

                if (publicKey == null) {}

                msgEncrypt = genMsgEncrypt(paramMap, dataKey, publicKey);
                sendParamMap = msgEncrypt.encrypt();
            }

            HttpUrlConnService httpUrlConnService = new HttpUrlConnService();

            ClientRequest request = ClientRequest.builder()
                    .url(serverUrl + param.getRequestUrl())
                    .contentType(param.getContentType())
                    .content(param.getContent())
                    .method(param.getMethod())
                    .paramMap(sendParamMap)
                    .headerMap(param.getHeaderMap())
                    .cookieMap(param.getCookieMap())
                    .build();

            Result result = httpUrlConnService.call(request);

            if (param.isEncrypt()) {
                Map<String, String> encDataMap = JsonUtil.toStringMap(result.getContent());
                String encData = encDataMap.get("enc_d_a");

                String decData =
                        this.decryptData(encData, dataKey, msgEncrypt.getBlockAlgo(), msgEncrypt.getEncoding());

                result = result.withContent(decData);
            }

            return result;

        } catch (IOException e) {

            logger.error("call error:", e);

            throw new CmException(e);
        } finally {
            if (msgEncrypt != null) msgEncrypt.clear();

            if (dataKey != null) ClrUtil.clear(dataKey);

            if (param != null) param.clear();
        }
    }
}
