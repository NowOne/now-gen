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
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.param.PwHashCryptoParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PSource;

public abstract class AbstractBaseCryptoService extends AbstractCryptoService {

    /**
     * SEED 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected abstract boolean isSeed();

    /**
     * ARIA 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected abstract boolean isAria();

    /**
     * AES 지원 여부 ( 지원하지 않으면 자체 알고리즘 사용하지 않고 상위에 구현 된 알고 리즘 사용 )
     * @return
     */
    protected abstract boolean isAES();

    /**
     * sign 알고리즈 지원여부( 지원하지 않으면 기본 알고리즘 사용)
     * @param signType
     * @return
     */
    protected abstract boolean isSignRSA(CryptoEnum.SignType signType);

    /**
     * java 기본  provider가 아니면 자식 객체에서 구현해야 한다.
     * @return
     */
    protected abstract String getProviderName();

    protected KeyGenerator getKeyGenerator() {
        return getKeyGenerator(defaultBlockKeyType, getProviderName());
    }

    protected KeyGenerator getKeyGenerator(CryptoEnum.BlockKeyType keyType, String provider) {

        String algorithm = getBlockKeyAlgorithm(keyType);
        int length = keyType.getLength();

        return createCryptoObj(
                (alg, prov) -> {
                    KeyGenerator keyGen = null;
                    if (provider != null) {

                        if (alg.equalsIgnoreCase("AES") && !isAES()) {
                            // AES 지원하지 않으면 기본 생성 자
                            keyGen = KeyGenerator.getInstance(alg);
                            keyGen.init(length);
                        } else {
                            keyGen = KeyGenerator.getInstance(algorithm, prov);
                            keyGen.init(length, getSecureRandom());
                        }

                    } else {
                        keyGen = KeyGenerator.getInstance(alg);
                        keyGen.init(length);
                    }

                    return keyGen;
                },
                algorithm,
                provider);
    }

    protected KeyPairGenerator getKeyPairGenerator() {
        return getKeyPairGenerator(defaultPkiKeyType, getProviderName());
    }

    protected KeyPairGenerator getKeyPairGenerator(CryptoEnum.PkiKeyType pkiKeyType, String provider) {

        String algorithm = getPkiKeyAlgorithm(pkiKeyType);

        int length = pkiKeyType.getLength();

        return createCryptoObj(
                (alg, prov) -> {
                    KeyPairGenerator keyPairGen;
                    if (provider != null) {
                        keyPairGen = KeyPairGenerator.getInstance(alg, prov);
                    } else {
                        keyPairGen = KeyPairGenerator.getInstance(alg);
                    }

                    keyPairGen.initialize(length);

                    return keyPairGen;
                },
                algorithm,
                provider);
    }

    protected Signature getSignature() {
        return getSignature(defaultSignType, getProviderName());
    }

    protected Signature getSignature(CryptoEnum.SignType signType, String provider) {
        String algorithm = getSignAlgorithm(signType);
        return createCryptoObj(
                (alg, prov) -> configureSignature(
                        prov == null ? Signature.getInstance(alg) : Signature.getInstance(alg, prov), signType),
                algorithm,
                provider);
    }

