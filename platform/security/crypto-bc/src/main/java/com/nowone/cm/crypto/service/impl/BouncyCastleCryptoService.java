/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.service.abst.AbstractBaseCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Security;
import java.security.Signature;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.NoSuchPaddingException;
import org.bouncycastle.crypto.BufferedBlockCipher;
import org.bouncycastle.crypto.DefaultBufferedBlockCipher;
import org.bouncycastle.crypto.Digest;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.digests.SHA384Digest;
import org.bouncycastle.crypto.digests.SHA512Digest;
import org.bouncycastle.crypto.engines.AESEngine;
import org.bouncycastle.crypto.engines.ARIAEngine;
import org.bouncycastle.crypto.engines.SEEDEngine;
import org.bouncycastle.crypto.macs.HMac;
import org.bouncycastle.crypto.modes.CBCBlockCipher;
import org.bouncycastle.crypto.modes.CBCModeCipher;
import org.bouncycastle.crypto.modes.GCMBlockCipher;
import org.bouncycastle.crypto.modes.GCMModeCipher;
import org.bouncycastle.crypto.paddings.PKCS7Padding;
import org.bouncycastle.crypto.paddings.PaddedBufferedBlockCipher;
import org.bouncycastle.crypto.params.AEADParameters;
import org.bouncycastle.crypto.params.KeyParameter;
import org.bouncycastle.crypto.params.ParametersWithIV;
import org.bouncycastle.crypto.prng.BasicEntropySourceProvider;
import org.bouncycastle.crypto.prng.EntropySourceProvider;
import org.bouncycastle.crypto.prng.SP800SecureRandomBuilder;
import org.bouncycastle.jcajce.util.BCJcaJceHelper;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

/**
 * BouncyCastle 암호화 구현체 ( bouncycastle.org)
 * @author nowone
 *
 */
public class BouncyCastleCryptoService extends AbstractBaseCryptoService {

    // "BC"  JCE 기반으로 되어 있으며 프로바이더 명
    protected static final String PROVIDER_NAME = BouncyCastleProvider.PROVIDER_NAME;

    private static final SecureRandom BC_SECURE_RANDOM;

    static {
        try {
            // 엔트로피 시드 공급자 생성 (Prediction Resistance 활성화)
            SecureRandom seedSource = new SecureRandom();
            EntropySourceProvider entropyProvider = new BasicEntropySourceProvider(seedSource, true);

            // SP 800-90A HMAC-SHA256 DRBG 빌드 (보안 강도 256비트, Prediction Resistance 활성화)
            BC_SECURE_RANDOM = new SP800SecureRandomBuilder(entropyProvider)
                    .setSecurityStrength(256)
                    .buildHMAC(
                            new HMac(new SHA256Digest()), // HMac 객체 생성
                            null, // Personalization String (필요 없을 경우 null)
                            true // Prediction Resistance = true
                            );

            // 사전 웜업 (Warm-up)
            byte[] bytes = new byte[32];
            BC_SECURE_RANDOM.nextBytes(bytes);

        } catch (Exception e) {
            // 초기화 실패 시 클래스 로딩을 안전하게 중단 (Fail-fast)
            throw new ExceptionInInitializerError(
                    "Failed to initialize BouncyCastle SHA256DRBG SecureRandom: " + e.getMessage());
        }
    }

    private BCJcaJceHelper jceHelper = new BCJcaJceHelper();

    public BouncyCastleCryptoService() {}

