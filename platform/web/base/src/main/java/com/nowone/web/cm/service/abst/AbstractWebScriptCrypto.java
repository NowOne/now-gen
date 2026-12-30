package com.nowone.web.cm.service.abst;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.web.cm.service.WebScriptCrypto;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.ProviderException;
import java.security.PublicKey;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

public abstract class AbstractWebScriptCrypto implements WebScriptCrypto {

    protected String pkiAlgo = CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;
    protected String blockAlgo = CryptoEnum.BLOCK_AES_GCM_NOPAD;

    private int staticCryptoLimitTime = 60; // 암호화 검사 시간 (초)

    protected CryptoService cryptoService;

    public AbstractWebScriptCrypto(CryptoService cryptoService) {
        this(cryptoService, null, null);
    }

    public AbstractWebScriptCrypto(CryptoService cryptoService, String pkiAlgo, String blockAlgo) {

        this.cryptoService = cryptoService;

        if (pkiAlgo != null) {
            this.pkiAlgo = pkiAlgo;
        }

        if (blockAlgo != null) {
            this.blockAlgo = blockAlgo;
        }
    }

    protected byte[] decryptByPrivateKey(byte[] encMsgBytes, PrivateKey privateKey) {
        PkiCryptoParam pkiParam = null;
        CryptoResult crpytoResult = null;

        try {
            pkiParam = PkiCryptoParam.builder()
                    .algo(pkiAlgo)
                    .encMsgBytes(encMsgBytes)
                    .privateKey(privateKey)
                    .build();

            crpytoResult = cryptoService.decryptPki(pkiParam);
            return crpytoResult.getResult();

        } finally {
            ClrUtil.clear(encMsgBytes);

            if (pkiParam != null) pkiParam.clear();
            if (crpytoResult != null) crpytoResult.clear();
        }
    }

    protected byte[] encryptByPublicKey(byte[] sourceBytes, PublicKey publicKey) {

        PkiCryptoParam pkiParam = null;
        CryptoResult crpytoResult = null;

        try {

            pkiParam = PkiCryptoParam.builder()
                    .algo(pkiAlgo)
                    .msgBytes(sourceBytes)
                    .publicKey(publicKey)
                    .build();

            crpytoResult = cryptoService.encryptPki(pkiParam);
            return crpytoResult.getResult();

        } catch (Exception e) {
            throw new CmException(e);
        } finally {
            ClrUtil.clear(sourceBytes);

            if (pkiParam != null) pkiParam.clear();
            if (crpytoResult != null) crpytoResult.clear();
        }
    }

    protected byte[] getIvByte(byte[] keyBytes) {
        byte[] ivBytes = new byte[16];

        int start = keyBytes.length - 16;
        System.arraycopy(keyBytes, start, ivBytes, 0, 16);

        return ivBytes;
    }

    protected byte[] encryptBlock(byte[] sourceBytes, CmKeyBundle keyBundle) {
        CryptoParam cryptoParam = null;
        CryptoResult crpytoResult = null;

        try {
            cryptoParam = CryptoParam.builder()
                    .algo(keyBundle.getAlgo())
                    .msgBytes(sourceBytes)
                    .keyBytes(keyBundle.getKeyBytes())
                    .ivBytes(keyBundle.getIvBytes())
                    .build();

            crpytoResult = cryptoService.encrypt(cryptoParam);
            return crpytoResult.getResult();

        } finally {
            ClrUtil.clear(sourceBytes);

            if (cryptoParam != null) cryptoParam.clear();
            if (crpytoResult != null) crpytoResult.clear();
        }
    }

    protected byte[] decryptBlock(byte[] encMsgBytes, CmKeyBundle keyBundle) {
        byte[] keyBytes = null;
        byte[] ivBytes = null;
        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        try {
            keyBytes = keyBundle.getKeyBytes();
            ivBytes = keyBundle.getIvBytes();
            cryptoParam = CryptoParam.builder()
                    .algo(keyBundle.getAlgo())
                    .encMsgBytes(encMsgBytes)
                    .keyBytes(keyBytes)
                    .ivBytes(ivBytes)
                    .build();

            cryptoResult = cryptoService.decrypt(cryptoParam);
            return cryptoResult.getResult();
        } finally {
            ClrUtil.clear(encMsgBytes);
            ClrUtil.clear(keyBytes);
            ClrUtil.clear(ivBytes);

            if (cryptoParam != null) cryptoParam.clear();
            if (cryptoResult != null) cryptoResult.clear();
        }
    }

    /**
     * 공개키 비밀키를 생성한다.
     * @return
     */
    @Override
    public KeyPair generateKeyPair() {

        try {

            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");

            keyPairGenerator.initialize(2048);

            return keyPairGenerator.genKeyPair();

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(e);
        }
    }

    @Override
    public byte[] decryptPKI(String encMsg, PrivateKey privateKey) {
        return decryptByPrivateKey(Base64Util.decode(encMsg), privateKey);
    }

    @Override
    public byte[] encryptPKI(byte[] sourceBytes, PublicKey publicKey) {

        byte[] encBytes = null;
        try {
            encBytes = encryptByPublicKey(sourceBytes, publicKey);
            return Base64Util.encode(encBytes);
        } finally {
            ClrUtil.clear(sourceBytes);
            ClrUtil.clear(encBytes);
        }
    }

