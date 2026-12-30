package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.param.CryptoParamUtil;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

public class DefaultKeyPairCryptor implements KeyPairCryptor {

    protected final StaticKeyCryptor staticKeyCryptor;

    protected final String algo;

    protected final EncodeType encodeType;

    public DefaultKeyPairCryptor(StaticKeyCryptor staticKeyCryptor) {
        this(staticKeyCryptor, null);
    }

    public DefaultKeyPairCryptor(StaticKeyCryptor staticKeyCryptor, String algo) {
        this(staticKeyCryptor, algo, null);
    }

    public DefaultKeyPairCryptor(StaticKeyCryptor staticKeyCryptor, String algo, EncodeType encodeType) {
        this.staticKeyCryptor = staticKeyCryptor;

        if (algo == null) {
            algo = "RSA";
        }
        this.algo = algo;

        if (encodeType == null) {
            encodeType = EncodeType.BASE64URL;
        }
        this.encodeType = encodeType;
    }

    @Override
    public KeyPair toKeyPair(String encPublicKey, String encPrivateKey) {
        return new KeyPair(toPublicKey(encPublicKey), toPrivateKey(encPrivateKey));
    }

    @Override
    public PublicKey toPublicKey(String encPublicKey) {
        byte[] pubBytes = CryptoParamUtil.toBytes(encPublicKey, encodeType);

        return getPublicKey(pubBytes);
    }

    @Override
    public PrivateKey toPrivateKey(String encPrivateKey) {

        byte[] priBytes = staticKeyCryptor.decrypt(encPrivateKey, encodeType);

        return getPrivateKey(priBytes);
    }

    @Override
    public String toStr(PublicKey publicKey) {
        return CryptoParamUtil.toStr(publicKey.getEncoded(), encodeType);
    }

    @Override
    public String toStr(PrivateKey privateKey) {
        return staticKeyCryptor.encrypt(privateKey.getEncoded(), encodeType);
    }

    /**
     * byte[]를 이용해서 공개키를 생성한다.
     * @param keyBytes
     * @return
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    protected PublicKey getPublicKey(byte[] keyBytes) {
        if (keyBytes == null) {
            return null;
        }

        KeySpec keySpec = new X509EncodedKeySpec(keyBytes);
        try {
            KeyFactory kf = KeyFactory.getInstance(algo);
            PublicKey publicKey = kf.generatePublic(keySpec);

            return publicKey;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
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

        if (keyBytes == null) {
            return null;
        }

        KeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);

        try {
            KeyFactory kf = KeyFactory.getInstance(algo);
            PrivateKey privateKey = kf.generatePrivate(keySpec);

            return privateKey;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    @Override
    public void clear() {
        if (staticKeyCryptor != null) staticKeyCryptor.clear();
    }
}
