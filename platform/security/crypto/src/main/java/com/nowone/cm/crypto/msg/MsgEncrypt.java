package com.nowone.cm.crypto.msg;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;

public class MsgEncrypt extends AbstractMsgCrypt {

    /** 암호화 대상  map */
    private Map<String, Object> paramMap;

    /** 문자열 */
    private String source;

    /** dataKey를 공개키로 암호화 */
    private PublicKey publicKey;

    private String kid;

    /** public key로  암호화한  datakey 포함 여부 */
    private boolean isEncKey = true;

    /** 봉투에 별도의 메시지 MAC을 발급할지 여부. */
    private final boolean isMac;

    public void clear() {
        super.clear();
        source = null;
        kid = null;
        publicKey = null;

        if (paramMap != null) {
            paramMap.clear();
            paramMap = null;
        }
    }

    public static class Builder {

        private PublicKey publicKey;

        private Map<String, Object> paramMap = new HashMap<String, Object>();

        private String source;

        private CryptoService cryptoService;

        private String blockAlgo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;

        private String macAlgo = CryptoEnum.MAC_SHA256;

        private String pkiAlgo = CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;

        private EncodeType encoding = EncodeType.BASE64URL;

        private byte[] dataKey;

        /** public key로 암호호된 dataKey */
        private String encDataKey;

        /** public key id */
        private String kid;

        private boolean isEncKey = true;

        private boolean isMac;

        public Builder(CryptoService cryptoService) {
            this.cryptoService = cryptoService;
        }

        public Builder paramMap(Map<String, Object> map) {

            if (map != null && !map.isEmpty()) {
                for (Map.Entry<String, Object> entry : map.entrySet()) {
                    this.paramMap.put(entry.getKey(), entry.getValue());
                }
            }

            return this;
        }

        public Builder paramStringMap(Map<String, String> map) {

            if (map != null && !map.isEmpty()) {
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    this.paramMap.put(entry.getKey(), entry.getValue());
                }
            }

            return this;
        }

        public Builder source(String source) {
            this.source = source;

            return this;
        }

        public Builder publicKey(PublicKey publicKey) {
            this.publicKey = publicKey;

            return this;
        }

        public Builder isEncKey(boolean isEncKey) {
            this.isEncKey = isEncKey;

            return this;
        }

        /** 기본값은 false이며, true는 {@link MsgEncrypt#encrypt()}의 봉투에만 MAC을 발급한다. */
        public Builder isMac(boolean isMac) {
            this.isMac = isMac;
            return this;
        }

        public Builder blockAlgo(String blockAlgo) {

            this.blockAlgo = blockAlgo;

            return this;
        }

        public Builder macAlgo(String macAlgo) {

            this.macAlgo = macAlgo;

            return this;
        }

        public Builder pkiAlgo(String pkiAlgo) {

            this.pkiAlgo = pkiAlgo;

            return this;
        }

        public Builder encoding(EncodeType encoding) {
            this.encoding = encoding;

            return this;
        }

        public Builder dataKey(byte[] orgDataKey) {

            if (orgDataKey != null) {
                this.dataKey = new byte[orgDataKey.length];
                System.arraycopy(orgDataKey, 0, this.dataKey, 0, orgDataKey.length);
            }

            return this;
        }

        public Builder encDataKey(String encDataKey) {
            this.encDataKey = encDataKey;

            return this;
        }

        public Builder kid(String kid) {
            this.kid = kid;

            return this;
        }

        public MsgEncrypt build() {
            return new MsgEncrypt(this);
        }
    }

    private MsgEncrypt(Builder builder) {
        this.publicKey = builder.publicKey;
        this.paramMap = builder.paramMap;
        this.source = builder.source;
        this.cryptoService = builder.cryptoService;
        this.dataKey = builder.dataKey;
        this.encDataKey = builder.encDataKey;
        this.kid = builder.kid;
        this.isEncKey = builder.isEncKey;
        this.isMac = builder.isMac;
        this.blockAlgo = builder.blockAlgo;
        this.macAlgo = builder.macAlgo;
        this.pkiAlgo = builder.pkiAlgo;

        if (builder.encoding != null) {
            this.encoding = builder.encoding;
        }
    }

    public static Builder builder(CryptoService cryptoService) {
        return new Builder(cryptoService);
    }

    public Map<String, String> encrypt() {
        if (isMac && encoding != EncodeType.BASE64URL && encoding != EncodeType.BASE64 && encoding != EncodeType.HEX) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
        String encParamStr = encryptPayload();

        // 암호화된 데이타
        Map<String, String> encParamMap = new HashMap<String, String>();
        encParamMap.put(CmParam.ENCRYPT_DATA, encParamStr);
        if (isMac) {
            // RSA 키 봉투를 만들기 전에 완성된 ciphertext:iv 문자열을 그대로 서명한다.
            encParamMap.put(CmParam.ENCRYPT_DATA_MAC, encodeMessageMac(encParamStr));
        }

        if (isEncKey) {

            PkiCryptoParam pkiParam = null;
            CryptoResult pkiCryptoResult = null;
            try {
                pkiParam = PkiCryptoParam.builder()
                        .algo(pkiAlgo)
                        .msgBytes(dataKey)
                        .publicKey(publicKey)
                        .build();
                pkiCryptoResult = cryptoService.encryptPki(pkiParam);

                String thisEncMsgSynKey = pkiCryptoResult.toStr(encoding);

                encParamMap.put(CmParam.ENC_SYM_KEY, thisEncMsgSynKey);

            } finally {

                if (pkiParam != null) {
                    pkiParam.clear();
                }

                if (pkiCryptoResult != null) {
                    pkiCryptoResult.clear();
                }
            }
        }

        if (!StringCheck.isEmpty(kid)) {
            /** 공개키 버전 정보를 같이 보낸다 */
            encParamMap.put(CmParam.SERVER_KEY_ID, kid);
        }

        return encParamMap;
    }

    /** 별도 MAC을 수용할 필드가 없는 기존 ciphertext:iv 문자열을 반환한다. */
    public String encryptString() {
        if (isMac) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
        return encryptPayload();
    }

    private String encryptPayload() {
        String msg = source;

        if (msg == null) {
            msg = JsonUtil.objectToString(paramMap);
        }

        return encryptData(msg);
    }
}