    @Override
    public byte[] encrypt(byte[] sourceBytes, CmKeyBundle keyBundle) {
        return encryptBlock(sourceBytes, keyBundle);
    }

    @Override
    public byte[] decrypt(String encValue, CmKeyBundle keyBundle) {
        if (encValue == null || keyBundle == null) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }

        byte[] sourceBytes = null;
        byte[] ivBytes = null;
        byte[] keyBytes = null;
        CmKeyBundle fieldKeyBundle = null;
        try {
            // 암호문[:IV] 형식이다. IV를 생략하거나 비워 두면 기존 번들의 IV를 사용한다.
            String[] parts = encValue.split(":", 3);
            if (parts.length > 2 || parts[0].isEmpty()) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }
            sourceBytes = Base64Util.decode(parts[0]);
            if (parts.length == 1 || parts[1].isEmpty()) {
                return decryptBlock(sourceBytes, keyBundle);
            }

            ivBytes = Base64Util.decode(parts[1]);
            keyBytes = keyBundle.getKeyBytes();
            fieldKeyBundle = new CmKeyBundle(keyBytes, ivBytes, keyBundle.getAlgo());
            return decryptBlock(sourceBytes, fieldKeyBundle);
        } catch (IllegalArgumentException | ProviderException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        } catch (CmException e) {
            throw withoutCryptoDetail(e);
        } finally {
            ClrUtil.clear(sourceBytes);
            ClrUtil.clear(ivBytes);
            ClrUtil.clear(keyBytes);
            if (fieldKeyBundle != null) fieldKeyBundle.destroy();
        }
    }

    @Override
    public CmKeyBundle getKeyBundle(String encKey, PrivateKey privateKey) {
        if (encKey == null || privateKey == null) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }

        byte[] keyBytes = null;
        byte[] timeKeyBytes = null;
        byte[] encTimeBytes = null;
        byte[] ivTimeBytes = null;

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;

        try {
            // 세션 번들은 암호화된 키:암호화된 시간:시간 IV 세 항목이 모두 필요하다.
            String[] parts = encKey.split(":", 4);
            if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }
            encTimeBytes = Base64Util.decode(parts[1]);
            ivTimeBytes = Base64Util.decode(parts[2]);
            keyBytes = decryptPKI(parts[0], privateKey);
            if (keyBytes == null || keyBytes.length == 0) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }

            timeKeyBytes = keyBytes.clone();
            cryptoParam = CryptoParam.builder()
                    .algo(blockAlgo)
                    .encMsgBytes(encTimeBytes)
                    .keyBytes(timeKeyBytes)
                    .ivBytes(ivTimeBytes)
                    .build();

            cryptoResult = cryptoService.decrypt(cryptoParam);

            String timeStr = cryptoResult.toStr(EncodeType.NONE);

            // 클라이언트 시각의 경과 시간만 검사한다. 미래 시각 제한이나 단회성 검사는 하지 않는다.
            long maxTime = Long.parseLong(timeStr.trim()) + staticCryptoLimitTime * 1000;
            long curTime = System.currentTimeMillis();
            if (curTime > maxTime) {
                // 현재 시간 더 크면
                throw new CmException(CmErrorCode.TIME_EXPIRED);
            }

            return new CmKeyBundle(keyBytes, null, blockAlgo);
        } catch (IllegalArgumentException | ProviderException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        } catch (CmException e) {
            throw withoutCryptoDetail(e);
        } finally {
            ClrUtil.clear(keyBytes);
            ClrUtil.clear(timeKeyBytes);
            ClrUtil.clear(encTimeBytes);
            ClrUtil.clear(ivTimeBytes);

            if (cryptoParam != null) cryptoParam.clear();
            if (cryptoResult != null) cryptoResult.clear();
        }
    }

    private static CmException withoutCryptoDetail(CmException exception) {
        // 공급자가 원인을 담았더라도 암호화 오류는 코드만 전달한다.
        return CmErrorCode.CRYPTO_ERROR.isEqual(exception.getErrorId())
                ? new CmException(CmErrorCode.CRYPTO_ERROR)
                : exception;
    }

    @Override
    public Map<String, byte[]> decryptMap(Map<String, String> encMap, String symKeyEnc, PrivateKey privateKey) {

        if (encMap == null || encMap.isEmpty()) {
            return Collections.emptyMap();
        }

        if (StringCheck.isEmpty(symKeyEnc) || privateKey == null) {
            return Collections.emptyMap();
        }

        CmKeyBundle keyBundle = null;

        try {
            keyBundle = getKeyBundle(symKeyEnc, privateKey);

            return decryptMap(encMap, keyBundle);
        } finally {
            if (keyBundle != null) keyBundle.destroy();
        }
    }

    @Override
    public Map<String, byte[]> decryptMap(Map<String, String> encMap, CmKeyBundle keyBundle) {

        if (encMap == null || encMap.isEmpty()) {
            return Collections.emptyMap();
        }

        return encMap.entrySet().stream()
                .filter(e -> StringCheck.isNotEmpty(e.getValue()))
                .collect(Collectors.toConcurrentMap(
                        Map.Entry::getKey, e -> decrypt(e.getValue(), keyBundle) // CmKeyBundle이 thread-safe임을 전제
                        ));
    }
}
