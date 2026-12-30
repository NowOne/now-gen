/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.service.abst;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmSecretKeySpec;
import com.nowone.cm.crypto.service.CryptoFactory;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HexUtil;
import com.nowone.cm.util.StringByteUtil;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.security.DrbgParameters;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.KeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractCryptoService implements CryptoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractCryptoService.class);

    protected static final int DEFAULT_RANDOM_LENGTH = 16;

    private static final String NUMERIC_CHARS = "0123456789";
    private static final String ALPHA_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final String ALPHA_NUM_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private static final SecureRandom DEFAULT_SECURE_RANDOM;

    static {
        try {
            // SHA-256 기반의 DRBG 파라미터 설정 (보안 강도 256비트, 예측 저항 기능 활성화)
            DrbgParameters.Instantiation params =
                    DrbgParameters.instantiation(256, DrbgParameters.Capability.PR_AND_RESEED, null);

            // DRBG 알고리즘을 지정하여 SecureRandom 인스턴스 생성
            DEFAULT_SECURE_RANDOM = SecureRandom.getInstance("DRBG", params);

            // Optional: Warm up or generate initial bytes during class loading
            byte[] bytes = new byte[32];
            DEFAULT_SECURE_RANDOM.nextBytes(bytes);

        } catch (NoSuchAlgorithmException e) {
            // If initialization fails, throw an InitializerError to halt class loading safely
            throw new ExceptionInInitializerError("Failed to initialize SHA256DRBG SecureRandom: " + e.getMessage());
        }
    }

    protected final CryptoEnum.BlockKeyType defaultBlockKeyType = CryptoEnum.BlockKeyType.AES_256;
    protected final CryptoEnum.BlockType defaultBlockType = CryptoEnum.BlockType.AES_GCM_NOPAD;
    protected final CryptoEnum.PkiKeyType defaultPkiKeyType = CryptoEnum.PkiKeyType.RSA_2048;
    protected final CryptoEnum.PkiType defaultPkiType = CryptoEnum.PkiType.RSA_ECB_OAEP_SHA256;
    protected final CryptoEnum.SignType defaultSignType = CryptoEnum.SignType.PS256;
    protected final CryptoEnum.MacType defaultMacType = CryptoEnum.MacType.SHA256;
    protected final CryptoEnum.HashType defaultHashType = CryptoEnum.HashType.SHA256;
    protected final CryptoEnum.RandomType defaultRandomType = CryptoEnum.RandomType.SHA1;
    protected final CryptoEnum.KeyFactoryType defaultKeyFactoryType = CryptoEnum.KeyFactoryType.RSA;

    public byte[] getBytes(String source) {
        return StringByteUtil.toBytes(source);
    }

    public byte[] getBytes(String source, Charset charset) {
        return StringByteUtil.toBytes(source, charset);
    }

    public String getString(byte[] sourceBytes) {
        return StringByteUtil.toStr(sourceBytes);
    }

    public String getString(byte[] sourceBytes, Charset charset) {
        return StringByteUtil.toStr(sourceBytes, charset);
    }

    /**
     * 기본 구현은 아무 일도 하지 않는다.
     * 필요 시 자식 클래스에서 override 한다.
     */
    @Override
    public void setMode(int mode) {
        // no-op
    }

    /**
     * binary to hex
     */
    public String binaryToHex(byte[] bytes) {
        return HexUtil.toHex(bytes);
    }

    /**
     * hex to binary
     */
    public byte[] hexToBinary(String hex) {
        return HexUtil.fromHex(hex);
    }

    protected SecureRandom getSecureRandom() {
        return DEFAULT_SECURE_RANDOM;
    }

    /**
     * KeySpec 생성
     */
    protected KeySpec getKeySpec(CryptoEnum.KeySpecType keySpecType, byte[] keyBytes, String algorithm) {
        requireNotNull(keySpecType, "keySpecType");
        requireNotNull(keyBytes, "keyBytes");

        switch (keySpecType) {
            case X509:
                return new X509EncodedKeySpec(keyBytes);
            case PKCS8:
                return new PKCS8EncodedKeySpec(keyBytes);
            case SECRET:
                if (algorithm == null || algorithm.trim().isEmpty()) {
                    throw new CmException(CmErrorCode.CRYPTO_ERROR, "Algorithm is required for SECRET KeySpec");
                }
                return new CmSecretKeySpec(keyBytes, algorithm);
            default:
                throw unsupported("KeySpec", keySpecType);
        }
    }

    /**
     * Block Key 알고리즘
     */
    protected String getBlockKeyAlgorithm(CryptoEnum.BlockKeyType keyType) {
        requireNotNull(keyType, "blockKeyType");
        return keyType.getAlgorithm();
    }

    /**
     * 비대칭 키 알고리즘
     */
    protected String getPkiKeyAlgorithm(CryptoEnum.PkiKeyType pkiKeyType) {
        requireNotNull(pkiKeyType, "pkiKeyType");
        return pkiKeyType.getAlgorithm();
    }

    /**
     * KeyFactory 알고리즘
     */
    protected String getKeyFactoryAlgorithm(CryptoEnum.KeyFactoryType keyFactoryType) {
        requireNotNull(keyFactoryType, "keyFactoryType");
        return keyFactoryType.getAlgorithm();
    }

    /**
     * Signature 알고리즘
     */
    protected String getSignAlgorithm(CryptoEnum.SignType signType) {
        requireNotNull(signType, "signType");

        return switch (signType) {
            case RS256 -> "SHA256withRSA";
            case RS384 -> "SHA384withRSA";
            case RS512 -> "SHA512withRSA";
            case PS256, PS384, PS512 -> "RSASSA-PSS";
            default -> throw unsupported("signature type", signType);
        };
    }

    /**
     * Block Cipher 알고리즘
     */
    protected String getBlockAlgorithm(CryptoEnum.BlockType blockType) {
        requireNotNull(blockType, "blockType");

        switch (blockType) {
            case AES_CBC_NOPAD:
                return "AES/CBC/NoPadding";
            case AES_CBC_PKCS5:
                return "AES/CBC/PKCS5Padding";
            case AES_GCM_NOPAD:
                return "AES/GCM/NoPadding";
            case SEED_CBC_NOPAD:
                return "SEED/CBC/NoPadding";
            case SEED_CBC_PKCS5:
                return "SEED/CBC/PKCS5Padding";
            case ARIA_CBC_NOPAD:
                return "ARIA/CBC/NoPadding";
            case ARIA_CBC_PKCS5:
                return "ARIA/CBC/PKCS5Padding";
            case ARIA_GCM_NOPAD:
                return "ARIA/GCM/NoPadding";
            default:
                throw unsupported("BlockType", blockType);
        }
    }

    /**
     * Password Hahs 알고리즘
     */
    protected String getPwHashAlgorithm(CryptoEnum.PwHashType pwHashType) {
        requireNotNull(pwHashType, "pwHashType");

        switch (pwHashType) {
            case PBKDF2_SHA1:
                return "PBKDF2WithHmacSHA1";
            case PBKDF2_SHA256:
                return "PBKDF2WithHmacSHA256";
            case PBKDF2_SHA512:
                return "PBKDF2WithHmacSHA512";
            default:
                throw unsupported("pwHashType", pwHashType);
        }
    }

    /**
     * PKI Cipher 알고리즘
     */
    protected String getPkiAlgorithm(CryptoEnum.PkiType pkiType) {
        requireNotNull(pkiType, "pkiType");

        switch (pkiType) {
            case RSA_ECB_PKIC1:
                return "RSA/ECB/PKCS1Padding";
            case RSA_ECB_OAEP_SHA1:
                return "RSA/ECB/OAEPWithSHA-1AndMGF1Padding";
            case RSA_ECB_OAEP_SHA256:
                return "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
            default:
                throw unsupported("PkiType", pkiType);
        }
    }

    /**
     * MAC 알고리즘
     */
    protected String getMacAlgorithm(CryptoEnum.MacType macType) {
        requireNotNull(macType, "macType");

        switch (macType) {
            case SHA256:
                return "HmacSHA256";
            case SHA384:
                return "HmacSHA384";
            case SHA512:
                return "HmacSHA512";
            default:
                throw unsupported("MacType", macType);
        }
    }

    /**
     * Hash 알고리즘
     */
    protected String getHashAlgorithm(CryptoEnum.HashType hashType) {
        requireNotNull(hashType, "hashType");

        switch (hashType) {
            case SHA1:
                return "SHA-1";
            case SHA256:
                return "SHA-256";
            case SHA384:
                return "SHA-384";
            case SHA512:
                return "SHA-512";
            case MD5:
                return "MD5";
            default:
                throw unsupported("HashType", hashType);
        }
    }

    /**
     * SecureRandom 알고리즘
     */
    protected String getRandomAlgorithm(CryptoEnum.RandomType randomType) {
        requireNotNull(randomType, "randomType");

        switch (randomType) {
            case SHA1:
                return "SHA1PRNG";
            case SHA256_PRNG:
                return "SHA256PRNG";
            case SHA256_DRBG:
                return "SHA256DRBG";
            default:
                throw unsupported("RandomType", randomType);
        }
    }

    /**
     * ByteBuffer 내용을 0으로 덮어쓴다.
     */
    protected void clear(ByteBuffer byteBuffer) {
        if (byteBuffer == null || byteBuffer.isReadOnly()) {
            return;
        }

        byteBuffer.clear();
        int capacity = byteBuffer.capacity();

        if (capacity == 0) {
            return;
        }

        byte[] zeros = new byte[Math.min(capacity, 4096)];

        while (byteBuffer.hasRemaining()) {
            int length = Math.min(byteBuffer.remaining(), zeros.length);
            byteBuffer.put(zeros, 0, length);
        }

        byteBuffer.clear();
    }

    /**
     * 암호화 객체를 생성 한다.
     * 에러 처리를 공통화 한다.
     * @param <T>
     * @param factory
     * @param algorithm
     * @param provider
     * @return
     */
    protected <T> T createCryptoObj(CryptoFactory<T> factory, String algorithm, String provider) {
        try {
            return factory.create(algorithm, provider);
        } catch (GeneralSecurityException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    /**
     * 숫자 랜덤 문자
     */
    @Override
    public char[] getRandomNumeric(int length) {
        return getRandomLimitChars(length, NUMERIC_CHARS);
    }

    /**
     * 영문 랜덤 문자
     */
    @Override
    public char[] getRandomAlpha(int length) {
        return getRandomLimitChars(length, ALPHA_CHARS);
    }

    /**
     * 영문+숫자 랜덤 문자
     */
    @Override
    public char[] getRandomAlphaNum(int length) {
        return getRandomLimitChars(length, ALPHA_NUM_CHARS);
    }

    @Override
    public char[] getRandomLimitChars(int length, String limitChars) {
        if (limitChars == null || limitChars.isEmpty()) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "limitChars must not be empty");
        }

        int actualLength = (length > 0) ? length : DEFAULT_RANDOM_LENGTH;

        char[] result = new char[actualLength];

        SecureRandom rnd = getSecureRandom();
        int limit = limitChars.length();
        for (int i = 0; i < actualLength; i++) {
            result[i] = limitChars.charAt(rnd.nextInt(limit));
        }

        return result;
    }

    protected void requireNotNull(Object value, String name) {
        if (value == null) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, name + " must not be null");
        }
    }

    protected CmException unsupported(String type, Object value) {
        return new CmException(CmErrorCode.CRYPTO_ERROR, "Not Supported " + type + ": " + value);
    }

    @Override
    public void clear(KeySpec keySpec) {
        if (keySpec == null) {
            return;
        }

        try {
            ClrUtil.clear(keySpec);
        } catch (Exception e) {
            LOGGER.warn("KeySpec wipe failed", e);
        }
    }

    @Override
    public void clear(Key key) {
        if (key == null) {
            return;
        }

        try {
            ClrUtil.clear(key);
        } catch (Exception e) {
            LOGGER.warn("Keyc wipe failed", e);
        }
    }

    @Override
    public void clear(AlgorithmParameterSpec parameterSpec) {
        if (parameterSpec == null) {
            return;
        }

        try {
            ClrUtil.clear(parameterSpec);
        } catch (Exception e) {
            LOGGER.warn("AlgorithmParameterSpec wipe failed", e);
        }
    }
}
