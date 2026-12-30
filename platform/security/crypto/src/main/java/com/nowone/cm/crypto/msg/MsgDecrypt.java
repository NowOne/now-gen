package com.nowone.cm.crypto.msg;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 수신 정책은 신뢰된 코드가 빌더에서 지정하며 {@link #decrypt()}와 {@link #decryptString()}에 적용된다.
 * 상속한 저수준 도우미와 키 번들은 정책을 통과했다는 증거가 아니다.
 */
public class MsgDecrypt extends AbstractMsgCrypt {

    private static final int DEFAULT_DATA_VALID_SECONDS = 120;

    private static final int DEFAULT_FUTURE_SKEW_SECONDS = 30;

    /** encrypt된   paramMap String */
    private String encData;

    /** dataKey를 공개키로 암호화 */
    private PrivateKey privateKey;

    /** 클라이언트에서 서버 호출시 데이타 유효시간 */
    private final int dataValidTime;

    private final int maxFutureSkewSeconds;

    private final boolean requireMac;

    private final boolean requireFreshness;

    private String encDataMac;

    /**
     * 제거
     */
    public void clear() {
        super.clear();
        privateKey = null;
        encData = null;
    }

    public static class Builder {

        private PrivateKey privateKey;

        private String blockAlgo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;

        private boolean explicitBlockAlgo;

        private String macAlgo = CryptoEnum.MAC_SHA256;

        private String pkiAlgo = CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;

        private EncodeType encoding = EncodeType.BASE64URL;

        private String encData;

        private CryptoService cryptoService;

        private byte[] dataKey;

        /** public key로 암호호된 dataKey */
        private String encDataKey;

        private String encDataMac;

        private int dataValidTime = DEFAULT_DATA_VALID_SECONDS;

        private int maxFutureSkewSeconds = DEFAULT_FUTURE_SKEW_SECONDS;

        private boolean requireMac;

        private boolean requireFreshness;

        public Builder(CryptoService cryptoService) {
            this.cryptoService = cryptoService;
        }

        public Builder privateKey(PrivateKey privateKey) {
            this.privateKey = privateKey;

            return this;
        }

        public Builder blockAlgo(String blockAlgo) {
            explicitBlockAlgo = StringCheck.isNotEmpty(blockAlgo);
            if (explicitBlockAlgo) {
                this.blockAlgo = blockAlgo;
            }

            return this;
        }

        public Builder macAlgo(String macAlgo) {

            if (StringCheck.isNotEmpty(macAlgo)) {
                this.macAlgo = macAlgo;
            }

            return this;
        }

        public Builder pkiAlgo(String pkiAlgo) {

            if (StringCheck.isNotEmpty(pkiAlgo)) {
                this.pkiAlgo = pkiAlgo;
            }

            return this;
        }

        public Builder encoding(EncodeType encoding) {
            this.encoding = encoding;

            return this;
        }

        public Builder dataKey(byte[] orgDataKey) {

            if (orgDataKey != null) {
                this.dataKey = orgDataKey.clone();
            }
            return this;
        }

        public Builder encDataKey(String encDataKey) {
            this.encDataKey = encDataKey;

            return this;
        }

        public Builder encData(String encData) {
            this.encData = encData;

            return this;
        }

        public Builder encDataMac(String encDataMac) {
            this.encDataMac = encDataMac;

            return this;
        }

        public Builder dataValidTime(int dataValidTime) {
            this.dataValidTime = dataValidTime;

            return this;
        }

        /** 수신자 정책으로 별도 MAC을 필수화한다. 메시지 자체에서 이 정책을 선택해서는 안 된다. */
        public Builder requireMac(boolean requireMac) {
            this.requireMac = requireMac;
            return this;
        }

        /** 맵에서 인증된 생성 시각을 필수화한다. 시간 창은 요청의 단회성을 보장하지 않는다. */
        public Builder requireFreshness(boolean requireFreshness) {
            this.requireFreshness = requireFreshness;
            return this;
        }

        /** 필수 신선도를 적용할 때 허용할 미래 시각 오차(초)를 지정한다. 기본값은 30초다. */
        public Builder maxFutureSkewSeconds(int maxFutureSkewSeconds) {
            this.maxFutureSkewSeconds = maxFutureSkewSeconds;
            return this;
        }

        public MsgDecrypt build() {
            validateProtection();
            return new MsgDecrypt(this);
        }

        private void validateProtection() {
            if (!requireMac && !requireFreshness) {
                return;
            }
            boolean gcm = CryptoEnum.BLOCK_AES_GCM_NOPAD.equals(blockAlgo)
                    || CryptoEnum.BLOCK_ARIA_GCM_NOPAD.equals(blockAlgo);
            boolean cbc = CryptoEnum.BLOCK_AES_CBC_PKCS5.equals(blockAlgo)
                    || CryptoEnum.BLOCK_ARIA_CBC_PKCS5.equals(blockAlgo);
            // 정책 위반은 키 봉투 해제 전에 거부한다. 허용 모드의 실제 제공자 지원은 기존 구현이 판정한다.
            if (!explicitBlockAlgo
                    || !(gcm || cbc && requireMac)
                    || requireFreshness && (dataValidTime <= 0 || maxFutureSkewSeconds < 0)) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }
        }
    }

    private MsgDecrypt(Builder builder) {
        this.privateKey = builder.privateKey;
        this.cryptoService = builder.cryptoService;
        this.dataKey = builder.dataKey;
        this.encDataKey = builder.encDataKey;

        this.encData = builder.encData;
        this.encDataMac = builder.encDataMac;
        this.dataValidTime = builder.dataValidTime;
        this.maxFutureSkewSeconds = builder.maxFutureSkewSeconds;
        this.requireMac = builder.requireMac;
        this.requireFreshness = builder.requireFreshness;
        this.blockAlgo = builder.blockAlgo;
        this.macAlgo = builder.macAlgo;
        this.pkiAlgo = builder.pkiAlgo;

        if (builder.encoding != null) {
            this.encoding = builder.encoding;
        }

        if (this.dataKey == null && this.privateKey != null && encDataKey != null) {
            // data key가 없고 다른 정보가 있을 경우
            decryptDataKey();
        }
    }

    protected void decryptDataKey() {

        PkiCryptoParam pkiCryptoParam = null;
        CryptoResult pkiCryptoResult = null;
        try {
            String[] arr = encDataKey.split(":");

            pkiCryptoParam = PkiCryptoParam.builder()
                    .algo(pkiAlgo)
                    .encMsg(arr[0])
                    .encMsgEncode(encoding)
                    .privateKey(privateKey)
                    .build();
            pkiCryptoResult = cryptoService.decryptPki(pkiCryptoParam);

            this.dataKey = pkiCryptoResult.getResult();

        } finally {
            if (pkiCryptoParam != null) {
                pkiCryptoParam.clear();
            }

            if (pkiCryptoResult != null) {
                pkiCryptoResult.clear();
            }
        }
    }

    /** 평문의 생성 시각을 검사한다. 호환 모드에서는 선택적 시각의 기존 구문 검사 순서를 유지한다. */
    protected boolean isValidData(String genTimeStr, boolean isThrow) {
        if (StringCheck.isEmpty(genTimeStr)) {
            return !requireFreshness || invalidTime(isThrow);
        }
        long genTime;
        try {
            genTime = Long.parseLong(genTimeStr);
        } catch (NumberFormatException e) {
            if (!requireFreshness) {
                throw e;
            }
            return invalidTime(isThrow);
        }
        return isValidData(genTime) || invalidTime(isThrow);
    }

    /** epoch 밀리초를 한 번 읽은 현재 시각과 비교한다. 만료 및 허용 미래의 양쪽 경계는 포함한다. */
    protected boolean isValidData(long genTime) {
        if (dataValidTime < 1) {
            return true;
        }
        Instant now = Instant.ofEpochMilli(DateUtil.currentTime());
        Instant generated = Instant.ofEpochMilli(genTime);
        return !generated.isBefore(now.minusSeconds(dataValidTime))
                && (!requireFreshness || !generated.isAfter(now.plusSeconds(maxFutureSkewSeconds)));
    }

    private static boolean invalidTime(boolean isThrow) {
        if (isThrow) {
            throw new CmException(CmErrorCode.HTTP_CALL_TIME_OUT);
        }
        return false;
    }

    public static Builder builder(CryptoService cryptoService) {
        return new Builder(cryptoService);
    }

    public Map<String, String> decrypt() {
        verifyPayloadMac();
        Map<String, String> paramMap = readPayloadMap(decryptData(encData));
        String genTimeStr = requireFreshness && paramMap == null ? null : paramMap.get(CmParam.GEN_TIME);
        isValidData(genTimeStr, true);

        return paramMap;
    }

    /** 문자열 형식에는 생성 시각 필드 계약이 없으므로 필수 신선도 정책에서 사용할 수 없다. */
    public String decryptString() {
        if (requireFreshness) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
        verifyPayloadMac();
        return decryptData(encData);
    }

    private void verifyPayloadMac() {
        if (requireMac && StringCheck.isEmpty(encDataMac)) {
            throw new CmException(CmErrorCode.VERIFY_MAC_INVALID);
        }
        checkVerifyMac(encData, encDataMac, true);
    }

    private Map<String, String> readPayloadMap(String plaintext) {
        try {
            return JsonUtil.toStringMap(plaintext);
        } catch (CmException e) {
            // 정상 맵은 다시 파싱하지 않는다. 엄격 경로에서 시간 필드의 객체/배열만 시간 오류로 분류한다.
            if (requireFreshness
                    && CmErrorCode.JSON_SYNTAX_ERROR.getErrorId().equals(e.getErrorId())
                    && hasStructuredTime(plaintext)) {
                throw new CmException(CmErrorCode.HTTP_CALL_TIME_OUT);
            }
            throw e;
        }
    }

    private static boolean hasStructuredTime(String plaintext) {
        Map<String, Object> fields;
        try {
            fields = JsonUtil.toObjectMap(plaintext);
        } catch (CmException e) {
            // 보조 파싱으로도 형태를 확인할 수 없으면 주 파싱 오류를 보존한다.
            return false;
        }
        Object time = fields == null ? null : fields.get(CmParam.GEN_TIME);
        return time instanceof Map<?, ?> || time instanceof List<?>;
    }
}