    /** PSS는 제공자 기본값을 사용하지 않고 서명과 검증에 같은 해시·MGF1·솔트를 적용한다. */
    protected Signature configureSignature(Signature signature, CryptoEnum.SignType signType)
            throws InvalidAlgorithmParameterException {
        PSSParameterSpec parameters = switch (signType) {
            case PS256 -> new PSSParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, 32, 1);
            case PS384 -> new PSSParameterSpec("SHA-384", "MGF1", MGF1ParameterSpec.SHA384, 48, 1);
            case PS512 -> new PSSParameterSpec("SHA-512", "MGF1", MGF1ParameterSpec.SHA512, 64, 1);
            case RS256, RS384, RS512 -> null;
            default -> throw unsupported("signature type", signType);
        };
        if (parameters != null) {
            signature.setParameter(parameters);
        }
        return signature;
    }

    /** 키 조회 전에 요청 타입을 검사하며 외부 입력 문자열을 예외에 남기지 않는다. */
    private CryptoEnum.SignType parseSignType(String algorithm) {
        requireNotNull(algorithm, "signature type");
        CryptoEnum.SignType signType;
        try {
            signType = CryptoEnum.SignType.valueOf(algorithm);
        } catch (IllegalArgumentException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "Unknown signature type");
        }
        getSignAlgorithm(signType);
        return signType;
    }

    protected Cipher getCipher() {
        return getCipher(defaultBlockType, getProviderName());
    }

    protected Cipher getCipher(CryptoEnum.BlockType blockType, String provider) {

        String algorithm = getBlockAlgorithm(blockType);

        return createCryptoObj(
                (alg, prov) -> {
                    if (provider != null) {

                        if (blockType.getAlgorithm().equals("AES") && !isAES()) {
                            // AES 지원하지 않으면 기본 생성 자
                            return Cipher.getInstance(alg);
                        } else {
                            return Cipher.getInstance(alg, prov);
                        }

                    } else {
                        return Cipher.getInstance(alg);
                    }
                },
                algorithm,
                provider);
    }

    protected Cipher getPkiCipher() {
        return getPkiCipher(defaultPkiType, getProviderName());
    }

    protected Cipher getPkiCipher(CryptoEnum.PkiType pkiType, String provider) {

        String algorithm = getPkiAlgorithm(pkiType);

        return createCryptoObj(
                (alg, prov) -> {
                    if (provider != null) {
                        return Cipher.getInstance(alg, prov);
                    } else {
                        return Cipher.getInstance(alg);
                    }
                },
                algorithm,
                provider);
    }

    protected Mac getMac() {
        return getMac(defaultMacType, getProviderName());
    }

    protected Mac getMac(CryptoEnum.MacType macType, String provider) {

        String algorithm = getMacAlgorithm(macType);

        return createCryptoObj(
                (alg, prov) -> prov != null ? Mac.getInstance(alg, prov) : Mac.getInstance(alg), algorithm, provider);
    }

    protected MessageDigest getMessageDigest() {
        return getMessageDigest(defaultHashType, getProviderName());
    }

    protected MessageDigest getMessageDigest(CryptoEnum.HashType hashType, String provider) {

        String algorithm = getHashAlgorithm(hashType);

        return createCryptoObj(
                (alg, prov) -> {
                    if (provider != null
                            && hashType != CryptoEnum.HashType.MD5
                            && hashType != CryptoEnum.HashType.SHA1) {
                        return MessageDigest.getInstance(alg, prov);
                    } else {
                        return MessageDigest.getInstance(alg);
                    }
                },
                algorithm,
                provider);
    }

    protected KeyFactory getKeyFactory() {
        return getKeyFactory(defaultKeyFactoryType, getProviderName());
    }

    protected KeyFactory getKeyFactory(CryptoEnum.KeyFactoryType keyFactoryType, String provider) {

        String algorithm = getKeyFactoryAlgorithm(keyFactoryType);

        return createCryptoObj(
                (alg, prov) -> {
                    if (prov != null) {
                        return KeyFactory.getInstance(alg, prov);
                    } else {
                        return KeyFactory.getInstance(alg);
                    }
                },
                algorithm,
                provider);
    }

    /**
     * byte[]를 이용해서 공개키를 생성한다.
     * @param keyBytes
     * @return
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    protected PublicKey getPublicKey(byte[] keyBytes) {
        return getPublicKey(keyBytes, CryptoEnum.KeyFactoryType.RSA);
    }

    /**
     * byte[]를 이용해서 공개키를 생성한다.
     * @param keyBytes
     * @param keyFactoryType
     * @return
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    protected PublicKey getPublicKey(byte[] keyBytes, CryptoEnum.KeyFactoryType keyFactoryType) {
        if (keyBytes == null) {
            return null;
        }

        KeySpec keySpec = this.getKeySpec(CryptoEnum.KeySpecType.X509, keyBytes, null);
        try {
            KeyFactory kf = getKeyFactory(keyFactoryType, getProviderName());
            PublicKey publicKey = kf.generatePublic(keySpec);

            return publicKey;
        } catch (InvalidKeySpecException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
            this.clear(keySpec);
        }
    }

    /**
     * byte[] 배열을 이용하여 개인키를 생성한다.
     * @param keyBytes
     * @return
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    protected PrivateKey getPrivateKey(byte[] keyBytes) {
        return getPrivateKey(keyBytes, CryptoEnum.KeyFactoryType.RSA);
    }

    /**
     * byte[] 배열을 이용하여 개인키를 생성한다.
     * @param keyBytes
     * @param keyFactoryType
     * @return
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    protected PrivateKey getPrivateKey(byte[] keyBytes, CryptoEnum.KeyFactoryType keyFactoryType) {

        if (keyBytes == null) {
            return null;
        }

        KeySpec keySpec = this.getKeySpec(CryptoEnum.KeySpecType.PKCS8, keyBytes, null);

        try {
            KeyFactory kf = getKeyFactory(keyFactoryType, getProviderName());
            PrivateKey privateKey = kf.generatePrivate(keySpec);

            return privateKey;
        } catch (InvalidKeySpecException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
            this.clear(keySpec);
        }
    }

    /**
     * byte[]를 이용해서 SecretKey를 생성한다.
     * @param keyBytes
     * @param algo
     * @return
     */
    protected Key getSecretKey(byte[] keyBytes, String algo) {
        try {
            Key key = (Key) getKeySpec(CryptoEnum.KeySpecType.SECRET, keyBytes, algo);

            return key;
        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    /**
     * IV spec이 16 byte 보다 크면 에러 ( IV must be 16 bytes long )
     *
     * @param ivBytes
     * @return
     */
    private AlgorithmParameterSpec getIVParameterDefault(byte[] ivBytes) {
        if (ivBytes == null) {
            return null;
        }

        try {

            IvParameterSpec ivSpec = null;

            if (ivBytes.length > 16) {
                byte[] ivTempBytes = new byte[16];
                System.arraycopy(ivBytes, 0, ivTempBytes, 0, 16);
                ivSpec = new IvParameterSpec(ivTempBytes);

                ClrUtil.clear(ivTempBytes);
            } else {
                ivSpec = new IvParameterSpec(ivBytes);
            }

            return ivSpec;
        } finally {
            ClrUtil.clear(ivBytes);
        }
    }

    /**
     * IV spec이 16 byte 보다 크면 에러 ( IV must be 16 bytes long )
     *
     * @param ivBytes
     * @return
     */
    protected AlgorithmParameterSpec getIVParameter(byte[] ivBytes) {
        return getIVParameterDefault(ivBytes);
    }

    /**
     * 암호화 대칭키를 생성한다.
     *
     * @return
     */
    @Override
    public CryptoResult getEncryptKey() {
        return getEncryptKey(defaultBlockKeyType);
    }

    /**
     * 암호화 대칭키를 생성한다.
     * @param keyType
     * @return CryptoResult
     */
    @Override
    public CryptoResult getEncryptKey(CryptoEnum.BlockKeyType keyType) {

        if (keyType.getAlgorithm().equals("SEED") && !isSeed()) {
            // seed 알고리즘 지원하지 않으면 자체 알고리즘 사용
            return this.getRandom(keyType.getLength());
        } else if (keyType.getAlgorithm().equals("ARIA") && !isAria()) {
            // aria 알고리즘 지원하지 않으면 자체 알고리즘 사용
            return this.getRandom(keyType.getLength());
        }

        KeyGenerator keyGen = getKeyGenerator(keyType, getProviderName());
        SecretKey key = keyGen.generateKey();

        return new CryptoResult(key.getEncoded());
    }

    /**
     * 초기값을 가지고 암호화 대칭키를 생성한다. (다름 알고리즘은 random 생성)
     * @param length
     * @param keyInit
     * @return CryptoResult
     * @throws NoSuchAlgorithmException
     */
    @Override
    public CryptoResult getFixedEncryptKey(int length, byte[] keyInit) {

        try {
            KeyGenerator kgen = KeyGenerator.getInstance("AES");
            SecureRandom sr = SecureRandom.getInstance("SHA1PRNG");
            sr.setSeed(keyInit);
            kgen.init(length, sr);

            SecretKey skey = kgen.generateKey();

            return new CryptoResult(skey.getEncoded());
        } catch (NoSuchAlgorithmException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    public byte[] getRandomByte(int length) {

        byte[] baRandom = new byte[length];
        SecureRandom random = getSecureRandom();
        random.nextBytes(baRandom);
        return baRandom;
    }

    @Override
    public CryptoResult getRandom(int length) {
        byte[] baRandom = getRandomByte(length);
        return new CryptoResult(baRandom);
    }

    @Override
    public int[] getRandomInt(int length, int bound) {

        SecureRandom random = getSecureRandom();

        int[] baRandom = new int[length];
        for (int i = 0; i < length; i++) {
            baRandom[i] = random.nextInt(bound);
        }

        return baRandom;
    }

    @Override
    public CryptoResult digestMsg(HashCryptoParam param) {
        CryptoEnum.HashType crpytoType = CryptoEnum.HashType.valueOf(param.getAlgo());

        byte[] rBytes = null;

        if (param.getInputStream() != null) {
            rBytes = digestMsg(param.getInputStream(), crpytoType);
        } else {
            rBytes = digestMsg(param.getMsgBytes(), crpytoType, param.getRepeatCount());
        }

        return new CryptoResult(rBytes);
    }

    protected byte[] digestMsg(byte[] sourceBytes, CryptoEnum.HashType hashType, int repeatCount) {

        MessageDigest md = this.getMessageDigest(hashType, getProviderName());

        if (repeatCount < 2) {
            return md.digest(sourceBytes);
        }

        byte[] result = sourceBytes.clone();
        for (int i = 0; i < repeatCount; i++) {
            result = md.digest(result);
        }

        return result;
    }

    protected byte[] digestMsg(InputStream in, CryptoEnum.HashType hashType) {

        try {

            MessageDigest md = this.getMessageDigest(hashType, getProviderName());

            byte[] bytesBuffer = new byte[1024];
            int bytesRead = -1;

            while ((bytesRead = in.read(bytesBuffer)) != -1) {
                md.update(bytesBuffer, 0, bytesRead);
            }

            return md.digest();

        } catch (IOException ioe) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, ioe);
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Exception e) {
                // do nothing
            }
        }
    }

    @Override
    public KeyPair generateKeyPair() {

        // RSA PKCS#8,  X.509
        KeyPairGenerator keyPairGen = this.getKeyPairGenerator();

        return keyPairGen.generateKeyPair();
    }

    @Override
    public KeyPair generateKeyPair(CryptoEnum.PkiKeyType pkiKeyType) {

        // RSA PKCS#8,  X.509
        KeyPairGenerator keyPairGen = this.getKeyPairGenerator(pkiKeyType, getProviderName());

        return keyPairGen.generateKeyPair();
    }

    @Override
    public KeyPair generateKeyPair(byte[] publicKeyBytes, byte[] privateKeyBytes) {

        return new KeyPair(this.getPublicKey(publicKeyBytes), this.getPrivateKey(privateKeyBytes));
    }

    @Override
    public CryptoResult sign(PkiCryptoParam param) {
        CryptoEnum.SignType cryptoType = parseSignType(param.getAlgo());

        PrivateKey privateKey = param.getPrivateKey();

        if (privateKey == null) {
            privateKey = this.getPrivateKey(param.getBytePrivateKey());
        }

        return new CryptoResult(sign(param.getMsgBytes(), privateKey, cryptoType));
    }

    protected byte[] sign(byte[] msgBytes, PrivateKey privateKey, CryptoEnum.SignType signType) {

        requireNotNull(msgBytes, "msgBytes");
        requireNotNull(privateKey, "privateKey");

        try {

            Signature sign = null;
            if (isSignRSA(signType)) {
                sign = getSignature(signType, getProviderName());
            } else {
                sign = getSignature(signType, null);
            }

            sign.initSign(privateKey);
            sign.update(msgBytes);
            return sign.sign();

        } catch (InvalidKeyException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (SignatureException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {

        }
    }

    @Override
    public boolean verifySign(PkiCryptoParam param) {
        CryptoEnum.SignType cryptoType = parseSignType(param.getAlgo());

        PublicKey publicKey = param.getPublicKey();

        if (publicKey == null) {
            publicKey = this.getPublicKey(param.getBytePublicKey());
        }

        return verifySign(param.getEncMsgBytes(), param.getMsgBytes(), publicKey, cryptoType);
    }

    protected boolean verifySign(
            byte[] encMsgBytes, byte[] msgBytes, PublicKey publicKey, CryptoEnum.SignType signType) {

        requireNotNull(encMsgBytes, "encMsgBytes");
        requireNotNull(msgBytes, "msgBytes");
        requireNotNull(publicKey, "publicKey");

        try {

            Signature sign = null;
            if (isSignRSA(signType)) {
                sign = getSignature(signType, getProviderName());
            } else {
                sign = getSignature(signType, null);
            }

            sign.initVerify(publicKey);
            sign.update(msgBytes);
            return sign.verify(encMsgBytes);

        } catch (InvalidKeyException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (SignatureException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    public CryptoResult encryptPki(PkiCryptoParam param) {
        CryptoEnum.PkiType cryptoType = CryptoEnum.PkiType.valueOf(param.getAlgo());

        PublicKey publicKey = param.getPublicKey();
        if (publicKey == null) {
            publicKey = this.getPublicKey(param.getBytePublicKey());
        }

        return new CryptoResult(encryptPki(param.getMsgBytes(), publicKey, cryptoType));
    }

    protected byte[] encryptPki(byte[] msgBytes, PublicKey publicKey, CryptoEnum.PkiType pkiType) {

        requireNotNull(msgBytes, "msgBytes");
        requireNotNull(publicKey, "publicKey");

        try {

            Cipher cipher = getPkiCipher(pkiType, getProviderName());

            if (pkiType.getPadding().equals("OAEP_SHA256")) {
                OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                        "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), PSource.PSpecified.DEFAULT);
                cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepParams);
            } else if (pkiType.getPadding().equals("OAEP_SHA1")) {
                OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                        "SHA-1", "MGF1", new MGF1ParameterSpec("SHA-1"), PSource.PSpecified.DEFAULT);
                cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepParams);
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            }

            return cipher.doFinal(msgBytes);

        } catch (CmException e) {
            throw e;
        } catch (InvalidKeyException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (IllegalBlockSizeException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (BadPaddingException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (InvalidAlgorithmParameterException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    public CryptoResult decryptPki(PkiCryptoParam param) {
        CryptoEnum.PkiType cryptoType = CryptoEnum.PkiType.valueOf(param.getAlgo());

        PrivateKey privateKey = param.getPrivateKey();

        if (privateKey == null) {
            privateKey = this.getPrivateKey(param.getBytePrivateKey());
        }

        return new CryptoResult(decryptPki(param.getEncMsgBytes(), privateKey, cryptoType));
    }

    protected byte[] decryptPki(byte[] encMsgBytes, PrivateKey privateKey, CryptoEnum.PkiType pkiType) {

        requireNotNull(encMsgBytes, "encMsgBytes");
        requireNotNull(privateKey, "privateKey");

        try {

            Cipher cipher = getPkiCipher(pkiType, getProviderName());

            if (pkiType.getPadding().equals("OAEP_SHA256")) {
                OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                        "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), PSource.PSpecified.DEFAULT);
                cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepParams);
            } else if (pkiType.getPadding().equals("OAEP_SHA1")) {
                OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                        "SHA-1", "MGF1", new MGF1ParameterSpec("SHA-1"), PSource.PSpecified.DEFAULT);
                cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepParams);
            } else {
                cipher.init(Cipher.DECRYPT_MODE, privateKey);
            }

            return cipher.doFinal(encMsgBytes);

        } catch (CmException e) {
            throw e;
        } catch (InvalidKeyException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (IllegalBlockSizeException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (BadPaddingException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } catch (InvalidAlgorithmParameterException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    public CryptoResult getMACHash(CryptoParam param) {
        CryptoEnum.MacType cryptoType = CryptoEnum.MacType.valueOf(param.getAlgo());

        return new CryptoResult(getMACHash(param.getMsgBytes(), param.getKeyBytes(), cryptoType));
    }

    protected byte[] getMACHash(byte[] msgBytes, byte[] keyBytes, CryptoEnum.MacType macType) {
        requireNotNull(msgBytes, "msgBytes");
        requireNotNull(keyBytes, "keyBytes");

        Key macKey = null;
        try {

            Mac mac = getMac(macType, this.getProviderName());

            String algorithm = mac.getAlgorithm();
            macKey = this.getSecretKey(keyBytes, algorithm);

            mac.init(macKey);
            mac.update(msgBytes);

            return mac.doFinal();

        } catch (InvalidKeyException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
            this.clear(macKey);
        }
    }

    @Override
    public boolean verifyMac(CryptoParam param) {
        CryptoEnum.MacType cryptoType = CryptoEnum.MacType.valueOf(param.getAlgo());

        return verifyMac(param.getMsgBytes(), param.getKeyBytes(), param.getEncMsgBytes(), cryptoType);
    }

    protected boolean verifyMac(byte[] msgBytes, byte[] keyBytes, byte[] encMacBytes, CryptoEnum.MacType macType) {

        requireNotNull(msgBytes, "msgBytes");
        requireNotNull(keyBytes, "keyBytes");
        requireNotNull(encMacBytes, "encMacBytes");

        byte[] calculated = null;
        try {
            calculated = getMACHash(msgBytes, keyBytes, macType);

            if (calculated != null && encMacBytes != null) {
                return MessageDigest.isEqual(calculated, encMacBytes);
            }

            return false;
        } finally {
            ClrUtil.clear(calculated);

            ClrUtil.clear(keyBytes);
        }
    }

    @Override
    public CryptoResult encrypt(CryptoParam param) {
        CryptoEnum.BlockType cryptoType = CryptoEnum.BlockType.valueOf(param.getAlgo());
        byte[] ivBytes = param.getIvBytes();
        validateGcmIv(cryptoType, ivBytes, true);
        return new CryptoResult(
                doCrypt(Cipher.ENCRYPT_MODE, param.getMsgBytes(), param.getKeyBytes(), ivBytes, cryptoType));
    }

    @Override
    public CryptoResult decrypt(CryptoParam param) {
        CryptoEnum.BlockType cryptoType = CryptoEnum.BlockType.valueOf(param.getAlgo());
        byte[] ivBytes = param.getIvBytes();
        validateGcmIv(cryptoType, ivBytes, false);
        return new CryptoResult(
                doCrypt(Cipher.DECRYPT_MODE, param.getEncMsgBytes(), param.getKeyBytes(), ivBytes, cryptoType));
    }

    /** 제공자 진입 전에 GCM 쓰기를 제한하되 레거시 읽기의 IV 길이는 제공자에 맡긴다. */
    private void validateGcmIv(CryptoEnum.BlockType blockType, byte[] ivBytes, boolean encrypting) {
        if (!"GCM".equals(blockType.getMode())) {
            return;
        }
        if (ivBytes == null || ivBytes.length == 0) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "GCM requires an explicit, non-empty IV");
        }
        if (encrypting && ivBytes.length != 12) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "GCM encryption IV must be 12 bytes");
        }
    }

    protected byte[] doCrypt(
            int cipherMode, byte[] encMsgBytes, byte[] keyBytes, byte[] ivBytes, CryptoEnum.BlockType blockType) {

        requireNotNull(encMsgBytes, "encMsgBytes");
        requireNotNull(keyBytes, "keyBytes");
        requireNotNull(ivBytes, "ivBytes");

        Key secretKeySpec = null;
        AlgorithmParameterSpec iv = null;

        try {

            String algosm = blockType.getAlgorithm();

            if (blockType.getMode().equals("GCM")) {
                if (ivBytes.length != 12) {
                    throw new IllegalArgumentException("GCM IV must be 12 bytes");
                }

                secretKeySpec = new CmSecretKeySpec(keyBytes, algosm);
                iv = new GCMParameterSpec(128, ivBytes);
            } else if ("AES".equals(algosm) && !this.isAES()) {
                // AES 지원하지 않는 곳에서 사용
                secretKeySpec = new CmSecretKeySpec(keyBytes, algosm);
                iv = this.getIVParameterDefault(ivBytes);
            } else {
                secretKeySpec = this.getSecretKey(keyBytes, algosm);
                iv = this.getIVParameter(ivBytes);
            }

            Cipher cipher = this.getCipher(blockType, this.getProviderName());

            if (iv != null) {
                cipher.init(cipherMode, secretKeySpec, iv);
            } else {
                cipher.init(cipherMode, secretKeySpec);
            }

            return cipher.doFinal(encMsgBytes);

        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            this.clear(secretKeySpec);
            this.clear(iv);
        }
    }

    @Override
    public CryptoResult hashPassword(PwHashCryptoParam param) {
        CryptoEnum.PwHashType cryptoType = CryptoEnum.PwHashType.valueOf(param.getAlgo());

        String algorithm = getPwHashAlgorithm(cryptoType);

        return hashPBKDF2(
                algorithm, param.getMsgChars(), param.getSaltBytes(), cryptoType.getLength(), param.getRepeatCount());
    }

    @Override
    public CryptoResult hashPBKDF2(String algorithm, char[] password, byte[] salt, int keyLength, int repeatCount) {

        KeySpec keySpec = null;

        try {

            keySpec = new PBEKeySpec(password, salt, repeatCount, keyLength);

            SecretKeyFactory factory = SecretKeyFactory.getInstance(algorithm);
            return new CryptoResult(factory.generateSecret(keySpec).getEncoded());

        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            this.clear(keySpec);
        }
    }
}
