package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoParamUtil;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.util.regex.Pattern;

/**
 * StaticKey(DEK)를 이용하여 암복호화
 * (기본 형식: encMsg:IV)
 */
public class DefaultStaticKeyCryptor implements StaticKeyCryptor {

    private static final int GCM_WRITE_IV_LENGTH = 12;
    private static final String DEFAULT_DELIMITER = ":";

    protected final StaticKey staticKey;

    protected final CryptoService cryptoService;

    protected final String delim;

    private final Pattern delimiterPattern;

    public DefaultStaticKeyCryptor(CryptoService cryptoService, StaticKey staticKey) {
        this(cryptoService, staticKey, null);
    }

    public DefaultStaticKeyCryptor(CryptoService cryptoService, StaticKey staticKey, String delim) {
        this.cryptoService = cryptoService;
        this.staticKey = staticKey;

        this.delim = delim == null ? DEFAULT_DELIMITER : delim;
        if (usesCustomDelimiter()
                && (this.delim.isEmpty()
                        || !this.delim.chars().allMatch(DefaultStaticKeyCryptor::isDelimiterCharacter))) {
            throw new IllegalArgumentException("사용자 지정 구분자는 인코딩과 충돌하지 않는 ASCII 문장부호여야 합니다.");
        }
        this.delimiterPattern = Pattern.compile(Pattern.quote(this.delim));
    }

    @Override
    public String encrypt(byte[] msgBytes, EncodeType encodeType) {
        requireSupportedStringEncoding(encodeType);
        byte[] ivBytes = cryptoService.getRandomByte(getWriteIvLength());
        byte[] encMsgBytes = null;
        try {
            // 바이트 암호화가 IV를 지울 수 있으므로 전달할 값을 먼저 인코딩한다.
            String iv = CryptoParamUtil.toStr(ivBytes, encodeType);
            encMsgBytes = encrypt(msgBytes, ivBytes);

            return CryptoParamUtil.toStr(encMsgBytes, encodeType) + delim + iv;
        } finally {
            ClrUtil.clear(ivBytes);
            ClrUtil.clear(encMsgBytes);
        }
    }

    @Override
    public byte[] encrypt(byte[] msgBytes, byte[] ivBytes) {
        String algo = staticKey.getAlgo();
        boolean gcm = isGcm(algo);
        if (gcm && (ivBytes == null || ivBytes.length != GCM_WRITE_IV_LENGTH)) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "GCM encryption IV must be 12 bytes");
        }
        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        byte[] keyBytes = null;
        byte[] registeredIv = null;

        try {
            if (ivBytes == null) {
                registeredIv = staticKey.getIValue();
                ivBytes = registeredIv;
            }
            keyBytes = staticKey.getValue();

            cryptoParam = CryptoParam.builder()
                    .algo(algo)
                    .msgBytes(msgBytes)
                    .keyBytes(keyBytes)
                    .ivBytes(ivBytes)
                    .useIvFromKey(!gcm)
                    .build();

            cryptoResult = cryptoService.encrypt(cryptoParam);

            return cryptoResult.getResult();
        } finally {

            ClrUtil.clear(keyBytes);
            ClrUtil.clear(registeredIv);

            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    @Override
    public byte[] decrypt(String encMsgStr, EncodeType encodeType) {
        requireSupportedStringEncoding(encodeType);
        if (usesCustomDelimiter() && encMsgStr.contains(DEFAULT_DELIMITER)) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "콜론 형식의 암호문은 기본 구분자 리더에서 읽어야 합니다.");
        }
        boolean gcm = isGcm(staticKey.getAlgo());
        // 구분자를 리터럴로 해석하되, GCM에서만 마지막 빈 필드를 보존한다.
        String[] arrValues = gcm ? delimiterPattern.split(encMsgStr, -1) : delimiterPattern.split(encMsgStr);

        byte[] encMsgBytes = CryptoParamUtil.toBytes(arrValues[0], encodeType);
        byte[] ivBytes = null;
        try {
            if (arrValues.length > 1) {
                ivBytes = CryptoParamUtil.toBytes(arrValues[1], encodeType);
                if (gcm) {
                    // 빈 필드나 디코딩 실패는 누락이 아니므로 등록 IV로 대체하지 않는다.
                    requireReadableGcmIv(ivBytes);
                }
            }
            return decrypt(encMsgBytes, ivBytes);
        } finally {
            ClrUtil.clear(encMsgBytes);
            ClrUtil.clear(ivBytes);
        }
    }

    @Override
    public byte[] decrypt(byte[] encMsgBytes, byte[] ivBytes) {

        String algo = staticKey.getAlgo();
        boolean gcm = isGcm(algo);
        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        byte[] keyBytes = null;
        byte[] registeredIv = null;
        try {
            // null은 IV 필드가 없는 기존 레코드 및 기존 바이트 호출의 읽기 전용 대체 경로다.
            if (ivBytes == null) {
                registeredIv = staticKey.getIValue();
                ivBytes = registeredIv;
            }
            if (gcm) {
                requireReadableGcmIv(ivBytes);
            }
            keyBytes = staticKey.getValue();

            cryptoParam = CryptoParam.builder()
                    .algo(algo)
                    .encMsgBytes(encMsgBytes)
                    .keyBytes(keyBytes)
                    .ivBytes(ivBytes)
                    .useIvFromKey(!gcm)
                    .build();

            cryptoResult = cryptoService.decrypt(cryptoParam);

            return cryptoResult.getResult();
        } finally {

            ClrUtil.clear(keyBytes);
            ClrUtil.clear(registeredIv);

            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    public void clear() {
        if (staticKey != null) staticKey.clear();
    }

    private boolean usesCustomDelimiter() {
        return !DEFAULT_DELIMITER.equals(delim);
    }

    private void requireSupportedStringEncoding(EncodeType encodeType) {
        if (usesCustomDelimiter()
                && encodeType != EncodeType.HEX
                && encodeType != EncodeType.BASE64
                && encodeType != EncodeType.BASE64URL) {
            throw new IllegalArgumentException("사용자 지정 구분자는 HEX, BASE64, BASE64URL 문자열만 지원합니다.");
        }
    }

    private static boolean isDelimiterCharacter(int character) {
        // 지원 인코딩의 문자와 기본 구분자를 제외한 가시 ASCII 문장부호만 허용한다.
        return character >= '!'
                && character <= '~'
                && !Character.isLetterOrDigit(character)
                && "+/=-_:".indexOf(character) < 0;
    }

    private int getWriteIvLength() {
        if (isGcm(staticKey.getAlgo())) {
            return GCM_WRITE_IV_LENGTH;
        }
        byte[] registeredIv = staticKey.getIValue();
        try {
            return registeredIv.length;
        } finally {
            ClrUtil.clear(registeredIv);
        }
    }

    private static boolean isGcm(String algo) {
        return CryptoEnum.BLOCK_AES_GCM_NOPAD.equals(algo) || CryptoEnum.BLOCK_ARIA_GCM_NOPAD.equals(algo);
    }

    private static void requireReadableGcmIv(byte[] ivBytes) {
        if (ivBytes == null || ivBytes.length == 0) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "GCM requires an explicit, non-empty IV");
        }
    }
}
