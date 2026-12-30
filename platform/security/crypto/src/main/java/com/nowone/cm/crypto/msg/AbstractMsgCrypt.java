package com.nowone.cm.crypto.msg;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoParamUtil;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringByteUtil;
import com.nowone.cm.util.StringCheck;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.security.auth.Destroyable;

public abstract class AbstractMsgCrypt implements Destroyable {

    protected CryptoService cryptoService;

    /** encrypt algorithem */
    protected String blockAlgo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;

    /** Mac 알고리즘 */
    protected String macAlgo = CryptoEnum.MAC_SHA256;

    /** PKI 알고리즘 */
    protected String pkiAlgo = CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;

    /** byte 문자열 인코딩 */
    protected EncodeType encoding = EncodeType.BASE64URL;

    /** data 암호화 키 */
    protected byte[] dataKey;

    /** public key로 암호호된 dataKey */
    protected String encDataKey;

    /**
     * 제거
     */
    public void clear() {
        ClrUtil.clear(dataKey);
        encDataKey = null;
    }

    protected byte[] stringToBytes(String source) {
        return stringToBytes(source, encoding);
    }

    protected byte[] stringToBytes(String source, EncodeType encoding) {
        return CryptoParamUtil.toBytes(source, encoding);
    }

    protected String bytesToString(byte[] source) {
        return bytesToString(source, encoding);
    }

    protected String bytesToString(byte[] source, EncodeType encoding) {
        return CryptoParamUtil.toStr(source, encoding);
    }

    public String getBlockAlgo() {
        return blockAlgo;
    }

    public EncodeType getEncoding() {
        return encoding;
    }

    protected String getEncDataKey() {
        return this.encDataKey;
    }

    public CmKeyBundle getKeyBundle() {
        return new CmKeyBundle(dataKey.clone(), blockAlgo);
    }

    protected String encryptData(String msg) {

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;
        byte[] ivBytes = null;
        try {

            if (CryptoEnum.BLOCK_AES_GCM_NOPAD.equals(blockAlgo) || CryptoEnum.BLOCK_ARIA_GCM_NOPAD.equals(blockAlgo)) {
                ivBytes = cryptoService.getRandomByte(12);
            } else {
                ivBytes = cryptoService.getRandomByte(16);
            }

            String ivStr = bytesToString(ivBytes, encoding);

            cryptoParam = CryptoParam.builder()
                    .algo(blockAlgo)
                    .msgBytes(StringByteUtil.toBytes(msg))
                    .keyBytes(dataKey.clone())
                    .ivBytes(ivBytes)
                    .build();

            cryptoResult = cryptoService.encrypt(cryptoParam);
            String result = cryptoResult.toStr(encoding);

            cryptoResult.clear();

            return result + ":" + ivStr;
        } finally {
            ClrUtil.clear(ivBytes);

            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    protected String decryptData(String encMsg) {

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;
        try {

            String[] encMsgArr = encMsg.split(":");

            String encMsgData = encMsgArr[0];
            String ivStr = encMsgArr[1];

            cryptoParam = CryptoParam.builder()
                    .algo(blockAlgo)
                    .encMsgBytes(stringToBytes(encMsgData, encoding))
                    .keyBytes(dataKey.clone())
                    .ivBytes(stringToBytes(ivStr, encoding))
                    .build();

            cryptoResult = cryptoService.decrypt(cryptoParam);
            String result = cryptoResult.toStr(EncodeType.NONE);

            return result;
        } finally {
            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /** 호환 모드는 trim 후 빈 MAC을 생략으로 처리하고, 제공된 값은 본문 복호 전에 검증한다. */
    protected boolean checkVerifyMac(String encData, String encDataMac, boolean isThrow) {
        if (StringCheck.isEmpty(encDataMac)) {
            return true;
        }

        byte[] expectedMac = null;
        byte[] signedBytes = null;
        CryptoResult cryptoResult = null;
        try {
            try {
                expectedMac = CryptoParamUtil.toBytes(encDataMac, encoding);
            } catch (IllegalArgumentException e) {
                // 디코더 예외에는 입력 조각이 들어갈 수 있으므로 원인을 반향하지 않는다.
                return invalidMac(isThrow);
            }
            if (expectedMac == null) {
                return invalidMac(isThrow);
            }
            // 설정·키·제공자 오류는 위 디코드 오류 처리에 포함하지 않는다.
            cryptoResult = calculateMessageMac(encData);
            signedBytes = cryptoResult.getResult();
            return MessageDigest.isEqual(expectedMac, signedBytes) || invalidMac(isThrow);
        } finally {
            ClrUtil.clear(expectedMac);
            ClrUtil.clear(signedBytes);
            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /** 전체 암호문 문자열의 별도 MAC을 봉투에 사용할 인코딩으로 반환한다. */
    protected String encodeMessageMac(String encData) {
        CryptoResult cryptoResult = calculateMessageMac(encData);
        try {
            return cryptoResult.toStr(encoding);
        } finally {
            cryptoResult.clear();
        }
    }

    private CryptoResult calculateMessageMac(String encData) {
        byte[] copyDataKey = null;
        byte[] messageBytes = null;
        CryptoParam cryptoParam = null;
        try {
            copyDataKey = dataKey.clone();
            messageBytes = StringByteUtil.toBytes(encData, StandardCharsets.UTF_8);
            // 기존 CryptoParam의 유효 키 처리(최대 32바이트)를 유지한다. HMAC에는 IV가 필요 없다.
            cryptoParam = CryptoParam.builder()
                    .algo(macAlgo)
                    .msgBytes(messageBytes)
                    .keyBytes(copyDataKey)
                    .useIvFromKey(false)
                    .build();
            return cryptoService.getMACHash(cryptoParam);
        } finally {
            // 빌더 실패 또는 키 절단으로 파라미터와 원본 사본이 다른 경우에도 모두 소거한다.
            if (cryptoParam != null) {
                cryptoParam.clear();
            }
            ClrUtil.clear(messageBytes);
            ClrUtil.clear(copyDataKey);
        }
    }

    private static boolean invalidMac(boolean isThrow) {
        if (isThrow) {
            throw new CmException(CmErrorCode.VERIFY_MAC_INVALID);
        }
        return false;
    }

    @Override
    public void destroy() {
        clear();
    }
}