    public BouncyCastleCryptoService(boolean isProvider) {
        if (isProvider && Security.getProvider(PROVIDER_NAME) == null) {
            // provider 등록이 필요한 경우
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    @Override
    protected String getProviderName() {
        // 기본 사용
        return null;
    }

    @Override
    public void init() {}

    /**
     * SEED 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected boolean isSeed() {
        return true;
    }

    /**
     * ARIA 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected boolean isAria() {
        return true;
    }

    /**
     * AES 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected boolean isAES() {
        return true;
    }

    @Override
    protected boolean isSignRSA(CryptoEnum.SignType signType) {
        return true;
    }

    @Override
    protected SecureRandom getSecureRandom() {
        return BC_SECURE_RANDOM;
    }

    @Override
    public boolean selfTest() {
        return true;
    }

    // 자체 구현 필요  ////////////////////////////////////////////////////

    @Override
    protected KeyGenerator getKeyGenerator(CryptoEnum.BlockKeyType keyType, String provider) {
        // "AES"
        String algorithm = getBlockKeyAlgorithm(keyType);
        int length = keyType.getLength();

        try {

            KeyGenerator keyGen = jceHelper.createKeyGenerator(algorithm);
            keyGen.init(length);

            return keyGen;
        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    protected Cipher getCipher(CryptoEnum.BlockType blockType, String provider) {

        String algorithm = getBlockAlgorithm(blockType);

        try {

            return jceHelper.createCipher(algorithm);

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (NoSuchPaddingException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    protected Cipher getPkiCipher(CryptoEnum.PkiType pkiType, String provider) {

        String algorithm = getPkiAlgorithm(pkiType);

        try {

            return jceHelper.createCipher(algorithm);

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (NoSuchPaddingException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    protected Signature getSignature(CryptoEnum.SignType signType, String provider) {

        return createCryptoObj(
                (algorithm, ignored) -> configureSignature(jceHelper.createSignature(algorithm), signType),
                getSignAlgorithm(signType),
                provider);
    }

    @Override
    protected Mac getMac(CryptoEnum.MacType macType, String provider) {

        String algorithm = getMacAlgorithm(macType);

        try {

            return jceHelper.createMac(algorithm);

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    protected KeyFactory getKeyFactory(CryptoEnum.KeyFactoryType keyFactoryType, String provider) {

        String algorithm = getKeyFactoryAlgorithm(keyFactoryType);

        try {

            return jceHelper.createKeyFactory(algorithm);

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    // ==================================== 자체 구현

    protected CBCModeCipher getEngine(CryptoEnum.BlockType blockType) {

        switch (blockType.getAlgorithm()) {
            case "ARIA":
                return CBCBlockCipher.newInstance(new ARIAEngine());
            case "SEED":
                return CBCBlockCipher.newInstance(new SEEDEngine());
            case "AES":
                return CBCBlockCipher.newInstance(AESEngine.newInstance());
            default:
                throw new IllegalArgumentException("Unsupported algorithm: " + blockType.getAlgorithm());
        }
    }

    protected BufferedBlockCipher getBlockCipher(CryptoEnum.BlockType blockType) {

        CBCModeCipher cbcCipher = getEngine(blockType);

        switch (blockType.getPadding()) {
            case "PKCS5":
            case "PKCS7":
                return new PaddedBufferedBlockCipher(cbcCipher, new PKCS7Padding());
            case "NOPAD":
                return new DefaultBufferedBlockCipher(cbcCipher);
            default:
                throw new IllegalArgumentException("Unsupported padding: " + blockType.getPadding());
        }
    }

    @Override
    protected byte[] doCrypt(
            int cipherMode, byte[] encSourceBytes, byte[] keyBytes, byte[] ivBytes, CryptoEnum.BlockType blockType) {
        if (blockType.getMode().equals("GCM")) {
            return this.doGCMBlockCipher(
                    cipherMode == Cipher.ENCRYPT_MODE, encSourceBytes, keyBytes, ivBytes, blockType);
        }

        return this.doBlockCipher(cipherMode == Cipher.ENCRYPT_MODE, encSourceBytes, keyBytes, ivBytes, blockType);
    }

    protected byte[] doGCMBlockCipher(
            boolean forEncryption,
            byte[] sourceBytes,
            byte[] keyBytes,
            byte[] ivBytes,
            CryptoEnum.BlockType blockType) {

        GCMModeCipher cipher = null;

        KeyParameter keyParam = null;
        AEADParameters ivParam = null;

        byte[] out = null;
        boolean outputTransferred = false;
        try {
            try {

                if (blockType.getAlgorithm().equals("ARIA")) {
                    cipher = GCMBlockCipher.newInstance(new ARIAEngine());
                } else {
                    cipher = GCMBlockCipher.newInstance(AESEngine.newInstance());
                }

                keyParam = new KeyParameter(keyBytes);
                ivParam = new AEADParameters(keyParam, 128, ivBytes);

                cipher.init(forEncryption, ivParam);

                out = new byte[cipher.getOutputSize(sourceBytes.length)];
                int len = cipher.processBytes(sourceBytes, 0, sourceBytes.length, out, 0);

                // 여기서 태그가 맞지 않으면 InvalidCipherTextException 발생 (데이터 위변조 감지)
                len += cipher.doFinal(out, len);

            } catch (Exception e) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
            } finally {
                ClrUtil.clear(keyBytes);
                ClrUtil.clear(ivBytes);

                if (keyParam != null) {
                    ClrUtil.clear(keyParam.getKey());
                }

                if (cipher != null) {
                    cipher.reset();
                    cipher = null;
                }
            }
            // 기존 finally의 정리까지 성공한 뒤에만 출력 배열의 소유권을 호출자에게 넘긴다.
            outputTransferred = true;
            return out;
        } finally {
            // 인증·중간 처리·reset 실패 모두에서 아직 이전하지 않은 임시 출력을 소거한다.
            // 성공 반환 배열은 복사하거나 지우지 않아 기존 반환 형식과 소유권을 유지한다.
            if (!outputTransferred) {
                ClrUtil.clear(out);
            }
        }
    }

    protected byte[] doBlockCipher(
            boolean forEncryption,
            byte[] sourceBytes,
            byte[] keyBytes,
            byte[] ivBytes,
            CryptoEnum.BlockType blockType) {

        BufferedBlockCipher cipher = null;

        byte[] out = null;

        KeyParameter keyParam = null;
        ParametersWithIV ivParam = null;

        try {

            // String algorithm = this.getChiperAlgorithm(algo);

            // CipherSpec spec = parseCipherSpec(algorithm);

            cipher = getBlockCipher(blockType);

            keyParam = new KeyParameter(keyBytes);

            ivParam = new ParametersWithIV(keyParam, ivBytes);
            cipher.init(forEncryption, ivParam);

            out = new byte[cipher.getOutputSize(sourceBytes.length)];
            int len = cipher.processBytes(sourceBytes, 0, sourceBytes.length, out, 0);
            len += cipher.doFinal(out, len);

            byte[] result = new byte[len];
            System.arraycopy(out, 0, result, 0, len);

            return result;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
            ClrUtil.clear(ivBytes);
            ClrUtil.clear(out);

            if (keyParam != null) {
                ClrUtil.clear(keyParam.getKey());
            }

            if (ivParam != null) {
                ClrUtil.clear(ivParam.getIV());
            }

            if (cipher != null) {
                cipher.reset();
                cipher = null;
            }
        }
    }

    protected Digest getHmacDigest(CryptoEnum.MacType macType) {
        if (CryptoEnum.MacType.SHA256 == macType) {
            return new SHA256Digest();
        } else if (CryptoEnum.MacType.SHA384 == macType) {
            return new SHA384Digest();
        } else if (CryptoEnum.MacType.SHA512 == macType) {
            return new SHA512Digest();
        }

        return new SHA256Digest();
    }

    @Override
    protected byte[] getMACHash(byte[] sourceBytes, byte[] keyBytes, CryptoEnum.MacType macType) {

        HMac hmac = new HMac(getHmacDigest(macType));
        KeyParameter kp = null;

        try {
            byte[] out = new byte[hmac.getMacSize()];

            kp = new KeyParameter(keyBytes);

            hmac.init(kp);
            hmac.update(sourceBytes, 0, sourceBytes.length);
            hmac.doFinal(out, 0);

            return out;

        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);

            if (kp != null) {
                ClrUtil.clear(kp.getKey());
            }

            kp = null;
            hmac.reset();
        }
    }
}
